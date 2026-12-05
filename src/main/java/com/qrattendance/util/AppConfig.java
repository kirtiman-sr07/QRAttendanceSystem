package com.qrattendance.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Externalized runtime configuration with environment variable and JVM system property overrides.
 */
public final class AppConfig {

    private AppConfig() {}

    public static String getDbJdbcUrl() {
        String customUrl = readEnvOrProp("ATTENDANCE_DB_URL", "attendance.db.url");
        if (customUrl != null && !customUrl.isBlank()) {
            return customUrl.trim();
        }
        String dbPath = readEnvOrProp("ATTENDANCE_DB_PATH", "attendance.db.path");
        if (dbPath != null && !dbPath.isBlank()) {
            String clean = dbPath.trim();
            return clean.startsWith("jdbc:") ? clean : "jdbc:sqlite:" + clean;
        }
        return "jdbc:sqlite:attendance.db";
    }

    public static int getServerPort() {
        String raw = readEnvOrProp("ATTENDANCE_SERVER_PORT", "attendance.server.port");
        if (raw != null && !raw.isBlank()) {
            try {
                int parsed = Integer.parseInt(raw.trim());
                if (parsed > 0 && parsed <= 65535) {
                    return parsed;
                }
            } catch (NumberFormatException ignored) {}
        }
        return 8080;
    }

    public static Path getQrTempFilePath() {
        String customQr = readEnvOrProp("ATTENDANCE_QR_FILE", "attendance.qr.file");
        if (customQr != null && !customQr.isBlank()) {
            return Path.of(customQr.trim());
        }
        return Path.of("active_class_qr.png");
    }

    public static void cleanupTempQrFiles() {
        try {
            Files.deleteIfExists(getQrTempFilePath());
        } catch (IOException ignored) {}
    }

    private static String readEnvOrProp(String envKey, String propKey) {
        String sysProp = System.getProperty(propKey);
        if (sysProp != null && !sysProp.isBlank()) {
            return sysProp;
        }
        return System.getenv(envKey);
    }
}
