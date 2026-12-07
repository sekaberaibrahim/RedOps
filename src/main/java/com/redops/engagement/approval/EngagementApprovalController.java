package com.redops.engagement.approval;

import com.redops.audit.AuditService;
import com.redops.platform.tenant.TenantContext;
import com.redops.platform.tenant.TenantRequiredException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/engagements")
public class EngagementApprovalController {
    private final JdbcTemplate jdbc;
    private final AuditService audit;

    public EngagementApprovalController(JdbcTemplate jdbc, AuditService audit) {
        this.jdbc = jdbc;
        this.audit = audit;
    }

    public record ScopeRequest(@NotBlank String target, boolean excluded) {}

    @PostMapping("/{engagementId}/scopes")
    public Map<String, Object> addScope(@PathVariable UUID engagementId,
                                        @Valid @RequestBody ScopeRequest request) {
        UUID tenant = requireTenant();
        UUID id = UUID.randomUUID();
        jdbc.update("""
                insert into engagement_scopes_detailed
                (id, engagement_id, tenant_id, target, included, approved)
                select ?, ?, ?, ?, ?, false
                where exists (
                    select 1 from engagements
                    where id = ? and tenant_id = ?
                )
                """, id, engagementId, tenant, request.target(), !request.excluded(), engagementId, tenant);
        audit.record("api-user", "ENGAGEMENT_SCOPE_CHANGED", "ENGAGEMENT", engagementId.toString(),
                "SUCCESS", "Target scope changed", null);
        return Map.of("id", id, "target", request.target(), "status", "PENDING_APPROVAL");
    }

    @PostMapping("/{engagementId}/approve")
    public Map<String, Object> approve(@PathVariable UUID engagementId) {
        UUID tenant = requireTenant();
        Integer pending = jdbc.queryForObject("""
                select count(*) from engagement_scopes_detailed
                where engagement_id = ? and tenant_id = ? and included = true and approved = false
                """, Integer.class, engagementId, tenant);
        if (pending != null && pending > 0) {
            throw new IllegalArgumentException("All included scope entries require approval");
        }

        int updated = jdbc.update("""
                update engagements set status = 'APPROVED', approved_at = current_timestamp
                where id = ? and tenant_id = ?
                """, engagementId, tenant);
        if (updated == 0) throw new IllegalArgumentException("Engagement not found in tenant");

        audit.record("api-user", "ENGAGEMENT_APPROVED", "ENGAGEMENT", engagementId.toString(),
                "SUCCESS", null, null);
        return Map.of("engagementId", engagementId, "status", "APPROVED");
    }

    private UUID requireTenant() {
        UUID tenant = TenantContext.get();
        if (tenant == null) throw new TenantRequiredException();
        return tenant;
    }
}
