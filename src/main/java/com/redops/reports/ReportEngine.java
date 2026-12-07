package com.redops.reports;

import com.google.gson.GsonBuilder;
import com.redops.config.AppConfig;
import com.redops.models.Finding;
import com.redops.models.PortResult;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

public class ReportEngine {
    public record Report(String generatedAt, String target, List<PortResult> ports, List<Finding> findings) {}

    public Path writeJson(String target, List<PortResult> ports, List<Finding> findings) throws IOException {
        return write(target, ports, findings, "json", new GsonBuilder().setPrettyPrinting().create()
                .toJson(new Report(Instant.now().toString(), target, ports, findings)));
    }

    public Path writeHtml(String target, List<PortResult> ports, List<Finding> findings) throws IOException {
        StringBuilder html = new StringBuilder();
        html.append("<!doctype html><html><head><meta charset='utf-8'><title>RedOps Report</title>")
            .append("<style>body{font-family:Arial;margin:32px;color:#222}table{border-collapse:collapse;width:100%}th,td{border:1px solid #ccc;padding:8px;text-align:left}th{background:#f2f2f2}.finding{margin:12px 0;padding:12px;border-left:5px solid #d9534f}</style></head><body>")
            .append("<h1>RedOps Security Assessment</h1><p>Target: <b>").append(escape(target))
            .append("</b></p><p>Generated: ").append(Instant.now()).append("</p>")
            .append("<h2>Open Ports</h2><table><tr><th>Port</th><th>Service</th><th>Banner</th><th>Latency</th></tr>");

        for (PortResult port : ports) {
            html.append("<tr><td>").append(port.port()).append("</td><td>")
                    .append(escape(port.service())).append("</td><td>")
                    .append(escape(port.banner() == null ? "" : port.banner())).append("</td><td>")
                    .append(port.latencyMs()).append(" ms</td></tr>");
        }

        html.append("</table><h2>Findings</h2>");
        for (Finding finding : findings) {
            html.append("<section class='finding'><h3>").append(escape(finding.getTitle()))
                    .append("</h3><p><b>Severity:</b> ").append(finding.getSeverity().getLabel())
                    .append("</p><p>").append(escape(finding.getDescription())).append("</p><p><b>Remediation:</b> ")
                    .append(escape(finding.getRemediation())).append("</p></section>");
        }
        html.append("</body></html>");
        return write(target, ports, findings, "html", html.toString());
    }

    private Path write(String target, List<PortResult> ports, List<Finding> findings,
                       String extension, String content) throws IOException {
        Path directory = Path.of(AppConfig.get().reportsDir());
        Files.createDirectories(directory);
        String safeName = target.replaceAll("[^A-Za-z0-9.-]", "_");
        Path file = directory.resolve("redops-" + safeName + "-" + Instant.now().getEpochSecond() + "." + extension);
        Files.writeString(file, content, StandardCharsets.UTF_8);
        return file;
    }

    private String escape(String value) {
        return value == null ? "" : value.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;");
    }
}
