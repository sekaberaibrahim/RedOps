package com.redops.models;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class Finding {
    private final String id;
    private final String title;
    private final String description;
    private final Severity severity;
    private final String category;
    private final String target;
    private final String evidence;
    private final String remediation;
    private final Instant discoveredAt;

    private Finding(Builder builder) {
        id = UUID.randomUUID().toString();
        title = builder.title;
        description = builder.description;
        severity = builder.severity;
        category = builder.category;
        target = builder.target;
        evidence = builder.evidence;
        remediation = builder.remediation;
        discoveredAt = Instant.now();
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public Severity getSeverity() { return severity; }
    public String getCategory() { return category; }
    public String getTarget() { return target; }
    public String getEvidence() { return evidence; }
    public String getRemediation() { return remediation; }
    public Instant getDiscoveredAt() { return discoveredAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String title = "Untitled";
        private String description = "";
        private Severity severity = Severity.INFO;
        private String category = "General";
        private String target = "";
        private String evidence = "";
        private String remediation = "";

        public Builder title(String value) { title = Objects.requireNonNull(value); return this; }
        public Builder description(String value) { description = value; return this; }
        public Builder severity(Severity value) { severity = Objects.requireNonNull(value); return this; }
        public Builder category(String value) { category = value; return this; }
        public Builder target(String value) { target = value; return this; }
        public Builder evidence(String value) { evidence = value; return this; }
        public Builder remediation(String value) { remediation = value; return this; }
        public Finding build() { return new Finding(this); }
    }

    @Override
    public String toString() {
        return "[" + severity.getLabel().toUpperCase() + "] " + title + " @ " + target;
    }
}
