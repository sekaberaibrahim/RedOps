package com.redops.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class AppConfig {
    private static final Properties PROPERTIES = new Properties();
    private static final AppConfig INSTANCE = new AppConfig();

    public static final String APP_NAME = "RedOps";
    public static final String APP_VERSION = "1.0.0";

    private AppConfig() {
        try (InputStream input = AppConfig.class.getResourceAsStream("/redops.properties")) {
            if (input != null) PROPERTIES.load(input);
        } catch (IOException ignored) {
        }
    }

    public static AppConfig get() { return INSTANCE; }

    public String get(String key, String defaultValue) {
        return PROPERTIES.getProperty(key, defaultValue);
    }

    public int getInt(String key, int defaultValue) {
        String value = PROPERTIES.getProperty(key);
        if (value == null) return defaultValue;
        try { return Integer.parseInt(value.trim()); }
        catch (NumberFormatException exception) { return defaultValue; }
    }

    public int defaultTimeoutMs() { return getInt("scanner.timeout.ms", 800); }
    public int defaultThreadCount() { return getInt("scanner.threads", 200); }
    public int defaultStartPort() { return getInt("scanner.port.start", 1); }
    public int defaultEndPort() { return getInt("scanner.port.end", 1024); }
    public boolean dbEnabled() { return Boolean.parseBoolean(get("db.enabled", "false")); }
    public String dbUrl() { return get("db.url", "jdbc:mysql://localhost:3306/redops"); }
    public String dbUser() { return get("db.user", "redops"); }
    public String dbPassword() { return get("db.password", ""); }
    public String reportsDir() { return get("reports.dir", "reports-output"); }
}
