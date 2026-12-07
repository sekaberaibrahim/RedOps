package com.redops.modules.web;

import com.redops.models.Finding;
import com.redops.models.Severity;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class HttpSecurityChecker {
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    public List<Finding> check(String url) {
        List<Finding> findings = new ArrayList<>();
        String normalized = url.startsWith("http://") || url.startsWith("https://") ? url : "https://" + url;

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(normalized))
                    .timeout(Duration.ofSeconds(15))
                    .header("User-Agent", "RedOps/1.0 (+authorized-security-assessment)")
                    .GET()
                    .build();

            HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
            Map<String, List<String>> headers = response.headers().map();

            requireHeader(findings, headers, normalized, "strict-transport-security", "Missing HSTS header",
                    "Strict-Transport-Security is not set.", Severity.MEDIUM,
                    "Add: Strict-Transport-Security: max-age=31536000; includeSubDomains");
            requireHeader(findings, headers, normalized, "content-security-policy", "Missing Content-Security-Policy",
                    "No CSP header is reducing XSS and data-injection protections.", Severity.MEDIUM,
                    "Define a restrictive Content-Security-Policy for responses.");
            requireHeader(findings, headers, normalized, "x-content-type-options", "Missing X-Content-Type-Options",
                    "Browsers may MIME-sniff responses.", Severity.LOW,
                    "Add: X-Content-Type-Options: nosniff");

            if (!hasHeader(headers, "x-frame-options") && !hasHeader(headers, "content-security-policy")) {
                findings.add(finding("Missing clickjacking protection",
                        "No frame restriction header was found.", Severity.MEDIUM,
                        "Add X-Frame-Options or CSP frame-ancestors.", normalized));
            }

            if (hasHeader(headers, "server")) {
                findings.add(finding("Server technology disclosed",
                        "The Server response header may reveal implementation details.", Severity.LOW,
                        "Limit unnecessary server and framework version disclosure.", normalized));
            }

            if (!normalized.startsWith("https://") && response.uri().getScheme().equals("http")) {
                findings.add(finding("Insecure HTTP transport",
                        "The endpoint is served over unencrypted HTTP.", Severity.HIGH,
                        "Redirect HTTP to HTTPS and deploy TLS.", normalized));
            }
        } catch (Exception exception) {
            findings.add(finding("HTTP endpoint unreachable",
                    "Could not connect to " + normalized + ": " + exception.getMessage(), Severity.INFO,
                    "Verify connectivity, DNS, TLS, and firewall configuration.", normalized));
        }
        return findings;
    }

    private void requireHeader(List<Finding> findings, Map<String, List<String>> headers, String target,
                              String header, String title, String description,
                              Severity severity, String remediation) {
        if (!hasHeader(headers, header)) {
            findings.add(finding(title, description, severity, remediation, target));
        }
    }

    private boolean hasHeader(Map<String, List<String>> headers, String name) {
        for (Map.Entry<String, List<String>> entry : headers.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(name)) return true;
        }
        return false;
    }

    private Finding finding(String title, String description, Severity severity,
                           String remediation, String target) {
        return Finding.builder().title(title).description(description).severity(severity)
                .category("HTTP Security Headers").remediation(remediation).target(target).build();
    }
}
