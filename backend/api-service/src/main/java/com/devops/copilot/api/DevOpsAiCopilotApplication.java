package com.devops.copilot.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.devops.copilot")
public class DevOpsAiCopilotApplication {

    public static void main(String[] args) {
        SpringApplication.run(DevOpsAiCopilotApplication.class, args);
    }
}
