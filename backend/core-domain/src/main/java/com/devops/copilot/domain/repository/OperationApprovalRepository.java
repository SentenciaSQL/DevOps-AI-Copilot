package com.devops.copilot.domain.repository;

import com.devops.copilot.domain.model.OperationApproval;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OperationApprovalRepository extends JpaRepository<OperationApproval, UUID> {
    List<OperationApproval> findByStatusOrderByCreatedAtDesc(OperationApproval.Status status);

    List<OperationApproval> findTop50ByOrderByCreatedAtDesc();

    List<OperationApproval> findByExecutionIdOrderByCreatedAtDesc(UUID executionId);
}
