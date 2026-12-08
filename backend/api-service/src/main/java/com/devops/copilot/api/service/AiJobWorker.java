package com.devops.copilot.api.service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class AiJobWorker {

    private static final Logger log = LoggerFactory.getLogger(AiJobWorker.class);

    private final AiJobQueueService queueService;
    private final AiExecutionService aiExecutionService;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private ExecutorService worker;

    public AiJobWorker(AiJobQueueService queueService, AiExecutionService aiExecutionService) {
        this.queueService = queueService;
        this.aiExecutionService = aiExecutionService;
    }

    @PostConstruct
    void start() {
        if (!queueService.useRedis()) {
            log.info("AI job worker idle (queue mode=local)");
            return;
        }
        running.set(true);
        worker = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "ai-job-worker");
            t.setDaemon(true);
            return t;
        });
        worker.submit(this::loop);
        log.info("AI Redis job worker started");
    }

    private void loop() {
        while (running.get()) {
            try {
                AiJobQueueService.JobPayload job = queueService.poll(5);
                if (job == null) {
                    continue;
                }
                aiExecutionService.runQueuedJob(job.executionId(), job.agentRequest());
            } catch (Exception ex) {
                log.warn("AI job worker iteration failed: {}", ex.getMessage());
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }

    @PreDestroy
    void stop() {
        running.set(false);
        if (worker != null) {
            worker.shutdownNow();
        }
    }
}
