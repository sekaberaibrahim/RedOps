package com.redops.evidence;

import com.redops.audit.AuditService;
import com.redops.platform.tenant.TenantContext;
import com.redops.platform.tenant.TenantRequiredException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/evidence")
public class EvidenceController {
    private final JdbcTemplate jdbc;
    private final AuditService audit;

    public EvidenceController(JdbcTemplate jdbc, AuditService audit) {
        this.jdbc = jdbc;
        this.audit = audit;
    }

    @PostMapping("/findings/{findingId}")
    public Map<String, Object> upload(@PathVariable UUID findingId,
                                      @RequestParam("file") MultipartFile file) throws Exception {
        UUID tenant = requireTenant();
        if (file.isEmpty()) throw new IllegalArgumentException("Evidence file is empty");
        if (file.getSize() > 25 * 1024 * 1024) throw new IllegalArgumentException("Evidence file exceeds 25 MB");

        byte[] bytes = file.getBytes();
        String sha256 = sha256(bytes);
        UUID evidenceId = UUID.randomUUID();
        String storageKey = "protected-evidence/" + tenant + "/" + findingId + "/" + evidenceId;

        jdbc.update("""
                insert into evidence
                (id, tenant_id, finding_id, file_name, content_type, size_bytes, sha256, storage_key, collected_by)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, evidenceId, tenant, findingId, file.getOriginalFilename(), file.getContentType(),
                file.getSize(), sha256, storageKey, "api-user");

        audit.record("api-user", "EVIDENCE_UPLOADED", "EVIDENCE", evidenceId.toString(),
                "SUCCESS", "Stored metadata only; object-storage upload implementation is pending", null);
        return Map.of("id", evidenceId, "sha256", sha256, "status", "METADATA_RECORDED");
    }

    private UUID requireTenant() {
        UUID tenant = TenantContext.get();
        if (tenant == null) throw new TenantRequiredException();
        return tenant;
    }

    private String sha256(byte[] bytes) throws NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        return HexFormat.of().formatHex(digest.digest(bytes));
    }
}
