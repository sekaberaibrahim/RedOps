package com.redops.utils;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public final class BannerGrabber {
    private static final int BANNER_TIMEOUT_MS = 1500;
    private static final int MAX_BANNER_BYTES = 1024;

    private BannerGrabber() {}

    public static String grab(String host, int port, String guessedService) {
        String service = guessedService == null ? "" : guessedService.toLowerCase();
        if (service.contains("http")) {
            return grabHttp(host, port);
        }
        return grabPassive(host, port);
    }

    private static String grabPassive(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), BANNER_TIMEOUT_MS);
            socket.setSoTimeout(BANNER_TIMEOUT_MS);
            byte[] buffer = new byte[MAX_BANNER_BYTES];
            int bytesRead = socket.getInputStream().read(buffer);
            if (bytesRead <= 0) return "";
            return sanitize(new String(buffer, 0, bytesRead, StandardCharsets.ISO_8859_1));
        } catch (IOException exception) { return ""; }
    }

    private static String grabHttp(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), BANNER_TIMEOUT_MS);
            socket.setSoTimeout(BANNER_TIMEOUT_MS);
            OutputStream output = socket.getOutputStream();
            String request = "HEAD / HTTP/1.0\r\nHost: " + host
                    + "\r\nUser-Agent: RedOps/1.0\r\n\r\n";
            output.write(request.getBytes(StandardCharsets.US_ASCII));
            output.flush();

            InputStream input = socket.getInputStream();
            byte[] buffer = new byte[MAX_BANNER_BYTES];
            int bytesRead = input.read(buffer);
            if (bytesRead <= 0) return "";
            String response = new String(buffer, 0, bytesRead, StandardCharsets.ISO_8859_1);
            for (String line : response.split("\r\n")) {
                if (line.toLowerCase().startsWith("server:")) {
                    return line.substring(7).trim();
                }
            }
            int endOfLine = response.indexOf("\r\n");
            return endOfLine > 0 ? sanitize(response.substring(0, endOfLine)) : sanitize(response);
        } catch (IOException exception) { return ""; }
    }

    private static String sanitize(String value) {
        return value.replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]", "").trim();
    }
}
