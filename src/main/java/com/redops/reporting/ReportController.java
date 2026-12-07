package com.redops.reporting;

import com.redops.platform.tenant.TenantContext;
import com.redops.platform.tenant.TenantRequiredException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {
    private final JdbcTemplate jdbc;

    public ReportController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @GetMapping
    public List<Map<String, Object>> list() {
        UUID tenant = TenantContext.get();
        if (tenant == null) throw new TenantRequiredException();
        return jdbc.queryForList("select id, report_type, title, status, storage_key, created_at "
                + "from reports where tenant_id = ? order by created_at desc", tenant);
    }
}
