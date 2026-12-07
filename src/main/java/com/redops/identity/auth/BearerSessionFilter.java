package com.redops.identity.auth;

import com.redops.platform.tenant.TenantContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Component
public class BearerSessionFilter extends OncePerRequestFilter {
    private final JdbcTemplate jdbc;

    public BearerSessionFilter(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            try {
                String token = authorization.substring(7).trim();
                String hash = sha256(token);
                SessionPrincipal principal = jdbc.queryForObject("""
                        select s.tenant_id, s.user_id, u.email
                        from auth_sessions s
                        join users u on u.id = s.user_id
                        where s.token_hash = ? and s.revoked_at is null and s.expires_at > current_timestamp
                        """, (rs, row) -> new SessionPrincipal(
                        rs.getObject("tenant_id", UUID.class),
                        rs.getObject("user_id", UUID.class),
                        rs.getString("email")), hash);

                if (principal != null) {
                    TenantContext.set(principal.tenantId());
                    String tenantHeader = request.getHeader("X-Tenant-ID");
                    if (tenantHeader != null && !tenantHeader.isBlank()
                            && !principal.tenantId().equals(UUID.fromString(tenantHeader))) {
                        response.sendError(HttpServletResponse.SC_FORBIDDEN, "Tenant mismatch");
                        return;
                    }
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(principal.email(), null,
                                    List.of(new SimpleGrantedAuthority("ROLE_USER")));
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            } catch (RuntimeException ignored) {
                SecurityContextHolder.clearContext();
            }
        }

        try {
            chain.doFilter(request, response);
        } finally {
            TenantContext.clear();
            SecurityContextHolder.clearContext();
        }
    }

    private String sha256(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to hash session token", exception);
        }
    }

    private record SessionPrincipal(UUID tenantId, UUID userId, String email) {}
}
