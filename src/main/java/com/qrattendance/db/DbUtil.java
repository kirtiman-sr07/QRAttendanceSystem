package com.qrattendance.db;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Shared timestamp helpers used by all repositories. */
public final class DbUtil {
    private static final DateTimeFormatter TS_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private DbUtil() {
    }

    public static String nowTimestamp() {
        return LocalDateTime.now().format(TS_FORMAT);
    }

    public static String formatDisplayTimestamp(String raw) {
        if (raw == null || raw.isBlank()) {
            return nowTimestamp();
        }
        String trimmed = raw.trim().replace('T', ' ');
        int dotIdx = trimmed.indexOf('.');
        if (dotIdx > 0) {
            trimmed = trimmed.substring(0, dotIdx);
        }
        return trimmed;
    }
}
