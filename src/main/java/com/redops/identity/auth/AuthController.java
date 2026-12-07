package com.redops.identity.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;

    public AuthController(JdbcTemplate jdbc, PasswordEncoder passwordEncoder) {
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
    }

    public record LoginRequest(@Email @NotBlank String email, @NotBlank String password) {}
    public record LoginResponse(String accessToken, Instant expiresAt, UUID tenantId, String email) {}

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request,
                                   HttpServletRequest httpRequest) {
        try {
            Map<String, Object> user = jdbc.queryForMap("""
                    select id, tenant_id, email, password_hash, status
                    from users where lower(email) = lower(?)
                    """, request.email());

            if (!"ACTIVE".equals(user.get("status"))
                    || !passwordEncoder.matches(request.password(), (String) user.get("password_hash"))) {
                return unauthenticated(request.email(), httpRequest);
            }

            UUID tenantId = (UUID) user.get("tenant_id");
            UUID sessionId = UUID.randomUUID();
            String token = generateToken();
            Instant expiresAt = Instant.now().plusSeconds(8 * 60 * 60);

            jdbc.update("""
                    insert into auth_sessions (id, tenant_id, user_id, token_hash, expires_at)
                    values (?, ?, ?, ?, ?)
                    """, sessionId, tenantId, user.get("id"), sha256(token),
                    java.sql.Timestamp.from(expiresAt));
            jdbc.update("insert into login_events (id, tenant_id, email, outcome, source_ip) "
                            + "values (?, ?, ?, 'SUCCESS', ?)", UUID.randomUUID(), tenantId,
                    request.email(), httpRequest.getRemoteAddr());

            return ResponseEntity.ok(new LoginResponse(token, expiresAt, tenantId,
                    (String) user.get("email")));
        } catch (RuntimeException exception) {
            return unauthenticated(request.email(), httpRequest);
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout(@RequestHeader("Authorization") String authorization) {
        if (!authorization.startsWith("Bearer ")) return ResponseEntity.badRequest().build();
        String token = authorization.substring(7).trim();
        jdbc.update("update auth_sessions set revoked_at = current_timestamp where token_hash = ?",
                sha256(token));
        return ResponseEntity.ok(Map.of("status", "LOGGED_OUT"));
    }

    @PostMapping("/password-reset")
    public ResponseEntity<Map<String, Object>> passwordReset(@Valid @RequestBody Map<String, String> body,
                                                             HttpServletRequest request) {
        String email = body.getOrDefault("email", "").trim().toLowerCase();
        jdbc.update("insert into login_events (id, email, outcome, source_ip) values (?, ?, 'PASSWORD_RESET_REQUESTED', ?)",
                UUID.randomUUID(), email, request.getRemoteAddr());
        return ResponseEntity.ok(Map.of("status", "If the account exists, reset instructions will be sent"));
    }

    private ResponseEntity<?> unauthenticated(String email, HttpServletRequest request) {
        try {
            jdbc.update("insert into login_events (id, email, outcome, source_ip) "
                            + "values (?, ?, 'FAILED', ?)", UUID.randomUUID(), email, request.getRemoteAddr());
        } catch (RuntimeException ignored) {}
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "Invalid credentials"));
    }

    private String generateToken() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to hash session token", exception);
        }
    }
}
