package com.redops.identity;

import com.redops.audit.AuditService;
import com.redops.platform.tenant.TenantContext;
import com.redops.platform.tenant.TenantRequiredException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {
    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;
    private final AuditService audit;

    public UserController(JdbcTemplate jdbc, PasswordEncoder passwordEncoder, AuditService audit) {
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
        this.audit = audit;
    }

    public record ProvisionRequest(@Email @NotBlank String email,
                                   @NotBlank @Size(max = 255) String displayName,
                                   @NotBlank @Size(min = 14, max = 256) String initialPassword) {}

    @GetMapping
    public List<Map<String, Object>> list() {
        UUID tenant = requireTenant();
        return jdbc.queryForList("select id, email, display_name, status, mfa_enabled, created_at "
                + "from users where tenant_id = ? order by display_name", tenant);
    }

    @PostMapping
    public Map<String, Object> provision(@Valid @RequestBody ProvisionRequest request) {
        UUID tenant = requireTenant();
        UUID id = UUID.randomUUID();
        jdbc.update("""
                insert into users (id, tenant_id, email, display_name, password_hash, status)
                values (?, ?, ?, ?, ?, 'ACTIVE')
                """, id, tenant, request.email().trim().toLowerCase(), request.displayName(),
                passwordEncoder.encode(request.initialPassword()));
        audit.record("api-user", "USER_PROVISIONED", "USER", id.toString(), "SUCCESS", null, null);
        return Map.of("id", id, "email", request.email().trim().toLowerCase(), "status", "ACTIVE");
    }

    @PatchMapping("/{id}/suspend")
    public Map<String, Object> suspend(@PathVariable UUID id) {
        UUID tenant = requireTenant();
        int updated = jdbc.update("update users set status = 'SUSPENDED', updated_at = current_timestamp "
                + "where id = ? and tenant_id = ?", id, tenant);
        if (updated == 0) throw new IllegalArgumentException("User not found in tenant");
        audit.record("api-user", "USER_SUSPENDED", "USER", id.toString(), "SUCCESS", null, null);
        return Map.of("id", id, "status", "SUSPENDED");
    }

    private UUID requireTenant() {
        UUID tenant = TenantContext.get();
        if (tenant == null) throw new TenantRequiredException();
        return tenant;
    }
}
