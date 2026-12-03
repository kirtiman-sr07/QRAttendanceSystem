package com.qrattendance.util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.prefs.Preferences;

/**
 * Stores non-sensitive per-teacher UI defaults and input suggestions locally on the device.
 * Never stores passwords or secret session code words.
 */
public final class TeacherPreferenceCache {

    private static final Preferences PREFS =
            Preferences.userNodeForPackage(TeacherPreferenceCache.class);

    private TeacherPreferenceCache() {}

    private static String key(String teacherId, String suffix) {
        String cleanId = (teacherId == null || teacherId.isBlank())
                ? "DEFAULT"
                : teacherId.trim().toUpperCase(Locale.ROOT);
        return "teacher." + cleanId + "." + suffix;
    }

    public static String getLastSection(String teacherId, String fallback) {
        return PREFS.get(key(teacherId, "lastSection"), fallback);
    }

    public static void setLastSection(String teacherId, String section) {
        if (section != null && !section.isBlank()) {
            String clean = section.trim().toUpperCase(Locale.ROOT);
            PREFS.put(key(teacherId, "lastSection"), clean);
            addHistoryItem(teacherId, "sections", clean);
        }
    }

    public static String getLastSubject(String teacherId, String fallback) {
        return PREFS.get(key(teacherId, "lastSubject"), fallback);
    }

    public static void setLastSubject(String teacherId, String subject) {
        if (subject != null && !subject.isBlank()) {
            String clean = subject.trim().toUpperCase(Locale.ROOT);
            PREFS.put(key(teacherId, "lastSubject"), clean);
            addHistoryItem(teacherId, "subjects", clean);
        }
    }

    public static String getLastPeriod(String teacherId, String fallback) {
        return PREFS.get(key(teacherId, "lastPeriod"), fallback);
    }

    public static void setLastPeriod(String teacherId, String period) {
        if (period != null && !period.isBlank()) {
            PREFS.put(key(teacherId, "lastPeriod"), period.trim());
        }
    }

    public static int getLastDurationMins(String teacherId, int fallback) {
        return PREFS.getInt(key(teacherId, "lastDurationMins"), fallback);
    }

    public static void setLastDurationMins(String teacherId, int durationMins) {
        if (durationMins > 0) {
            PREFS.putInt(key(teacherId, "lastDurationMins"), durationMins);
        }
    }

    public static List<String> getSavedSubjects(String teacherId) {
        return getHistoryList(teacherId, "subjects");
    }

    public static List<String> getSavedSections(String teacherId) {
        return getHistoryList(teacherId, "sections");
    }

    private static void addHistoryItem(String teacherId, String listName, String value) {
        Set<String> items = new LinkedHashSet<>(getHistoryList(teacherId, listName));
        items.add(value);
        List<String> trimmed = new ArrayList<>(items);
        if (trimmed.size() > 12) {
            trimmed = trimmed.subList(trimmed.size() - 12, trimmed.size());
        }
        PREFS.put(key(teacherId, "history." + listName), String.join("|", trimmed));
    }

    private static List<String> getHistoryList(String teacherId, String listName) {
        String raw = PREFS.get(key(teacherId, "history." + listName), "");
        if (raw.isBlank()) {
            return new ArrayList<>();
        }
        List<String> out = new ArrayList<>();
        for (String part : Arrays.asList(raw.split("\\|"))) {
            if (!part.isBlank()) {
                out.add(part.trim());
            }
        }
        return out;
    }
}
