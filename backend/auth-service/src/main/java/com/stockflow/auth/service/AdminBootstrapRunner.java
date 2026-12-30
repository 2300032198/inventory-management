package com.stockflow.auth.service;

import com.stockflow.auth.config.AuthProperties;
import com.stockflow.auth.domain.AuthEventType;
import com.stockflow.auth.domain.Role;
import com.stockflow.auth.domain.User;
import com.stockflow.auth.domain.UserStatus;
import com.stockflow.auth.repository.RoleRepository;
import com.stockflow.auth.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Controlled initial administrator bootstrap using environment-provided credentials.
 * Runs only when enabled and no ROLE_ADMIN account exists yet.
 * Never hardcodes or logs passwords.
 */
@Component
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);
    private static final String ADMIN_ROLE = "ROLE_ADMIN";

    private final AuthProperties authProperties;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthAuditService auditService;

    public AdminBootstrapRunner(
            AuthProperties authProperties,
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            AuthAuditService auditService
    ) {
        this.authProperties = authProperties;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        AuthProperties.BootstrapAdmin cfg = authProperties.bootstrapAdmin();
        if (cfg == null || !cfg.enabled()) {
            return;
        }
        if (userRepository.existsByRoleName(ADMIN_ROLE)) {
            log.info("Administrator account already exists; skipping bootstrap.");
            return;
        }
        if (cfg.email() == null || cfg.email().isBlank()
                || cfg.password() == null || cfg.password().length() < 12) {
            log.warn("Admin bootstrap skipped: INITIAL_ADMIN_EMAIL must be set and INITIAL_ADMIN_PASSWORD must be at least 12 characters.");
            return;
        }

        Role adminRole = roleRepository.findByName(ADMIN_ROLE)
                .orElseThrow(() -> new IllegalStateException("Required role ROLE_ADMIN not found in database"));

        String normalizedEmail = cfg.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            log.info("Bootstrap admin email already exists; skipping.");
            return;
        }

        User admin = new User(
                normalizedEmail,
                passwordEncoder.encode(cfg.password()),
                cfg.firstName() == null || cfg.firstName().isBlank() ? "System" : cfg.firstName(),
                cfg.lastName() == null || cfg.lastName().isBlank() ? "Administrator" : cfg.lastName(),
                UserStatus.ACTIVE
        );
        admin.addRole(adminRole);
        userRepository.saveAndFlush(admin);

        auditService.recordInCurrentTx(admin.getId(), admin.getEmail(), AuthEventType.ADMIN_BOOTSTRAPPED,
                true, "system", "bootstrap-runner", null);
        log.info("Initial administrator account provisioned successfully: userId={}", admin.getId());
    }
}
