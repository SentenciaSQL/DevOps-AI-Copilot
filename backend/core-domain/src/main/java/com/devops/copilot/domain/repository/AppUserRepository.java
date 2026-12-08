package com.devops.copilot.domain.repository;

import com.devops.copilot.domain.model.AppUser;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserRepository extends JpaRepository<AppUser, UUID> {
    Optional<AppUser> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    long countByOrganizationId(UUID organizationId);
    List<AppUser> findByOrganizationIdOrderByCreatedAtAsc(UUID organizationId);
}

