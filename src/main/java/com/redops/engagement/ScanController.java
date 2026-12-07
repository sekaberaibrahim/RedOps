package com.redops.engagement;

import com.redops.audit.AuditService;
import com.redops.platform.tenant.TenantContext;
import com.redops.platform.tenant.TenantRequiredException;
import com.redops.safety.ScanSafetyEngine;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/scans")
public class ScanController {
    private final JdbcTemplate jdbc;
    private final AuditService audit;
    private final ScanSafetyEngine safety;

    public ScanController(JdbcTemplate jdbc, AuditService audit, ScanSafetyEngine safety) {
        this.jdbc = jdbc;
        this.audit = audit;
        this.safety = safety;
    }

    public record ScanRequest(UUID engagementId, @NotBlank String target,
                              @NotBlank String portRange,
                              @Min(50) @Max(10000) int timeoutMs,
                              @Min(1) @Max(100) int concurrency) {}

    @PostMapping
    public Map<String, Object> queue(@Valid @RequestBody ScanRequest request) {
        UUID tenant = requireTenant();
        if (request.engagementId() == null) {
            throw new IllegalArgumentException("An approved engagement is required");
        }
        safety.validate(tenant, request.engagementId(), request.target());

        UUID scanId = UUID.randomUUID();
        jdbc.update("insert into scans (id, tenant_id, engagement_id, target, port_range, status, progress) "
                        + "values (?, ?, ?, ?, ?, 'QUEUED', 0)", scanId, tenant,
                request.engagementId(), request.target(), request.portRange());
        audit.record("api-user", "SCAN_QUEUED", "SCAN", scanId.toString(), "SUCCESS",
                "Controlled TCP scan queued", null);
        return Map.of("id", scanId, "status", "QUEUED", "execution", "requires worker approval");
    }

    private UUID requireTenant() {
        UUID tenant = TenantContext.get();
        if (tenant == null) throw new TenantRequiredException();
        return tenant;
    }
}
