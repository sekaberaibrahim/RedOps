package com.redops.identity.mfa;

import com.redops.platform.tenant.TenantContext;
import com.redops.platform.tenant.TenantRequiredException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/mfa")
public class MfaController {
    private final JdbcTemplate jdbc;

    public MfaController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public record EnrollmentRequest(@Email String email,
                                    @Pattern(regexp = "TOTP|RECOVERY") String method) {}

    @PostMapping("/enroll")
    public Map<String, Object> enroll(@Valid @RequestBody EnrollmentRequest request) {
        UUID tenant = requireTenant();
        Map<String, Object> user;
        try {
            user = jdbc.queryForMap("select id from users where tenant_id = ? and lower(email) = lower(?)",
                    tenant, request.email());
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("User not found in tenant");
        }

        UUID id = UUID.randomUUID();
        byte[] secret = new byte[20];
        new SecureRandom().nextBytes(secret);
        String secretPlaceholder = "ENCRYPTED:" + Base64.getEncoder().encodeToString(secret);

        jdbc.update("""
                insert into mfa_enrollments (id, tenant_id, user_id, method, secret_key_encrypted)
                values (?, ?, ?, ?, ?)
                on conflict (tenant_id, user_id, method) do update
                set secret_key_encrypted = excluded.secret_key_encrypted
                """, id, tenant, user.get("id"), request.method(), secretPlaceholder);

        return Map.of("status", "ENROLLMENT_CREATED", "method", request.method(),
                "message", "Use a secret-management integration to deliver this secret securely");
    }

    @PostMapping("/verify")
    public Map<String, Object> verify(@RequestParam String email,
                                      @RequestParam String code) {
        requireTenant();
        if (!code.matches("\\d{6}")) {
            throw new IllegalArgumentException("MFA code must contain six digits");
        }
        throw new UnsupportedOperationException("Cryptographic TOTP verification requires a configured MFA provider");
    }

    private UUID requireTenant() {
        UUID tenant = TenantContext.get();
        if (tenant == null) throw new TenantRequiredException();
        return tenant;
    }
}
