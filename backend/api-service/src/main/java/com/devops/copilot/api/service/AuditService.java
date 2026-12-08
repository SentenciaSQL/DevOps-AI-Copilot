package com.devops.copilot.api.service;

import com.devops.copilot.domain.model.AuditLog;
import com.devops.copilot.domain.repository.AuditLogRepository;
import com.devops.copilot.security.UserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    public AuditService(AuditLogRepository auditLogRepository, ObjectMapper objectMapper) {
        this.auditLogRepository = auditLogRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void record(String action, String targetType, String targetId, Map<String, Object> metadata) {
        AuditLog log = new AuditLog();
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal principal) {
            log.setActorUserId(principal.getId());
            log.setOrganizationId(principal.getOrganizationId());
        }
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        try {
            log.setMetadataJson(objectMapper.writeValueAsString(metadata == null ? Map.of() : metadata));
        } catch (Exception ex) {
            log.setMetadataJson("{}");
        }
        auditLogRepository.save(log);
    }

    @Transactional(readOnly = true)
    public List<AuditLog> recent(UUID organizationId) {
        if (organizationId == null) {
            return auditLogRepository.findTop100ByOrderByCreatedAtDesc();
        }
        return auditLogRepository.findTop50ByOrganizationIdOrderByCreatedAtDesc(organizationId);
    }
}
