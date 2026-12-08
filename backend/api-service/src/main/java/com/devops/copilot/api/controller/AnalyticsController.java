package com.devops.copilot.api.controller;

import com.devops.copilot.api.dto.LaunchDtos;
import com.devops.copilot.api.service.ProductAnalyticsService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {

    private final ProductAnalyticsService productAnalyticsService;

    public AnalyticsController(ProductAnalyticsService productAnalyticsService) {
        this.productAnalyticsService = productAnalyticsService;
    }

    @PostMapping("/events")
    public LaunchDtos.AnalyticsEventResponse record(@RequestBody LaunchDtos.AnalyticsEventRequest request) {
        return productAnalyticsService.record(request);
    }

    @GetMapping("/events")
    public List<LaunchDtos.AnalyticsEventResponse> recent() {
        return productAnalyticsService.recent();
    }

    @GetMapping("/summary")
    public LaunchDtos.AnalyticsSummaryResponse summary() {
        return productAnalyticsService.summary();
    }
}
