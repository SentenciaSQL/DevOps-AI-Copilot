package com.devops.copilot.api.config;

import com.devops.copilot.domain.model.AppUser;
import com.devops.copilot.domain.model.EnvironmentEntity;
import com.devops.copilot.domain.model.Organization;
import com.devops.copilot.domain.model.Project;
import com.devops.copilot.domain.model.ProjectMembership;
import com.devops.copilot.domain.repository.AppUserRepository;
import com.devops.copilot.domain.repository.EnvironmentRepository;
import com.devops.copilot.domain.repository.OrganizationRepository;
import com.devops.copilot.domain.repository.ProjectMembershipRepository;
import com.devops.copilot.domain.repository.ProjectRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(1)
public class SecurityDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SecurityDataSeeder.class);

    private final AppUserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMembershipRepository membershipRepository;
    private final EnvironmentRepository environmentRepository;
    private final PasswordEncoder passwordEncoder;

    public SecurityDataSeeder(
            AppUserRepository userRepository,
            OrganizationRepository organizationRepository,
            ProjectRepository projectRepository,
            ProjectMembershipRepository membershipRepository,
            EnvironmentRepository environmentRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.organizationRepository = organizationRepository;
        this.projectRepository = projectRepository;
        this.membershipRepository = membershipRepository;
        this.environmentRepository = environmentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.findByEmailIgnoreCase("admin@devops.local").isPresent()) {
            return;
        }

        Organization org = new Organization();
        org.setName("DevOps Demo Org");
        org.setSlug("devops-demo");
        org = organizationRepository.save(org);

        AppUser admin = new AppUser();
        admin.setEmail("admin@devops.local");
        admin.setDisplayName("Platform Admin");
        admin.setPasswordHash(passwordEncoder.encode("Admin123!"));
        admin.setGlobalRole(AppUser.GlobalRole.OWNER);
        admin.setOrganizationId(org.getId());
        admin = userRepository.save(admin);

        Project project = new Project();
        project.setName("Platform");
        project.setSlug("platform");
        project.setDescription("Seeded demo project");
        project.setOrganizationId(org.getId());
        project = projectRepository.save(project);

        ProjectMembership membership = new ProjectMembership();
        membership.setProjectId(project.getId());
        membership.setUserId(admin.getId());
        membership.setRole(ProjectMembership.Role.OWNER);
        membershipRepository.save(membership);

        for (String env : new String[] {"DEV", "STAGING", "PRODUCTION"}) {
            EnvironmentEntity environment = new EnvironmentEntity();
            environment.setProjectId(project.getId());
            environment.setName(env);
            environmentRepository.save(environment);
        }

        log.info("Seeded demo user admin@devops.local / Admin123!");
    }
}
