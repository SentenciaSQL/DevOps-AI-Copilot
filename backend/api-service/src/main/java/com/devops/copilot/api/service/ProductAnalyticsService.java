package com.devops.copilot.api.service;

import com.devops.copilot.api.dto.LaunchDtos;
import com.devops.copilot.domain.model.AppUser;
import com.devops.copilot.domain.model.ProductAnalyticsEvent;
import com.devops.copilot.domain.repository.AiExecutionRepository;
import com.devops.copilot.domain.repository.McpExecutionRepository;
import com.devops.copilot.domain.repository.McpServerRepository;
import com.devops.copilot.domain.repository.ProductAnalyticsEventRepository;
import com.devops.copilot.security.UserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProductAnalyticsService {

    private final ProductAnalyticsEventRepository eventRepository;
    private final AiExecutionRepository aiExecutionRepository;
    private final McpExecutionRepository mcpExecutionRepository;
    private final McpServerRepository mcpServerRepository;
    private final AuthorizationService authorizationService;
    private final ObjectMapper objectMapper;

    public ProductAnalyticsService(
            ProductAnalyticsEventRepository eventRepository,
            AiExecutionRepository aiExecutionRepository,
            McpExecutionRepository mcpExecutionRepository,
            McpServerRepository mcpServerRepository,
            AuthorizationService authorizationService,
            ObjectMapper objectMapper) {
        this.eventRepository = eventRepository;
        this.aiExecutionRepository = aiExecutionRepository;
        this.mcpExecutionRepository = mcpExecutionRepository;
        this.mcpServerRepository = mcpServerRepository;
        this.authorizationService = authorizationService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public LaunchDtos.AnalyticsEventResponse record(LaunchDtos.AnalyticsEventRequest request) {
        UserPrincipal user = authorizationService.requireUser();
        return toResponse(persist(user, request.eventName(), request.category(), request.properties()));
    }

    @Transactional
    public void recordInternal(UserPrincipal user, String eventName, String category, Map<String, Object> properties) {
        persist(user, eventName, category, properties);
    }

    private ProductAnalyticsEvent persist(
            UserPrincipal user, String eventName, String category, Map<String, Object> properties) {
        if (eventName == null || eventName.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "eventName required");
        }
        String cat = category == null || category.isBlank() ? "USER_ACTIVITY" : category.trim().toUpperCase(Locale.ROOT);
        ProductAnalyticsEvent event = new ProductAnalyticsEvent();
        event.setOrganizationId(user.getOrganizationId());
        event.setUserId(user.getId());
        event.setEventName(eventName.trim().toLowerCase(Locale.ROOT));
        event.setCategory(cat);
        try {
            event.setPropertiesJson(objectMapper.writeValueAsString(properties == null ? Map.of() : properties));
        } catch (Exception ex) {
            event.setPropertiesJson("{}");
        }
        event.setCreatedAt(OffsetDateTime.now());
        return eventRepository.save(event);
    }

    @Transactional(readOnly = true)
    public List<LaunchDtos.AnalyticsEventResponse> recent() {
        UserPrincipal user = authorizationService.requireUser();
        return eventRepository.findTop100ByOrganizationIdOrderByCreatedAtDesc(user.getOrganizationId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public LaunchDtos.AnalyticsSummaryResponse summary() {
        UserPrincipal user = authorizationService.requireUser();
        OffsetDateTime after = OffsetDateTime.now().minusDays(7);
        UUID orgId = user.getOrganizationId();
        long total = eventRepository.countByOrganizationIdAndCreatedAtAfter(orgId, after);
        long ai = eventRepository.countByOrganizationIdAndCategoryAndCreatedAtAfter(orgId, "AI_USAGE", after);
        long mcp = eventRepository.countByOrganizationIdAndCategoryAndCreatedAtAfter(orgId, "MCP_EXECUTION", after);
        long integrations =
                eventRepository.countByOrganizationIdAndCategoryAndCreatedAtAfter(orgId, "INTEGRATION_USAGE", after);
        long activity =
                eventRepository.countByOrganizationIdAndCategoryAndCreatedAtAfter(orgId, "USER_ACTIVITY", after);

        Map<String, Long> top = new LinkedHashMap<>();
        for (Object[] row : eventRepository.topEvents(orgId, after)) {
            top.put(String.valueOf(row[0]), ((Number) row[1]).longValue());
            if (top.size() >= 10) {
                break;
            }
        }

        Map<String, Object> operational = new LinkedHashMap<>();
        operational.put("aiExecutionsTotal", aiExecutionRepository.count());
        operational.put("mcpExecutionsTotal", mcpExecutionRepository.count());
        operational.put("mcpServersTotal", mcpServerRepository.count());
        operational.put("window", "7d");

        return new LaunchDtos.AnalyticsSummaryResponse(total, ai, mcp, integrations, activity, top, operational);
    }

    private LaunchDtos.AnalyticsEventResponse toResponse(ProductAnalyticsEvent event) {
        Map<String, Object> props;
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> parsed = objectMapper.readValue(event.getPropertiesJson(), Map.class);
            props = parsed;
        } catch (Exception ex) {
            props = Map.of();
        }
        return new LaunchDtos.AnalyticsEventResponse(
                event.getId(), event.getEventName(), event.getCategory(), props, event.getCreatedAt());
    }
}
