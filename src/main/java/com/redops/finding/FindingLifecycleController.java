package com.redops.finding;

import com.redops.audit.AuditService;
import com.redops.platform.tenant.TenantContext;
import com.redops.platform.tenant.TenantRequiredException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/findings")
public class FindingLifecycleController {
    private final JdbcTemplate jdbc;
    private final AuditService audit;

    public FindingLifecycleController(JdbcTemplate jdbc, AuditService audit) {
        this.jdbc = jdbc;
        this.audit = audit;
    }

    public record TransitionRequest(
            @Pattern(regexp = "UNDER_REVIEW|CONFIRMED|ASSIGNED|IN_PROGRESS|PENDING_RETEST|RESOLVED|RISK_ACCEPTED|CLOSED") String status,
            @NotBlank String reason,
            String assignedTo) {}

    @PostMapping("/{findingId}/transition")
    public Map<String, Object> transition(@PathVariable UUID findingId,
                                          @Valid @RequestBody TransitionRequest request) {
        UUID tenant = requireTenant();
        Map<String, Object> finding;
        try {
            finding = jdbc.queryForMap("select status from findings where id = ? and tenant_id = ?",
                    findingId, tenant);
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("Finding not found in tenant");
        }

        String oldStatus = (String) finding.get("status");
        if ("CLOSED".equals(oldStatus) && !"CLOSED".equals(request.status())) {
            throw new IllegalArgumentException("Closed findings require a separate reopen approval");
        }

        jdbc.update("""
                update findings set status = ?, owner = coalesce(?, owner),
                updated_at = current_timestamp
                where id = ? and tenant_id = ?
                """, request.status(), request.assignedTo(), findingId, tenant);
        jdbc.update("""
                insert into finding_status_history
                (id, tenant_id, finding_id, from_status, to_status, changed_by, reason)
                values (?, ?, ?, ?, ?, 'api-user', ?)
                """, UUID.randomUUID(), tenant, findingId, oldStatus, request.status(), request.reason());

        audit.record("api-user", "FINDING_STATUS_CHANGED", "FINDING", findingId.toString(),
                "SUCCESS", oldStatus + " -> " + request.status(), null);
        return Map.of("findingId", findingId, "fromStatus", oldStatus,
                "toStatus", request.status());
    }

    private UUID requireTenant() {
        UUID tenant = TenantContext.get();
        if (tenant == null) throw new TenantRequiredException();
        return tenant;
    }
}
