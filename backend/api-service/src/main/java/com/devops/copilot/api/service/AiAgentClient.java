package com.devops.copilot.api.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * HTTP client for the Python AI service.
 * Supports both synchronous execute and SSE streaming progress.
 */
@Component
public class AiAgentClient {

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String baseUrl;

    public AiAgentClient(
            ObjectMapper objectMapper,
            @Value("${devops.ai.base-url:http://localhost:8090}") String baseUrl) {
        this.objectMapper = objectMapper;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    }

    public Map<String, Object> execute(Map<String, Object> requestBody) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/v1/ai/execute"))
                    .timeout(Duration.ofSeconds(60))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(requestBody)))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                throw new IllegalStateException("AI service HTTP " + response.statusCode() + ": " + response.body());
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> parsed = objectMapper.readValue(response.body(), Map.class);
            return parsed;
        } catch (Exception ex) {
            throw new IllegalStateException("Failed calling AI service: " + ex.getMessage(), ex);
        }
    }

    public void stream(Map<String, Object> requestBody, Consumer<Map<String, Object>> onEvent) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/v1/ai/execute/stream"))
                    .timeout(Duration.ofSeconds(120))
                    .header("Content-Type", "application/json")
                    .header("Accept", "text/event-stream")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(requestBody)))
                    .build();

            HttpResponse<InputStream> response =
                    httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() >= 400) {
                throw new IllegalStateException("AI stream HTTP " + response.statusCode());
            }

            try (BufferedReader reader =
                    new BufferedReader(new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
                String line;
                String eventType = "message";
                StringBuilder data = new StringBuilder();
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("event:")) {
                        eventType = line.substring(6).trim();
                    } else if (line.startsWith("data:")) {
                        if (!data.isEmpty()) {
                            data.append('\n');
                        }
                        data.append(line.substring(5).trim());
                    } else if (line.isBlank()) {
                        if (!data.isEmpty()) {
                            Map<String, Object> payload = parseEvent(eventType, data.toString());
                            onEvent.accept(payload);
                            data.setLength(0);
                            eventType = "message";
                        }
                    }
                }
                if (!data.isEmpty()) {
                    onEvent.accept(parseEvent(eventType, data.toString()));
                }
            }
        } catch (Exception ex) {
            Map<String, Object> failed = new HashMap<>();
            failed.put("type", "failed");
            failed.put("message", ex.getMessage());
            onEvent.accept(failed);
        }
    }

    private Map<String, Object> parseEvent(String eventType, String raw) throws Exception {
        JsonNode node = objectMapper.readTree(raw);
        Map<String, Object> payload = new HashMap<>();
        payload.put("type", eventType);
        node.fields().forEachRemaining(entry -> {
            if (!"type".equals(entry.getKey())) {
                payload.put(entry.getKey(), objectMapper.convertValue(entry.getValue(), Object.class));
            }
        });
        if (!payload.containsKey("type")) {
            payload.put("type", eventType);
        }
        return payload;
    }

    @SuppressWarnings("unchecked")
    public static List<String> asStringList(Object value) {
        if (value instanceof List<?> list) {
            List<String> out = new ArrayList<>();
            for (Object item : list) {
                out.add(String.valueOf(item));
            }
            return out;
        }
        return List.of();
    }

    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> asMapList(Object value) {
        if (value instanceof List<?> list) {
            List<Map<String, Object>> out = new ArrayList<>();
            for (Object item : list) {
                if (item instanceof Map<?, ?> map) {
                    out.add((Map<String, Object>) map);
                }
            }
            return out;
        }
        return List.of();
    }
}
