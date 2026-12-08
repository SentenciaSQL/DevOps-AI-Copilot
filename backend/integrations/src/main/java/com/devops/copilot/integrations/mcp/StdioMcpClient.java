package com.devops.copilot.integrations.mcp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

/**
 * STDIO MCP client for local development integrations.
 *
 * <p>Spawns the configured command and speaks MCP JSON-RPC over stdin/stdout.
 * Intended for local MCP servers (for example Kubernetes MCP via npx), not production remote access.
 */
@Component
public class StdioMcpClient implements McpClient {

    private final ObjectMapper objectMapper;
    private final AtomicLong requestId = new AtomicLong(1);

    public StdioMcpClient(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public McpConnectionResult testConnection(String endpointOrCommand) {
        try (StdioSession session = open(endpointOrCommand)) {
            JsonNode init = session.request("initialize", initializeParams());
            String protocol = init.path("result").path("protocolVersion").asText("unknown");
            return new McpConnectionResult(true, "Connected via STDIO", protocol, List.of());
        } catch (Exception ex) {
            return McpConnectionResult.failed("STDIO connection failed: " + ex.getMessage());
        }
    }

    @Override
    public McpConnectionResult discoverTools(String endpointOrCommand) {
        try (StdioSession session = open(endpointOrCommand)) {
            session.request("initialize", initializeParams());
            JsonNode response = session.request("tools/list", objectMapper.createObjectNode());
            JsonNode toolsNode = response.path("result").path("tools");
            if (!toolsNode.isArray()) {
                return McpConnectionResult.failed("STDIO tools/list returned no tools array");
            }

            List<McpToolDescriptor> tools = new ArrayList<>();
            for (JsonNode tool : toolsNode) {
                String name = tool.path("name").asText(null);
                if (name == null || name.isBlank()) {
                    continue;
                }
                boolean readOnly = !name.toLowerCase().matches(".*(create|update|delete|restart|trigger|apply|patch|scale).*");
                tools.add(new McpToolDescriptor(
                        name,
                        tool.path("description").asText(""),
                        readOnly,
                        objectMapper.writeValueAsString(tool.path("inputSchema"))));
            }
            return new McpConnectionResult(true, "Discovered " + tools.size() + " tools via STDIO", null, tools);
        } catch (Exception ex) {
            return McpConnectionResult.failed("STDIO tool discovery failed: " + ex.getMessage());
        }
    }

    @Override
    public McpToolCallResult callTool(String endpointOrCommand, String toolName, Map<String, Object> arguments) {
        long started = System.currentTimeMillis();
        try (StdioSession session = open(endpointOrCommand)) {
            session.request("initialize", initializeParams());
            ObjectNode params = objectMapper.createObjectNode();
            params.put("name", toolName);
            params.set("arguments", objectMapper.valueToTree(arguments == null ? Map.of() : arguments));
            JsonNode response = session.request("tools/call", params);
            if (response.has("error")) {
                return McpToolCallResult.failed(
                        toolName,
                        response.path("error").path("message").asText("STDIO tool call error"),
                        System.currentTimeMillis() - started);
            }
            return new McpToolCallResult(
                    true,
                    toolName,
                    objectMapper.writeValueAsString(response.path("result")),
                    null,
                    System.currentTimeMillis() - started);
        } catch (Exception ex) {
            return McpToolCallResult.failed(toolName, ex.getMessage(), System.currentTimeMillis() - started);
        }
    }

    private ObjectNode initializeParams() {
        ObjectNode params = objectMapper.createObjectNode();
        params.put("protocolVersion", "2024-11-05");
        params.set("capabilities", objectMapper.createObjectNode());
        ObjectNode clientInfo = objectMapper.createObjectNode();
        clientInfo.put("name", "devops-ai-copilot");
        clientInfo.put("version", "0.3.0");
        params.set("clientInfo", clientInfo);
        return params;
    }

    private StdioSession open(String command) throws Exception {
        if (command == null || command.isBlank()) {
            throw new IllegalArgumentException("STDIO command is required");
        }
        List<String> tokens = tokenize(command);
        ProcessBuilder builder = new ProcessBuilder(tokens);
        builder.redirectErrorStream(true);
        Process process = builder.start();
        return new StdioSession(process);
    }

    private static List<String> tokenize(String command) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < command.length(); i++) {
            char c = command.charAt(i);
            if (c == '"') {
                inQuotes = !inQuotes;
                continue;
            }
            if (Character.isWhitespace(c) && !inQuotes) {
                if (!current.isEmpty()) {
                    tokens.add(current.toString());
                    current.setLength(0);
                }
                continue;
            }
            current.append(c);
        }
        if (!current.isEmpty()) {
            tokens.add(current.toString());
        }
        return tokens;
    }

    private final class StdioSession implements AutoCloseable {
        private final Process process;
        private final BufferedWriter writer;
        private final BufferedReader reader;

        private StdioSession(Process process) {
            this.process = process;
            this.writer = new BufferedWriter(new OutputStreamWriter(process.getOutputStream(), StandardCharsets.UTF_8));
            this.reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
        }

        private JsonNode request(String method, ObjectNode params) throws Exception {
            ObjectNode payload = objectMapper.createObjectNode();
            payload.put("jsonrpc", "2.0");
            payload.put("id", requestId.getAndIncrement());
            payload.put("method", method);
            payload.set("params", params);

            writer.write(objectMapper.writeValueAsString(payload));
            writer.newLine();
            writer.flush();

            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
            while (System.nanoTime() < deadline) {
                if (!process.isAlive() && !reader.ready()) {
                    throw new IllegalStateException("STDIO MCP process exited early");
                }
                String line = reader.readLine();
                if (line == null) {
                    Thread.sleep(50);
                    continue;
                }
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }
                return objectMapper.readTree(line);
            }
            throw new IllegalStateException("Timed out waiting for STDIO MCP response");
        }

        @Override
        public void close() {
            process.destroy();
            try {
                if (!process.waitFor(2, TimeUnit.SECONDS)) {
                    process.destroyForcibly();
                }
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                process.destroyForcibly();
            }
        }
    }
}
