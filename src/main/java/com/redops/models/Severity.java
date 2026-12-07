package com.redops.models;

public enum Severity {
    INFO(0, "Informational"), LOW(1, "Low"), MEDIUM(2, "Medium"),
    HIGH(3, "High"), CRITICAL(4, "Critical");

    private final int weight;
    private final String label;

    Severity(int weight, String label) {
        this.weight = weight;
        this.label = label;
    }

    public int getWeight() { return weight; }
    public String getLabel() { return label; }

    public static Severity fromWeight(int weight) {
        for (Severity severity : values()) {
            if (severity.weight == weight) return severity;
        }
        return INFO;
    }
}
