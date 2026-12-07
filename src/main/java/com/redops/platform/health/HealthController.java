package com.redops.platform.health;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class HealthController {
    private final JdbcTemplate jdbcTemplate;

    public HealthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        String databaseStatus;
        try {
            jdbcTemplate.queryForObject("select 1", Integer.class);
            databaseStatus = "connected";
        } catch (RuntimeException exception) {
            databaseStatus = "unavailable";
        }

        return Map.of(
                "status", "operational",
                "database", databaseStatus,
                "timestamp", Instant.now().toString()
        );
    }
}
