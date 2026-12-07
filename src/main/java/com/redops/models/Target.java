package com.redops.models;

import java.net.InetAddress;
import java.net.UnknownHostException;

public class Target {
    private final String host;
    private final String resolvedIp;

    public Target(String host) throws UnknownHostException {
        this.host = host;
        this.resolvedIp = InetAddress.getByName(host).getHostAddress();
    }

    public String getHost() { return host; }
    public String getResolvedIp() { return resolvedIp; }

    @Override
    public String toString() {
        return host.equals(resolvedIp) ? host : host + " (" + resolvedIp + ")";
    }
}
