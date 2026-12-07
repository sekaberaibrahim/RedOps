package com.redops.reporting;

import com.redops.platform.tenant.TenantContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

@Service
public class ExecutiveReportService {
    private final JdbcTemplate jdbc;

    public ExecutiveReportService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public Map<String, Object> executiveSummary() {
        UUID tenant = TenantContext.get();
        if (tenant == null) throw new IllegalStateException("Tenant context is required");

        Integer assets = jdbc.queryForObject("select count(*) from assets where tenant_id = ?", Integer.class, tenant);
        Integer findings = jdbc.queryForObject("select count(*) from findings where tenant_id = ?", Integer.class, tenant);
        Integer critical = jdbc.queryForObject("select count(*) from findings where tenant_id = ? and severity = 'CRITICAL'", Integer.class, tenant);
        Integer engagements = jdbc.queryForObject("select count(*) from engagements where tenant_id = ? and status = 'APPROVED'", Integer.class, tenant);

        return Map.of("assets", assets, "findings", findings,
                "criticalFindings", critical, "approvedEngagements", engagements);
    }
}
