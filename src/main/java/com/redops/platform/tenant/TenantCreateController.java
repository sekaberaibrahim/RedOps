package com.redops.platform.tenant;

import com.redops.audit.AuditService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tenants")
public class TenantCreateController {
    private final JdbcTemplate jdbc;
    private final AuditService audit;

    public TenantCreateController(JdbcTemplate jdbc, AuditService audit) {
        this.jdbc = jdbc;
        this.audit = audit;
    }

    public record TenantRequest(@NotBlank String name, @NotBlank String slug) {}

    @PostMapping
    public Map<String, Object> create(@Valid @RequestBody TenantRequest request) {
        UUID id = UUID.randomUUID();
        jdbc.update("insert into tenants (id, name, slug, status) values (?, ?, ?, 'ACTIVE')",
                id, request.name(), request.slug().toLowerCase().replaceAll("[^a-z0-9-]", "-"));
        TenantContext.set(id);
        try {
            audit.record("api-user", "TENANT_CREATED", "TENANT", id.toString(), "SUCCESS", null, null);
        } finally {
            TenantContext.clear();
        }
        return Map.of("id", id, "name", request.name(), "status", "ACTIVE");
    }
}
