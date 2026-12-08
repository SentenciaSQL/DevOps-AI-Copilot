package com.devops.copilot.api;

import com.devops.copilot.api.config.AiQueueProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = "com.devops.copilot")
@EntityScan(basePackages = "com.devops.copilot.domain.model")
@EnableJpaRepositories(basePackages = "com.devops.copilot.domain.repository")
@EnableConfigurationProperties(AiQueueProperties.class)
public class DevOpsAiCopilotApplication {

    public static void main(String[] args) {
        SpringApplication.run(DevOpsAiCopilotApplication.class, args);
    }
}
