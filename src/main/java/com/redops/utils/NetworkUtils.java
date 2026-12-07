package com.redops.utils;

import java.net.InetAddress;
import java.net.UnknownHostException;

public final class NetworkUtils {
    private NetworkUtils() {}

    public static boolean isValidHost(String host) {
        if (host == null || host.isBlank()) return false;
        try { InetAddress.getByName(host); return true; }
        catch (UnknownHostException exception) { return false; }
    }

    public static boolean isLocalTarget(String host) {
        try {
            InetAddress address = InetAddress.getByName(host);
            return address.isLoopbackAddress() || address.isAnyLocalAddress();
        } catch (UnknownHostException exception) { return false; }
    }
}
