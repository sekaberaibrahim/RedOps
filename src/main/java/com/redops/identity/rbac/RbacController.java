package com.redops.identity.rbac;

import com.redops.platform.tenant.TenantContext;
import com.redops.platform.tenant.TenantRequiredException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/rbac")
public class RbacController {
    private final JdbcTemplate jdbc;

    public RbacController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public record RoleRequest(@NotBlank String name) {}

    @GetMapping("/roles")
    public List<Map<String, Object>> roles() {
        UUID tenant = requireTenant();
        return jdbc.queryForList("select id, name from roles where tenant_id = ? order by name", tenant);
    }

    @PostMapping("/roles")
    public Map<String, Object> createRole(@Valid @RequestBody RoleRequest request) {
        UUID tenant = requireTenant();
        UUID id = UUID.randomUUID();
        jdbc.update("insert into roles (id, tenant_id, name) values (?, ?, ?)",
                id, tenant, request.name().trim());
        return Map.of("id", id, "name", request.name().trim());
    }

    @GetMapping("/permissions")
    public List<Map<String, Object>> permissions() {
        return jdbc.queryForList("select code, description from permissions order by code");
    }

    @PostMapping("/roles/{roleId}/permissions/{permissionCode}")
    public Map<String, Object> assignPermission(@PathVariable UUID roleId,
                                                @PathVariable String permissionCode) {
        UUID tenant = requireTenant();
        Integer count = jdbc.queryForObject("""
                select count(*) from roles r
                join permissions p on p.code = ?
                where r.id = ? and r.tenant_id = ?
                """, Integer.class, permissionCode, roleId, tenant);
        if (count == null || count == 0) throw new IllegalArgumentException("Role or permission not found");

        jdbc.update("""
                insert into role_permissions (role_id, permission_id)
                select r.id, p.id from roles r cross join permissions p
                where r.id = ? and r.tenant_id = ? and p.code = ?
                on conflict do nothing
                """, roleId, tenant, permissionCode);
        return Map.of("roleId", roleId, "permission", permissionCode, "status", "ASSIGNED");
    }

    private UUID requireTenant() {
        UUID tenant = TenantContext.get();
        if (tenant == null) throw new TenantRequiredException();
        return tenant;
    }
}
