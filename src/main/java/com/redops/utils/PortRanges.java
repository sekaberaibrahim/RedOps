package com.redops.utils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

public final class PortRanges {
    private PortRanges() {}

    public static List<Integer> parse(String specification) {
        LinkedHashSet<Integer> ports = new LinkedHashSet<>();
        if (specification == null || specification.isBlank()) return List.of();

        for (String token : specification.split(",")) {
            String trimmed = token.trim();
            if (trimmed.isEmpty()) continue;
            int dash = trimmed.indexOf('-');
            if (dash < 0) {
                ports.add(parsePort(trimmed));
            } else {
                int start = parsePort(trimmed.substring(0, dash));
                int end = parsePort(trimmed.substring(dash + 1));
                if (start > end) { int temporary = start; start = end; end = temporary; }
                for (int port = start; port <= end; port++) ports.add(port);
            }
        }
        return new ArrayList<>(ports);
    }

    private static int parsePort(String value) {
        int port = Integer.parseInt(value.trim());
        if (port < 1 || port > 65535) throw new IllegalArgumentException("Port out of range: " + port);
        return port;
    }
}
