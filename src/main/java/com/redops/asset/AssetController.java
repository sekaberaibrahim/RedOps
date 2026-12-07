package com.redops.asset;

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
@RequestMapping("/api/v1/assets")
public class AssetController {
    private final JdbcTemplate jdbc;
    private final AuditService audit;

    public AssetController(JdbcTemplate jdbc, AuditService audit) {
        this.jdbc = jdbc;
        this.audit = audit;
    }

    public record AssetRequest(@NotBlank String name,
                               @Pattern(regexp = "(?i)IP|DOMAIN|HOST|APPLICATION|CLOUD|NETWORK") String assetType,
                               @NotBlank String value,
                               @Pattern(regexp = "(?i)LOW|MEDIUM|HIGH|CRITICAL") String criticality,
                               String owner, String tags) {}

    @GetMapping
    public List<Map<String, Object>> list() {
        UUID tenantId = requireTenant();
        return jdbc.queryForList("select id, name, asset_type, value, criticality, status, owner, tags, created_at "
                + "from assets where tenant_id = ? order by created_at desc", tenantId);
    }

    @PostMapping
    public Map<String, Object> create(@Valid @RequestBody AssetRequest request) {
        UUID tenantId = requireTenant();
        UUID id = UUID.randomUUID();
        String assetType = request.assetType().trim().toUpperCase();
        String criticality = request.criticality().trim().toUpperCase();
        jdbc.update("insert into assets (id, tenant_id, name, asset_type, value, criticality, owner, tags) "
                        + "values (?, ?, ?, ?, ?, ?, ?, ?)", id, tenantId, request.name().trim(), assetType,
                request.value().trim(), criticality, request.owner(), request.tags());
        audit.record("api-user", "ASSET_CREATED", "ASSET", id.toString(), "SUCCESS",
                "Registered asset " + request.value(), null);
        return Map.of("id", id, "status", "ACTIVE");
    }

    private UUID requireTenant() {
        UUID tenantId = TenantContext.get();
        if (tenantId == null) throw new TenantRequiredException();
        return tenantId;
    }
}
