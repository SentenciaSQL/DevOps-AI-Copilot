package com.devops.copilot.domain.repository;

import com.devops.copilot.domain.model.Investigation;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvestigationRepository extends JpaRepository<Investigation, UUID> {
    List<Investigation> findTop50ByOrderByCreatedAtDesc();
    List<Investigation> findTop20ByAffectedServiceIgnoreCaseOrderByCreatedAtDesc(String affectedService);
}
