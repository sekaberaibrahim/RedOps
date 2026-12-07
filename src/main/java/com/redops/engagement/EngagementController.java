package com.redops.engagement;

import com.redops.audit.AuditService;
import com.redops.platform.tenant.TenantContext;
import com.redops.platform.tenant.TenantRequiredException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/engagements")
public class EngagementController {
    private final JdbcTemplate jdbc;
    private final AuditService audit;

    public EngagementController(JdbcTemplate jdbc, AuditService audit) {
        this.jdbc = jdbc;
        this.audit = audit;
    }

    public record EngagementRequest(@NotBlank String name, String owner, String objectives,
                                    String rulesOfEngagement, Instant startsAt, Instant endsAt) {}

    @GetMapping
    public List<Map<String, Object>> list() {
        UUID tenant = requireTenant();
        return jdbc.queryForList("select id, name, status, owner, objectives, rules_of_engagement, starts_at, ends_at, approved_at "
                + "from engagements where tenant_id = ? order by created_at desc", tenant);
    }

    @PostMapping
    public Map<String, Object> create(@Valid @RequestBody EngagementRequest request) {
        UUID tenant = requireTenant();
        UUID id = UUID.randomUUID();
        jdbc.update("insert into engagements (id, tenant_id, name, owner, objectives, rules_of_engagement, starts_at, ends_at) "
                        + "values (?, ?, ?, ?, ?, ?, ?, ?)", id, tenant, request.name(), request.owner(),
                request.objectives(), request.rulesOfEngagement(), request.startsAt(), request.endsAt());
        audit.record("api-user", "ENGAGEMENT_CREATED", "ENGAGEMENT", id.toString(), "SUCCESS", null, null);
        return Map.of("id", id, "status", "DRAFT");
    }

    private UUID requireTenant() {
        UUID tenant = TenantContext.get();
        if (tenant == null) throw new TenantRequiredException();
        return tenant;
    }
}
