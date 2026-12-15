package com.qrattendance.db;

import com.qrattendance.db.DatabaseManager.AuditRecord;
import com.qrattendance.db.DatabaseManager.LogStatus;
import com.qrattendance.db.DatabaseManager.StudentDirectoryRow;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Attendance marking, overrides, percentages, CSV export and audit logs. */
public final class AttendanceRepository {
    private AttendanceRepository() {
    }

    public static LogStatus addAttendanceLog(int classId, String studentRollNo, String status, String timestamp) {
        String sql = "INSERT INTO attendance_logs (class_id, student_roll_no, status, timestamp) VALUES (?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.open();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, classId);
            pstmt.setString(2, studentRollNo);
            pstmt.setString(3, status);
            pstmt.setString(4, DbUtil.formatDisplayTimestamp(timestamp));

            pstmt.executeUpdate();
            return LogStatus.SUCCESS;

        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("SQLITE_CONSTRAINT_UNIQUE")) {
                System.out.println("[SECURITY] Blocked duplicate check-in for Roll: " + studentRollNo + " in Session ID: " + classId);
                return LogStatus.DUPLICATE;
            }
            System.out.println("[DB ERROR] Error inserting attendance log: " + e.getMessage());
            return LogStatus.ERROR;
        }
    }

    public static void updateAttendanceStatus(String rollNo, int classId, String newStatus) {
        String sql = "UPDATE attendance_logs SET status = ? WHERE student_roll_no = ? AND class_id = ?";

        try (Connection conn = DatabaseConnection.open();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, newStatus);
            pstmt.setString(2, rollNo);
            pstmt.setInt(3, classId);

            int rowsAffected = pstmt.executeUpdate();
            if (rowsAffected > 0) {
                System.out.println("Successfully updated Roll No " + rollNo + " for Class ID " + classId + " to " + newStatus);
            } else {
                System.out.println("No matching attendance record found to update.");
            }
        } catch (SQLException e) {
            System.out.println("Error updating attendance status: " + e.getMessage());
        }
    }

    public static boolean overrideAttendanceStatus(
            int classId,
            String studentRollNo,
            String newStatus,
            String changedBy,
            String reason
    ) {
        if (studentRollNo == null || studentRollNo.trim().isEmpty()
                || newStatus == null || newStatus.trim().isEmpty()
                || reason == null || reason.trim().isEmpty()) {
            return false;
        }

        String cleanRoll = studentRollNo.trim();
        String cleanStatus = newStatus.trim().toUpperCase(Locale.ROOT);
        String cleanActor = (changedBy == null || changedBy.trim().isEmpty()) ? "HOD_ADMIN" : changedBy.trim();
        String cleanReason = reason.trim();
        String nowStr = DbUtil.nowTimestamp();

        String selectSql = "SELECT status FROM attendance_logs WHERE class_id = ? AND student_roll_no = ?";
        String updateSql = "UPDATE attendance_logs SET status = ? WHERE class_id = ? AND student_roll_no = ?";
        String insertLogSql = "INSERT INTO attendance_logs (class_id, student_roll_no, status, timestamp) VALUES (?, ?, ?, ?)";
        String auditSql = "INSERT INTO attendance_audit_log " +
                "(class_id, student_roll_no, old_status, new_status, changed_by, reason, changed_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.open()) {
            conn.setAutoCommit(false);

            String oldStatus = "ABSENT";
            boolean rowExists = false;

            try (PreparedStatement selStmt = conn.prepareStatement(selectSql)) {
                selStmt.setInt(1, classId);
                selStmt.setString(2, cleanRoll);
                try (ResultSet rs = selStmt.executeQuery()) {
                    if (rs.next()) {
                        rowExists = true;
                        oldStatus = rs.getString("status");
                    }
                }
            }

            if (rowExists) {
                try (PreparedStatement updStmt = conn.prepareStatement(updateSql)) {
                    updStmt.setString(1, cleanStatus);
                    updStmt.setInt(2, classId);
                    updStmt.setString(3, cleanRoll);
                    updStmt.executeUpdate();
                }
            } else {
                try (PreparedStatement insStmt = conn.prepareStatement(insertLogSql)) {
                    insStmt.setInt(1, classId);
                    insStmt.setString(2, cleanRoll);
                    insStmt.setString(3, cleanStatus);
                    insStmt.setString(4, nowStr);
                    insStmt.executeUpdate();
                }
            }

            try (PreparedStatement audStmt = conn.prepareStatement(auditSql)) {
                audStmt.setInt(1, classId);
                audStmt.setString(2, cleanRoll);
                audStmt.setString(3, oldStatus);
                audStmt.setString(4, cleanStatus);
                audStmt.setString(5, cleanActor);
                audStmt.setString(6, cleanReason);
                audStmt.setString(7, nowStr);
                audStmt.executeUpdate();
            }

            conn.commit();
            System.out.println("[AUDIT] Session " + classId + " | Roll " + cleanRoll + ": " + oldStatus + " -> " + cleanStatus + " by " + cleanActor);
            return true;

        } catch (SQLException e) {
            System.out.println("[DB ERROR] Override transaction failed: " + e.getMessage());
            return false;
        }
    }

    public static void checkAttendancePercentages() {
        String sql = "SELECT a.student_roll_no, " +
                "COUNT(*) AS total_classes, " +
                "SUM(CASE WHEN a.status = 'PRESENT' OR a.status = 'ON-DUTY' THEN 1 ELSE 0 END) AS present_classes " +
                "FROM attendance_logs a " +
                "INNER JOIN classes c ON a.class_id = c.class_id " +
                "WHERE UPPER(COALESCE(c.status, 'ACTIVE')) <> 'CANCELLED' " +
                "GROUP BY a.student_roll_no";

        try (Connection conn = DatabaseConnection.open();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            System.out.println("\n--- ATTENDANCE PERCENTAGE REPORT ---");
            boolean hasRecords = false;
            while (rs.next()) {
                hasRecords = true;
                String rollNo = rs.getString("student_roll_no");
                int totalClasses = rs.getInt("total_classes");
                int presentClasses = rs.getInt("present_classes");
                double percentage = totalClasses > 0 ? ((double) presentClasses / totalClasses) * 100.0 : 0.0;

                System.out.println("Roll No: " + rollNo + " | Attended: " + presentClasses + "/" + totalClasses +
                        " | Percentage: " + String.format("%.2f", percentage) + "%");
                if (percentage < 75.0) {
                    System.out.println("  ⚠️ WARNING: Attendance is below 75% threshold!");
                }
            }
            if (!hasRecords) {
                System.out.println("No attendance logs found in database yet.");
            }
        } catch (SQLException e) {
            System.out.println("Error calculating attendance: " + e.getMessage());
        }
    }

    public static List<AuditRecord> getAuditLogs(String departmentFilter, String typeFilter, int limit) {
        List<AuditRecord> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT a.audit_id, a.class_id, " +
                        "COALESCE(c.department, 'BCA') AS dept, " +
                        "COALESCE(c.class_section, 'BCA-2026-A') AS sec, " +
                        "COALESCE(c.subject_name, 'CLASS') AS subj, " +
                        "a.student_roll_no, a.old_status, a.new_status, a.changed_by, a.reason, a.changed_at " +
                        "FROM attendance_audit_log a " +
                        "LEFT JOIN classes c ON a.class_id = c.class_id " +
                        "WHERE 1=1 "
        );
        List<String> params = new ArrayList<>();

        if (departmentFilter != null && !departmentFilter.isBlank()
                && !"ALL".equalsIgnoreCase(departmentFilter.trim())) {
            sql.append("AND UPPER(TRIM(COALESCE(c.department, 'BCA'))) = ? ");
            params.add(departmentFilter.trim().toUpperCase(Locale.ROOT));
        }
        if ("SESSION_VOID".equalsIgnoreCase(typeFilter)) {
            sql.append("AND UPPER(a.student_roll_no) = 'SESSION_VOID' ");
        } else if ("OVERRIDE".equalsIgnoreCase(typeFilter)) {
            sql.append("AND UPPER(a.student_roll_no) <> 'SESSION_VOID' ");
        }

        sql.append("ORDER BY a.audit_id DESC LIMIT ").append(Math.max(1, limit));

        try (Connection conn = DatabaseConnection.open();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new AuditRecord(
                            rs.getInt("audit_id"),
                            rs.getInt("class_id"),
                            rs.getString("dept"),
                            rs.getString("sec"),
                            rs.getString("subj"),
                            rs.getString("student_roll_no"),
                            rs.getString("old_status"),
                            rs.getString("new_status"),
                            rs.getString("changed_by"),
                            rs.getString("reason"),
                            DbUtil.formatDisplayTimestamp(rs.getString("changed_at"))
                    ));
                }
            }
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Failed to load audit logs: " + e.getMessage());
        }
        return list;
    }

    public static String exportStudentDirectoryCsv(
            String departmentFilter,
            String sectionFilter,
            String searchFilter
    ) {
        List<StudentDirectoryRow> rows = getStudentDirectory(departmentFilter, sectionFilter, searchFilter);
        StringBuilder csv = new StringBuilder();
        csv.append("Roll No,Student Name,Email,Department,Class Section,Attended Periods,Conducted Periods,Period %,Attended Days,Working Days,Day %,Standing\n");
        for (StudentDirectoryRow r : rows) {
            csv.append(csvEscape(r.rollNo)).append(',')
                    .append(csvEscape(r.name)).append(',')
                    .append(csvEscape(r.email)).append(',')
                    .append(csvEscape(r.department)).append(',')
                    .append(csvEscape(r.classSection)).append(',')
                    .append(r.attendedPeriods).append(',')
                    .append(r.totalConductedPeriods).append(',')
                    .append(String.format(Locale.ROOT, "%.1f%%", r.periodPercentage)).append(',')
                    .append(r.attendedDays).append(',')
                    .append(r.totalWorkingDays).append(',')
                    .append(String.format(Locale.ROOT, "%.1f%%", r.dayPercentage)).append(',')
                    .append(csvEscape(r.standing)).append('\n');
        }
        return csv.toString();
    }

    private static String csvEscape(String value) {
        if (value == null) {
            return "\"\"";
        }
        String safe = value.trim();
        if (!safe.isEmpty() && ("=+-@".indexOf(safe.charAt(0)) >= 0)) {
            safe = "'" + safe;
        }
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    /**
     * Calculates Period-wise and Day-wise attendance strictly from actual conducted
     * sessions (status != CANCELLED), never assuming a fixed 5 periods per day.
     */
    public static List<StudentDirectoryRow> getStudentDirectory(
            String departmentFilter,
            String sectionFilter,
            String searchFilter
    ) {
        List<StudentDirectoryRow> rows = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT s.roll_no, s.name, s.email, " +
                        "COALESCE(s.department, 'BCA') AS department, " +
                        "COALESCE(s.class_section, 'BCA-2026-A') AS class_section, " +
                        "COUNT(c.class_id) AS total_periods, " +
                        "COALESCE(SUM(CASE WHEN UPPER(a.status) IN ('PRESENT', 'ON-DUTY') THEN 1 ELSE 0 END), 0) AS attended_periods, " +
                        "COUNT(DISTINCT SUBSTR(REPLACE(c.date_time, 'T', ' '), 1, 10)) AS working_days, " +
                        "COUNT(DISTINCT CASE WHEN UPPER(a.status) IN ('PRESENT', 'ON-DUTY') " +
                        "    THEN SUBSTR(REPLACE(c.date_time, 'T', ' '), 1, 10) END) AS attended_days " +
                        "FROM students s " +
                        "LEFT JOIN attendance_logs a ON UPPER(s.roll_no) = UPPER(a.student_roll_no) " +
                        "LEFT JOIN classes c ON a.class_id = c.class_id " +
                        "    AND UPPER(COALESCE(c.status, 'ACTIVE')) <> 'CANCELLED' " +
                        "WHERE 1=1 "
        );
        List<String> params = new ArrayList<>();

        if (departmentFilter != null && !departmentFilter.trim().isEmpty()
                && !"ALL".equalsIgnoreCase(departmentFilter.trim())) {
            sql.append("AND UPPER(TRIM(COALESCE(s.department, 'BCA'))) = ? ");
            params.add(departmentFilter.trim().toUpperCase(Locale.ROOT));
        }
        if (sectionFilter != null && !sectionFilter.trim().isEmpty()
                && !"ALL".equalsIgnoreCase(sectionFilter.trim())) {
            sql.append("AND UPPER(TRIM(COALESCE(s.class_section, 'BCA-2026-A'))) = ? ");
            params.add(sectionFilter.trim().toUpperCase(Locale.ROOT));
        }
        if (searchFilter != null && !searchFilter.trim().isEmpty()) {
            sql.append("AND (UPPER(s.roll_no) LIKE ? OR UPPER(s.name) LIKE ?) ");
            String q = "%" + searchFilter.trim().toUpperCase(Locale.ROOT) + "%";
            params.add(q);
            params.add(q);
        }
        sql.append("GROUP BY s.roll_no, s.name, s.email, s.department, s.class_section " +
                "ORDER BY department ASC, class_section ASC, s.roll_no ASC");

        try (Connection conn = DatabaseConnection.open();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String roll = rs.getString("roll_no");
                    String name = rs.getString("name");
                    String email = rs.getString("email");
                    String dept = rs.getString("department");
                    String sec = rs.getString("class_section");
                    int totalPeriods = rs.getInt("total_periods");
                    int attendedPeriods = rs.getInt("attended_periods");
                    int workingDays = rs.getInt("working_days");
                    int attendedDays = rs.getInt("attended_days");

                    double periodPct = totalPeriods > 0 ? ((double) attendedPeriods / totalPeriods) * 100.0 : 0.0;
                    double dayPct = workingDays > 0 ? ((double) attendedDays / workingDays) * 100.0 : 0.0;
                    String standing = totalPeriods == 0
                            ? "NO SESSIONS"
                            : (periodPct >= 75.0 ? "ELIGIBLE (>=75%)" : "BELOW 75%");

                    rows.add(new StudentDirectoryRow(
                            roll, name, email, dept, sec,
                            attendedPeriods, totalPeriods, periodPct,
                            attendedDays, workingDays, dayPct,
                            standing
                    ));
                }
            }
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Failed to load student directory: " + e.getMessage());
        }
        return rows;
    }

    public static String getStudentDetailReport(String rollNo) {
        if (rollNo == null || rollNo.trim().isEmpty()) {
            return "Select a student row to inspect individual attendance details.";
        }
        String cleanRoll = rollNo.trim().toUpperCase(Locale.ROOT);
        StringBuilder out = new StringBuilder();

        try (Connection conn = DatabaseConnection.open()) {
            String name = "Unknown";
            String dept = "BCA";
            String sec = "BCA-2026-A";
            String email = "";

            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT name, email, COALESCE(department, 'BCA') AS department, COALESCE(class_section, 'BCA-2026-A') AS class_section " +
                            "FROM students WHERE UPPER(roll_no) = ?")) {
                ps.setString(1, cleanRoll);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        name = rs.getString("name");
                        email = rs.getString("email");
                        dept = rs.getString("department");
                        sec = rs.getString("class_section");
                    }
                }
            }

            int totalPeriods = 0;
            int attendedPeriods = 0;
            Set<String> workingDays = new LinkedHashSet<>();
            Set<String> attendedDays = new LinkedHashSet<>();
            Map<String, int[]> subjectStats = new LinkedHashMap<>();

            String sql = "SELECT COALESCE(c.subject_name, 'CLASS') AS subj, " +
                    "SUBSTR(REPLACE(COALESCE(c.date_time, ''), 'T', ' '), 1, 10) AS day_str, " +
                    "a.status " +
                    "FROM attendance_logs a " +
                    "INNER JOIN classes c ON a.class_id = c.class_id " +
                    "WHERE UPPER(a.student_roll_no) = ? " +
                    "AND UPPER(COALESCE(c.status, 'ACTIVE')) <> 'CANCELLED' " +
                    "ORDER BY a.log_id ASC";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, cleanRoll);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String subj = rs.getString("subj");
                        String dayStr = rs.getString("day_str");
                        String st = rs.getString("status");

                        totalPeriods++;
                        if (dayStr != null && !dayStr.isBlank()) {
                            workingDays.add(dayStr);
                        }

                        boolean ok = "PRESENT".equalsIgnoreCase(st) || "ON-DUTY".equalsIgnoreCase(st);
                        if (ok) {
                            attendedPeriods++;
                            if (dayStr != null && !dayStr.isBlank()) {
                                attendedDays.add(dayStr);
                            }
                        }

                        int[] pair = subjectStats.computeIfAbsent(subj, k -> new int[]{0, 0});
                        pair[1]++;
                        if (ok) pair[0]++;
                    }
                }
            }

            double periodPct = totalPeriods > 0 ? ((double) attendedPeriods / totalPeriods) * 100.0 : 0.0;
            double dayPct = !workingDays.isEmpty() ? ((double) attendedDays.size() / workingDays.size()) * 100.0 : 0.0;
            String standing = totalPeriods == 0
                    ? "No conducted sessions logged yet"
                    : (periodPct >= 75.0 ? "Eligible (>= 75%)" : "Below 75% Shortage Warning");

            out.append("Student: ").append(name).append(" (").append(cleanRoll).append(")\n");
            out.append("Scope: ").append(dept).append(" • ").append(sec).append(" | Email: ").append(email).append("\n");
            out.append(String.format(
                    Locale.ROOT,
                    "Period-Wise: %d / %d conducted periods (%.1f%%)  |  Day-Wise: %d / %d working days (%.1f%%) — %s\n",
                    attendedPeriods, totalPeriods, periodPct, attendedDays.size(), workingDays.size(), dayPct, standing
            ));

            if (subjectStats.isEmpty()) {
                out.append("Subject Breakdown: No active/ended sessions logged yet (cancelled sessions excluded).");
            } else {
                out.append("Subject Breakdown (Conducted Sessions Only):\n");
                subjectStats.forEach((subj, pair) -> {
                    double sPct = pair[1] > 0 ? ((double) pair[0] / pair[1]) * 100.0 : 0.0;
                    out.append(String.format(Locale.ROOT, "  • %s: %d/%d (%.1f%%)\n", subj, pair[0], pair[1], sPct));
                });
            }
        } catch (SQLException e) {
            return "Error loading student detail: " + e.getMessage();
        }
        return out.toString().trim();
    }
}
