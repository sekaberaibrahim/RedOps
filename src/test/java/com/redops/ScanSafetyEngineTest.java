package com.redops;

import com.redops.safety.ScopeValidationException;
import com.redops.safety.ScanSafetyEngine;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ScanSafetyEngineTest {
    @Test
    void rejectsEngagementOutsideApprovedScope() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        UUID tenant = UUID.randomUUID();
        UUID engagement = UUID.randomUUID();

        when(jdbc.queryForMap(anyString(), eq(engagement), eq(tenant))).thenReturn(Map.of(
                "status", "APPROVED", "emergency_stop", false,
                "approved_at", Timestamp.from(Instant.now().minusSeconds(60)),
                "starts_at", Timestamp.from(Instant.now().minusSeconds(60)),
                "ends_at", Timestamp.from(Instant.now().plusSeconds(3600))));
        when(jdbc.queryForList(anyString(), eq(String.class), eq(engagement), eq(tenant))).thenReturn(List.of("*.example.com"));

        ScanSafetyEngine engine = new ScanSafetyEngine(jdbc);
        assertThrows(ScopeValidationException.class,
                () -> engine.validate(tenant, engagement, "outside.invalid"));
    }
}
