package com.redops.modules.recon;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.List;

public class DnsEnumerator {
    public List<String> resolve(String hostname) {
        try {
            return Arrays.stream(InetAddress.getAllByName(hostname))
                    .map(InetAddress::getHostAddress)
                    .distinct()
                    .toList();
        } catch (UnknownHostException exception) {
            return List.of();
        }
    }

    public String canonicalName(String hostname) {
        try { return InetAddress.getByName(hostname).getCanonicalHostName(); }
        catch (UnknownHostException exception) { return hostname; }
    }
}
