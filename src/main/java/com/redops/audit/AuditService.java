package com.redops.audit;

import com.redops.platform.tenant.TenantContext;
import com.redops.platform.tenant.TenantRequiredException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class AuditService {
    private final JdbcTemplate jdbc;

    public AuditService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void record(String actor, String action, String resourceType, String resourceId,
                       String outcome, String details, String sourceIp) {
        UUID tenantId = TenantContext.get();
        if (tenantId == null) throw new TenantRequiredException();
        jdbc.update("""
                insert into audit_logs
                (id, tenant_id, actor, action, resource_type, resource_id, outcome, details, source_ip)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, UUID.randomUUID(), tenantId, actor, action, resourceType,
                resourceId, outcome, details, sourceIp);
    }
}
