package com.redops.finding;

import com.redops.audit.AuditService;
import com.redops.platform.tenant.TenantContext;
import com.redops.platform.tenant.TenantRequiredException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/findings")
public class FindingController {
    private final JdbcTemplate jdbc;
    private final AuditService audit;

    public FindingController(JdbcTemplate jdbc, AuditService audit) {
        this.jdbc = jdbc;
        this.audit = audit;
    }

    public record FindingRequest(@NotBlank String title, String description,
                                 @Pattern(regexp = "INFO|LOW|MEDIUM|HIGH|CRITICAL") String severity,
                                 UUID assetId, String owner) {}

    @GetMapping
    public List<Map<String, Object>> list() {
        UUID tenant = requireTenant();
        return jdbc.queryForList("select id, reference_number, title, description, severity, cvss, status, owner, created_at "
                + "from findings where tenant_id = ? order by created_at desc", tenant);
    }

    @PostMapping
    public Map<String, Object> create(@Valid @RequestBody FindingRequest request) {
        UUID tenant = requireTenant();
        UUID id = UUID.randomUUID();
        String reference = "RED-" + id.toString().substring(0, 8).toUpperCase();
        jdbc.update("insert into findings (id, tenant_id, asset_id, reference_number, title, description, severity, status, owner) "
                        + "values (?, ?, ?, ?, ?, ?, ?, 'NEW', ?)", id, tenant, request.assetId(), reference,
                request.title(), request.description(), request.severity(), request.owner());
        audit.record("api-user", "FINDING_CREATED", "FINDING", id.toString(), "SUCCESS", null, null);
        return Map.of("id", id, "referenceNumber", reference, "status", "NEW");
    }

    private UUID requireTenant() {
        UUID tenant = TenantContext.get();
        if (tenant == null) throw new TenantRequiredException();
        return tenant;
    }
}
