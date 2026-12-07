package com.redops.identity;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class StartupUserBootstrap implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(StartupUserBootstrap.class);

    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;

    @Value("${REDOPS_BOOTSTRAP_TENANT_ID:}")
    private String tenantId;
    @Value("${REDOPS_BOOTSTRAP_EMAIL:}")
    private String email;
    @Value("${REDOPS_BOOTSTRAP_PASSWORD:}")
    private String password;

    public StartupUserBootstrap(JdbcTemplate jdbc, PasswordEncoder passwordEncoder) {
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (tenantId.isBlank() || email.isBlank() || password.isBlank()) return;

        UUID tenant;
        try {
            tenant = UUID.fromString(tenantId);
        } catch (RuntimeException exception) {
            log.error("Bootstrap tenant ID is not a valid UUID");
            return;
        }

        Integer tenantCount = jdbc.queryForObject("select count(*) from tenants where id = ?", Integer.class, tenant);
        if (tenantCount == null || tenantCount == 0) {
            log.error("Bootstrap tenant does not exist");
            return;
        }

        Integer userCount = jdbc.queryForObject(
                "select count(*) from users where tenant_id = ? and lower(email) = lower(?)",
                Integer.class, tenant, email.trim().toLowerCase());
        if (userCount != null && userCount > 0) return;

        if (password.length() < 14) {
            throw new IllegalStateException("REDOPS_BOOTSTRAP_PASSWORD must contain at least 14 characters");
        }

        jdbc.update("""
                insert into users (id, tenant_id, email, display_name, password_hash, status)
                values (?, ?, ?, 'Administrator', ?, 'ACTIVE')
                """, UUID.randomUUID(), tenant, email.trim().toLowerCase(),
                passwordEncoder.encode(password));
        log.info("Provisioned configured bootstrap administrator");
    }
}
