package com.devops.copilot.api.controller;

import com.devops.copilot.api.dto.LaunchDtos;
import com.devops.copilot.api.service.MarketplaceService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/marketplace")
public class MarketplaceController {

    private final MarketplaceService marketplaceService;

    public MarketplaceController(MarketplaceService marketplaceService) {
        this.marketplaceService = marketplaceService;
    }

    @GetMapping
    public List<LaunchDtos.MarketplaceItem> catalog() {
        return marketplaceService.catalog();
    }
}
