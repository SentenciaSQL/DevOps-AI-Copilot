package com.devops.copilot.domain.repository;

import com.devops.copilot.domain.model.AiExecutionEvent;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiExecutionEventRepository extends JpaRepository<AiExecutionEvent, UUID> {
    List<AiExecutionEvent> findByExecutionIdOrderByCreatedAtAsc(UUID executionId);
}
