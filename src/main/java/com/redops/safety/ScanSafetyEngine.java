package com.redops.safety;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ScanSafetyEngine {
    private final JdbcTemplate jdbc;

    public ScanSafetyEngine(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public void validate(UUID tenantId, UUID engagementId, String target) {
        Map<String, Object> engagement;
        try {
            engagement = jdbc.queryForMap("""
                    select status, emergency_stop, approved_at, starts_at, ends_at
                    from engagements where id = ? and tenant_id = ?
                    """, engagementId, tenantId);
        } catch (RuntimeException exception) {
            throw new ScopeValidationException("Engagement does not exist in the current tenant");
        }

        if (!"APPROVED".equals(engagement.get("status"))) {
            throw new ScopeValidationException("Engagement is not approved");
        }
        if (Boolean.TRUE.equals(engagement.get("emergency_stop"))) {
            throw new ScopeValidationException("Emergency stop is active");
        }

        Instant now = Instant.now();
        Instant starts = engagement.get("starts_at") == null ? null
                : ((java.sql.Timestamp) engagement.get("starts_at")).toInstant();
        Instant ends = engagement.get("ends_at") == null ? null
                : ((java.sql.Timestamp) engagement.get("ends_at")).toInstant();
        if (starts != null && now.isBefore(starts)) throw new ScopeValidationException("Testing window has not started");
        if (ends != null && now.isAfter(ends)) throw new ScopeValidationException("Testing window has ended");

        List<String> allowed = jdbc.queryForList("""
                select target_value from engagement_scopes
                where engagement_id = ? and tenant_id = ? and excluded = false
                """, String.class, engagementId, tenantId);
        if (allowed.isEmpty()) throw new ScopeValidationException("No approved scope entries exist");

        boolean inScope = allowed.stream().anyMatch(value -> matchesScope(value, target));
        if (!inScope) throw new ScopeValidationException("Target is outside the approved engagement scope");

        List<String> excluded = jdbc.queryForList("""
                select target_value from engagement_scopes
                where engagement_id = ? and tenant_id = ? and excluded = true
                """, String.class, engagementId, tenantId);
        if (excluded.stream().anyMatch(value -> matchesScope(value, target))) {
            throw new ScopeValidationException("Target is explicitly excluded");
        }
    }

    private boolean matchesScope(String scope, String target) {
        if (scope.equals(target)) return true;
        if (scope.endsWith("/*")) return target.startsWith(scope.substring(0, scope.length() - 1));
        if (scope.startsWith("*.")) {
            String suffix = scope.substring(1);
            return target.endsWith(suffix);
        }
        return false;
    }
}
