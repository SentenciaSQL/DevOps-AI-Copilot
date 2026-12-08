package com.devops.copilot.api.controller;

import com.devops.copilot.api.dto.AiDtos;
import com.devops.copilot.api.service.AiExecutionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/v1/ai/executions")
public class AiExecutionController {

    private final AiExecutionService aiExecutionService;
    private final ObjectMapper objectMapper;
    private final ExecutorService sseExecutor = Executors.newCachedThreadPool();

    public AiExecutionController(AiExecutionService aiExecutionService, ObjectMapper objectMapper) {
        this.aiExecutionService = aiExecutionService;
        this.objectMapper = objectMapper;
    }

    @PostMapping
    public AiDtos.AiExecutionResponse start(@Valid @RequestBody AiDtos.StartAiExecutionRequest request) {
        return aiExecutionService.startExecution(request);
    }

    @GetMapping
    public List<AiDtos.AiExecutionResponse> list() {
        return aiExecutionService.listExecutions();
    }

    @GetMapping("/{id}")
    public AiDtos.AiExecutionResponse get(@PathVariable UUID id) {
        return aiExecutionService.getExecution(id);
    }

    @GetMapping("/{id}/events")
    public List<AiDtos.AiExecutionEventResponse> events(@PathVariable UUID id) {
        return aiExecutionService.listEvents(id);
    }

    @GetMapping(path = "/{id}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@PathVariable UUID id) {
        SseEmitter emitter = new SseEmitter(120_000L);
        sseExecutor.submit(() -> {
            try {
                aiExecutionService.streamExecution(id, event -> {
                    try {
                        String type = String.valueOf(event.getOrDefault("type", "message"));
                        emitter.send(SseEmitter.event()
                                .name(type)
                                .data(objectMapper.writeValueAsString(event)));
                    } catch (IOException ex) {
                        emitter.completeWithError(ex);
                    }
                });
                emitter.complete();
            } catch (Exception ex) {
                try {
                    emitter.send(SseEmitter.event()
                            .name("failed")
                            .data(objectMapper.writeValueAsString(Map.of(
                                    "type", "failed",
                                    "message", ex.getMessage()))));
                } catch (Exception ignored) {
                    // ignore secondary failure
                }
                emitter.completeWithError(ex);
            }
        });
        return emitter;
    }
}
