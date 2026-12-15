package com.qrattendance.db;

import com.qrattendance.db.DatabaseManager.SessionRecord;
import com.qrattendance.db.DatabaseManager.SessionReport;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Class session lifecycle (create / end / void) and shared college periods. */
public final class SessionRepository {
    private SessionRepository() {
    }

    // --- Shared College Periods (+ / -) ---
    public static List<String> getCollegePeriods() {
        List<String> periods = new ArrayList<>();
        String sql = "SELECT period_name FROM college_periods ORDER BY sort_order ASC, period_id ASC";
        try (Connection conn = DatabaseConnection.open();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                periods.add(rs.getString("period_name"));
            }
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Failed to load periods: " + e.getMessage());
        }
        if (periods.isEmpty()) {
            periods.add("Period 1");
        }
        return periods;
    }

    public static boolean addCollegePeriod(String periodName) {
        if (periodName == null || periodName.trim().isEmpty()) {
            return false;
        }
        String clean = periodName.trim();
        try (Connection conn = DatabaseConnection.open()) {
            int nextOrder = 1;
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery("SELECT COALESCE(MAX(sort_order), 0) + 1 FROM college_periods")) {
                if (rs.next()) {
                    nextOrder = rs.getInt(1);
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO college_periods (period_name, sort_order) VALUES (?, ?)")) {
                ps.setString(1, clean);
                ps.setInt(2, nextOrder);
                ps.executeUpdate();
                return true;
            }
        } catch (SQLException e) {
            System.out.println("[DB WARN] Could not add period '" + clean + "': " + e.getMessage());
            return false;
        }
    }

    public static boolean removeCollegePeriod(String periodName) {
        if (periodName == null || periodName.trim().isEmpty()) {
            return false;
        }
        try (Connection conn = DatabaseConnection.open()) {
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM college_periods")) {
                if (rs.next() && rs.getInt(1) <= 1) {
                    return false; // Keep at least 1 period slot
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM college_periods WHERE LOWER(TRIM(period_name)) = LOWER(TRIM(?))")) {
                ps.setString(1, periodName);
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Failed to remove period: " + e.getMessage());
            return false;
        }
    }

    // --- Session lifecycle ---
    public static int createClassSession(String subjectName, String teacherName, String dateTime) {
        return createClassSession(subjectName, teacherName, "BCA", "BCA-2026-A", "Period 1", 50, dateTime);
    }

    public static int createClassSession(
            String subjectName,
            String teacherName,
            String department,
            String classSection,
            String dateTime
    ) {
        return createClassSession(subjectName, teacherName, department, classSection, "Period 1", 50, dateTime);
    }

    public static int createClassSession(
            String subjectName,
            String teacherName,
            String department,
            String classSection,
            String periodName,
            int durationMins,
            String dateTime
    ) {
        String cleanDept = (department == null || department.trim().isEmpty())
                ? "BCA"
                : department.trim().toUpperCase(Locale.ROOT);
        String cleanSection = (classSection == null || classSection.trim().isEmpty())
                ? cleanDept + "-2026-A"
                : classSection.trim().toUpperCase(Locale.ROOT);
        String cleanPeriod = (periodName == null || periodName.trim().isEmpty())
                ? "Period 1"
                : periodName.trim();
        int cleanDuration = durationMins > 0 ? durationMins : 50;
        String cleanStart = DbUtil.formatDisplayTimestamp(dateTime);

        String sql = "INSERT INTO classes (subject_name, teacher_name, department, class_section, period_name, duration_mins, date_time, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, 'ACTIVE')";

        try (Connection conn = DatabaseConnection.open();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setString(1, subjectName);
            pstmt.setString(2, teacherName);
            pstmt.setString(3, cleanDept);
            pstmt.setString(4, cleanSection);
            pstmt.setString(5, cleanPeriod);
            pstmt.setInt(6, cleanDuration);
            pstmt.setString(7, cleanStart);
            pstmt.executeUpdate();

            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                if (keys.next()) {
                    int sessionId = keys.getInt(1);
                    System.out.println("[DB] Created session #" + sessionId + " (" + cleanDept + "/" + cleanSection + " • " + cleanPeriod + ", " + cleanDuration + "m)");
                    return sessionId;
                }
            }
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Failed to create class session: " + e.getMessage());
        }
        return 1;
    }

    /**
     * Cancel / Void (-) a mistaken or cancelled class session so it is excluded
     * from all period-wise and day-wise attendance denominators.
     */
    public static boolean cancelClassSession(int classId, String cancelledBy, String reason) {
        if (classId <= 0) {
            return false;
        }
        String nowStr = DbUtil.nowTimestamp();
        String actor = (cancelledBy == null || cancelledBy.isBlank()) ? "FACULTY" : cancelledBy.trim();
        String why = (reason == null || reason.isBlank()) ? "Session voided / cancelled" : reason.trim();

        try (Connection conn = DatabaseConnection.open()) {
            conn.setAutoCommit(false);

            int updated;
            try (PreparedStatement upd = conn.prepareStatement(
                    "UPDATE classes SET status = 'CANCELLED', ended_at = COALESCE(ended_at, ?) WHERE class_id = ?")) {
                upd.setString(1, nowStr);
                upd.setInt(2, classId);
                updated = upd.executeUpdate();
            }

            if (updated == 0) {
                conn.rollback();
                return false;
            }

            try (PreparedStatement aud = conn.prepareStatement(
                    "INSERT INTO attendance_audit_log (class_id, student_roll_no, old_status, new_status, changed_by, reason, changed_at) " +
                            "VALUES (?, 'SESSION_VOID', 'ACTIVE/ENDED', 'CANCELLED', ?, ?, ?)")) {
                aud.setInt(1, classId);
                aud.setString(2, actor);
                aud.setString(3, why);
                aud.setString(4, nowStr);
                aud.executeUpdate();
            }

            conn.commit();
            System.out.println("[LIFECYCLE] Voided/Cancelled Session #" + classId + " by " + actor);
            return true;
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Failed to cancel session: " + e.getMessage());
            return false;
        }
    }

    public static SessionReport endClassSessionAndSweepAbsent(int classId) {
        String nowStr = DbUtil.nowTimestamp();
        String subjectName = "CLASS";
        String teacherName = "Faculty";
        String department = "BCA";
        String classSection = "BCA-2026-A";
        String periodName = "Period 1";
        int durationMins = 50;
        String startedAt = nowStr;

        try (Connection conn = DatabaseConnection.open()) {
            conn.setAutoCommit(false);

            try (PreparedStatement sel = conn.prepareStatement(
                    "SELECT subject_name, teacher_name, COALESCE(department, 'BCA') AS department, " +
                            "COALESCE(class_section, 'BCA-2026-A') AS class_section, " +
                            "COALESCE(period_name, 'Period 1') AS period_name, " +
                            "COALESCE(duration_mins, 50) AS duration_mins, date_time " +
                            "FROM classes WHERE class_id = ?")) {
                sel.setInt(1, classId);
                try (ResultSet rs = sel.executeQuery()) {
                    if (rs.next()) {
                        subjectName = rs.getString("subject_name");
                        teacherName = rs.getString("teacher_name");
                        department = rs.getString("department");
                        classSection = rs.getString("class_section");
                        periodName = rs.getString("period_name");
                        durationMins = rs.getInt("duration_mins");
                        if (rs.getString("date_time") != null && !rs.getString("date_time").isBlank()) {
                            startedAt = DbUtil.formatDisplayTimestamp(rs.getString("date_time"));
                        }
                    }
                }
            }

            try (PreparedStatement upd = conn.prepareStatement(
                    "UPDATE classes SET status = 'ENDED', ended_at = COALESCE(ended_at, ?) " +
                            "WHERE class_id = ? AND UPPER(COALESCE(status, 'ACTIVE')) <> 'CANCELLED'")) {
                upd.setString(1, nowStr);
                upd.setInt(2, classId);
                upd.executeUpdate();
            }

            List<String[]> roster = new ArrayList<>();
            try (PreparedStatement psRoster = conn.prepareStatement(
                    "SELECT roll_no, name FROM students " +
                            "WHERE UPPER(TRIM(COALESCE(department, 'BCA'))) = ? " +
                            "AND UPPER(TRIM(COALESCE(class_section, 'BCA-2026-A'))) = ? " +
                            "ORDER BY roll_no ASC")) {
                psRoster.setString(1, department.trim().toUpperCase(Locale.ROOT));
                psRoster.setString(2, classSection.trim().toUpperCase(Locale.ROOT));
                try (ResultSet rs = psRoster.executeQuery()) {
                    while (rs.next()) {
                        roster.add(new String[]{rs.getString("roll_no"), rs.getString("name")});
                    }
                }
            }

            int newlyAbsent = 0;
            try (PreparedStatement insAbsent = conn.prepareStatement(
                    "INSERT OR IGNORE INTO attendance_logs (class_id, student_roll_no, status, timestamp) " +
                            "VALUES (?, ?, 'ABSENT', ?)")) {
                for (String[] student : roster) {
                    insAbsent.setInt(1, classId);
                    insAbsent.setString(2, student[0]);
                    insAbsent.setString(3, nowStr);
                    newlyAbsent += insAbsent.executeUpdate();
                }
            }

            int presentCount = 0;
            int onDutyCount = 0;
            int absentCount = 0;
            List<String> absentStudents = new ArrayList<>();

            String summarySql = "SELECT a.student_roll_no, COALESCE(s.name, a.student_roll_no) AS student_name, UPPER(a.status) AS st " +
                    "FROM attendance_logs a " +
                    "LEFT JOIN students s ON UPPER(a.student_roll_no) = UPPER(s.roll_no) " +
                    "WHERE a.class_id = ? " +
                    "ORDER BY a.student_roll_no ASC";

            try (PreparedStatement psLogs = conn.prepareStatement(summarySql)) {
                psLogs.setInt(1, classId);
                try (ResultSet rs = psLogs.executeQuery()) {
                    while (rs.next()) {
                        String roll = rs.getString("student_roll_no");
                        String name = rs.getString("student_name");
                        String st = rs.getString("st");
                        if ("PRESENT".equals(st)) {
                            presentCount++;
                        } else if ("ON-DUTY".equals(st)) {
                            onDutyCount++;
                        } else {
                            absentCount++;
                            absentStudents.add(roll + " — " + name);
                        }
                    }
                }
            }

            conn.commit();

            int totalRecorded = presentCount + onDutyCount + absentCount;
            int totalRoster = Math.max(roster.size(), totalRecorded);
            double turnoutPct = totalRoster > 0
                    ? (((double) (presentCount + onDutyCount)) / totalRoster) * 100.0
                    : 0.0;

            return new SessionReport(
                    classId,
                    subjectName,
                    teacherName,
                    department,
                    classSection,
                    periodName,
                    durationMins,
                    startedAt,
                    nowStr,
                    totalRoster,
                    presentCount,
                    onDutyCount,
                    absentCount,
                    newlyAbsent,
                    turnoutPct,
                    absentStudents
            );
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Failed to end session and sweep absent: " + e.getMessage());
            return new SessionReport(
                    classId, subjectName, teacherName, department, classSection,
                    periodName, durationMins, startedAt, nowStr, 0, 0, 0, 0, 0, 0.0, List.of()
            );
        }
    }

    public static List<SessionRecord> getRecentSessionsForDepartment(String departmentFilter, int limit) {
        List<SessionRecord> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT c.class_id, COALESCE(c.subject_name, 'CLASS') AS subj, " +
                        "COALESCE(c.teacher_name, 'Faculty') AS tname, " +
                        "COALESCE(c.department, 'BCA') AS dept, " +
                        "COALESCE(c.class_section, 'BCA-2026-A') AS sec, " +
                        "COALESCE(c.period_name, 'Period 1') AS pname, " +
                        "COALESCE(c.duration_mins, 50) AS dmins, " +
                        "COALESCE(c.status, 'ACTIVE') AS st, c.date_time, c.ended_at, " +
                        "COUNT(a.log_id) AS logged_count, " +
                        "COALESCE(SUM(CASE WHEN UPPER(a.status) IN ('PRESENT', 'ON-DUTY') THEN 1 ELSE 0 END), 0) AS attended_count " +
                        "FROM classes c " +
                        "LEFT JOIN attendance_logs a ON c.class_id = a.class_id " +
                        "WHERE 1=1 "
        );
        List<String> params = new ArrayList<>();
        if (departmentFilter != null && !departmentFilter.isBlank()
                && !"ALL".equalsIgnoreCase(departmentFilter.trim())) {
            sql.append("AND UPPER(TRIM(COALESCE(c.department, 'BCA'))) = ? ");
            params.add(departmentFilter.trim().toUpperCase(Locale.ROOT));
        }
        sql.append("GROUP BY c.class_id ORDER BY c.class_id DESC LIMIT ").append(Math.max(1, limit));

        try (Connection conn = DatabaseConnection.open();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String endRaw = rs.getString("ended_at");
                    list.add(new SessionRecord(
                            rs.getInt("class_id"),
                            rs.getString("subj"),
                            rs.getString("tname"),
                            rs.getString("dept"),
                            rs.getString("sec"),
                            rs.getString("pname"),
                            rs.getInt("dmins"),
                            DbUtil.formatDisplayTimestamp(rs.getString("date_time")),
                            (endRaw == null || endRaw.isBlank()) ? "—" : DbUtil.formatDisplayTimestamp(endRaw),
                            rs.getString("st"),
                            rs.getInt("attended_count"),
                            rs.getInt("logged_count")
                    ));
                }
            }
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Failed to load recent sessions: " + e.getMessage());
        }
        return list;
    }

    public static String getSessionHistorySummary() {
        return getSessionHistorySummaryForDepartment("ALL");
    }

    public static String getSessionHistorySummaryForDepartment(String departmentFilter) {
        List<SessionRecord> sessions = getRecentSessionsForDepartment(departmentFilter, 15);
        if (sessions.isEmpty()) {
            return "No class sessions recorded for this scope yet.";
        }
        StringBuilder sb = new StringBuilder();
        for (SessionRecord s : sessions) {
            sb.append(String.format(
                    Locale.ROOT,
                    "#%d [%s] %s • %s (%dm) • %s/%s • %d/%d present • Start: %s | End: %s\n",
                    s.classId, s.status, s.subjectName, s.periodName, s.durationMins,
                    s.department, s.classSection, s.attendedCount, s.loggedCount, s.startedAt, s.endedAt
            ));
        }
        return sb.toString().trim();
    }

    public static int getDailySessionNumber(String datePrefix) {
        String sql = "SELECT COUNT(*) FROM classes WHERE date_time LIKE ? AND UPPER(COALESCE(status, 'ACTIVE')) <> 'CANCELLED'";
        try (Connection conn = DatabaseConnection.open();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, datePrefix + "%");
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return Math.max(1, rs.getInt(1));
                }
            }
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Failed to count daily sessions: " + e.getMessage());
        }
        return 1;
    }
}
