package com.redops.reporting;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/reports")
public class ExecutiveReportController {
    private final ExecutiveReportService service;

    public ExecutiveReportController(ExecutiveReportService service) { this.service = service; }

    @GetMapping("/executive-summary")
    public Map<String, Object> summary() {
        return service.executiveSummary();
    }
}
