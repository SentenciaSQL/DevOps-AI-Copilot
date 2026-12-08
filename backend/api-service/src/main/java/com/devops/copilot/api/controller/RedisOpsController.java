package com.devops.copilot.api.controller;

import com.devops.copilot.api.service.AuthorizationService;
import com.devops.copilot.api.service.RedisManagementService;
import com.devops.copilot.domain.model.AppUser;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ops/redis")
public class RedisOpsController {

    private final RedisManagementService redisManagementService;
    private final AuthorizationService authorizationService;

    public RedisOpsController(RedisManagementService redisManagementService, AuthorizationService authorizationService) {
        this.redisManagementService = redisManagementService;
        this.authorizationService = authorizationService;
    }

    @GetMapping
    public Map<String, Object> status() {
        authorizationService.requireRole(AppUser.GlobalRole.OWNER, AppUser.GlobalRole.ADMIN);
        return redisManagementService.status();
    }
}
