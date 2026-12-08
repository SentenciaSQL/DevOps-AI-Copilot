package com.devops.copilot.integrations.mcp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

/**
 * Streamable HTTP MCP client (JSON-RPC over HTTP).
 *
 * <p>This is a real network client. If the configured MCP server is unreachable,
 * methods return explicit failures — they do not invent successful results.
 */
@Component
public class StreamableHttpMcpClient implements McpClient {

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final AtomicLong requestId = new AtomicLong(1);

    public StreamableHttpMcpClient(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    @Override
    public McpConnectionResult testConnection(String endpointOrCommand) {
        try {
            JsonNode init = initialize(endpointOrCommand);
            String protocol = text(init.path("result").path("protocolVersion"));
            return new McpConnectionResult(
                    true,
                    "Connected via Streamable HTTP",
                    protocol == null || protocol.isBlank() ? "unknown" : protocol,
                    List.of());
        } catch (Exception ex) {
            return McpConnectionResult.failed("Streamable HTTP connection failed: " + ex.getMessage());
        }
    }

    @Override
    public McpConnectionResult discoverTools(String endpointOrCommand) {
        try {
            initialize(endpointOrCommand);
            JsonNode response = send(endpointOrCommand, "tools/list", objectMapper.createObjectNode());
            JsonNode toolsNode = response.path("result").path("tools");
            if (!toolsNode.isArray()) {
                return McpConnectionResult.failed("MCP tools/list returned no tools array");
            }

            List<McpToolDescriptor> tools = new ArrayList<>();
            for (JsonNode tool : toolsNode) {
                String name = text(tool.path("name"));
                if (name == null || name.isBlank()) {
                    continue;
                }
                String description = text(tool.path("description"));
                boolean readOnly = !name.toLowerCase().matches(".*(create|update|delete|restart|trigger|apply|patch|scale).*");
                String schema = tool.path("inputSchema").isMissingNode()
                        ? "{}"
                        : objectMapper.writeValueAsString(tool.path("inputSchema"));
                tools.add(new McpToolDescriptor(name, description == null ? "" : description, readOnly, schema));
            }

            return new McpConnectionResult(true, "Discovered " + tools.size() + " tools", null, tools);
        } catch (Exception ex) {
            return McpConnectionResult.failed("Tool discovery failed: " + ex.getMessage());
        }
    }

    @Override
    public McpToolCallResult callTool(String endpointOrCommand, String toolName, Map<String, Object> arguments) {
        long started = System.currentTimeMillis();
        try {
            initialize(endpointOrCommand);
            ObjectNode params = objectMapper.createObjectNode();
            params.put("name", toolName);
            params.set("arguments", objectMapper.valueToTree(arguments == null ? Map.of() : arguments));
            JsonNode response = send(endpointOrCommand, "tools/call", params);
            if (response.has("error")) {
                return McpToolCallResult.failed(
                        toolName,
                        response.path("error").path("message").asText("MCP tool call error"),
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

    private JsonNode initialize(String endpoint) throws Exception {
        ObjectNode params = objectMapper.createObjectNode();
        params.put("protocolVersion", "2024-11-05");
        params.set("capabilities", objectMapper.createObjectNode());
        ObjectNode clientInfo = objectMapper.createObjectNode();
        clientInfo.put("name", "devops-ai-copilot");
        clientInfo.put("version", "0.3.0");
        params.set("clientInfo", clientInfo);
        return send(endpoint, "initialize", params);
    }

    private JsonNode send(String endpoint, String method, ObjectNode params) throws Exception {
        ObjectNode payload = objectMapper.createObjectNode();
        payload.put("jsonrpc", "2.0");
        payload.put("id", requestId.getAndIncrement());
        payload.put("method", method);
        payload.set("params", params);

        HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                .timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json, text/event-stream")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() >= 400) {
            throw new IllegalStateException("HTTP " + response.statusCode() + ": " + truncate(response.body()));
        }

        String body = response.body() == null ? "" : response.body().trim();
        if (body.isEmpty()) {
            throw new IllegalStateException("Empty MCP response body");
        }

        // Some Streamable HTTP servers may return SSE frames; extract the first JSON payload.
        if (body.startsWith("event:") || body.contains("data:")) {
            for (String line : body.split("\n")) {
                String trimmed = line.trim();
                if (trimmed.startsWith("data:")) {
                    body = trimmed.substring(5).trim();
                    break;
                }
            }
        }

        return objectMapper.readTree(body);
    }

    private static String text(JsonNode node) {
        return node == null || node.isMissingNode() || node.isNull() ? null : node.asText();
    }

    private static String truncate(String value) {
        if (value == null) {
            return "";
        }
        return value.length() <= 300 ? value : value.substring(0, 300) + "...";
    }
}
