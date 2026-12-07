package com.redops.utils;

import java.util.Map;

public final class ServiceMap {
    private static final Map<Integer, String> SERVICES = Map.ofEntries(
        Map.entry(20, "ftp-data"), Map.entry(21, "ftp"), Map.entry(22, "ssh"),
        Map.entry(23, "telnet"), Map.entry(25, "smtp"), Map.entry(53, "dns"),
        Map.entry(80, "http"), Map.entry(110, "pop3"), Map.entry(135, "msrpc"),
        Map.entry(139, "netbios-ssn"), Map.entry(143, "imap"), Map.entry(389, "ldap"),
        Map.entry(443, "https"), Map.entry(445, "smb"), Map.entry(993, "imaps"),
        Map.entry(995, "pop3s"), Map.entry(1433, "mssql"), Map.entry(1521, "oracle"),
        Map.entry(3306, "mysql"), Map.entry(3389, "rdp"), Map.entry(5432, "postgresql"),
        Map.entry(5900, "vnc"), Map.entry(6379, "redis"), Map.entry(8080, "http-proxy"),
        Map.entry(8443, "https-alt"), Map.entry(9200, "elasticsearch"),
        Map.entry(27017, "mongodb")
    );

    private ServiceMap() {}

    public static String lookup(int port) {
        return SERVICES.getOrDefault(port, "unknown");
    }
}
