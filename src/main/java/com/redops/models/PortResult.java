package com.redops.models;

import java.time.Instant;

public record PortResult(
        String host,
        int port,
        PortState state,
        String service,
        String banner,
        long latencyMs,
        Instant scannedAt
) {
    public enum PortState { OPEN, CLOSED, FILTERED, ERROR }

    public PortResult withBanner(String newBanner) {
        return new PortResult(host, port, state, service, newBanner, latencyMs, scannedAt);
    }
}
