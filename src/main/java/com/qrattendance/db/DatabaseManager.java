package com.qrattendance.db;

import com.qrattendance.util.AppConfig;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class DatabaseManager {
    private static String dbUrl() {
        return AppConfig.getDbJdbcUrl();
    }

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final DateTimeFormatter TS_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public enum LogStatus {
        SUCCESS,
        DUPLICATE,
        ERROR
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

    public static class TeacherInfo {
        public final String teacherId;
        public final String name;
        public final String department;

        public TeacherInfo(String teacherId, String name, String department) {
            this.teacherId = teacherId;
            this.name = name;
            this.department = department;
        }
    }

    public static class StudentProfile {
        public final String rollNo;
        public final String name;
        public final String email;
        public final String department;
        public final String classSection;

        public StudentProfile(String rollNo, String name, String email, String department, String classSection) {
            this.rollNo = rollNo;
            this.name = name;
            this.email = email;
            this.department = department;
            this.classSection = classSection;
        }
    }

    public static class StudentDirectoryRow {
        public final String rollNo;
        public final String name;
        public final String email;
        public final String department;
        public final String classSection;
        public final int attendedPeriods;
        public final int totalConductedPeriods;
        public final double periodPercentage;
        public final int attendedDays;
        public final int totalWorkingDays;
        public final double dayPercentage;
        public final String standing;

        public StudentDirectoryRow(
                String rollNo,
                String name,
                String email,
                String department,
                String classSection,
                int attendedPeriods,
                int totalConductedPeriods,
                double periodPercentage,
                int attendedDays,
                int totalWorkingDays,
                double dayPercentage,
                String standing
        ) {
            this.rollNo = rollNo;
            this.name = name;
            this.email = email;
            this.department = department;
            this.classSection = classSection;
            this.attendedPeriods = attendedPeriods;
            this.totalConductedPeriods = totalConductedPeriods;
            this.periodPercentage = periodPercentage;
            this.attendedDays = attendedDays;
            this.totalWorkingDays = totalWorkingDays;
            this.dayPercentage = dayPercentage;
            this.standing = standing;
        }
    }

    public static class SessionRecord {
        public final int classId;
        public final String subjectName;
        public final String teacherName;
        public final String department;
        public final String classSection;
        public final String periodName;
        public final int durationMins;
        public final String startedAt;
        public final String endedAt;
        public final String status;
        public final int attendedCount;
        public final int loggedCount;

        public SessionRecord(
                int classId,
                String subjectName,
                String teacherName,
                String department,
                String classSection,
                String periodName,
                int durationMins,
                String startedAt,
                String endedAt,
                String status,
                int attendedCount,
                int loggedCount
        ) {
            this.classId = classId;
            this.subjectName = subjectName;
            this.teacherName = teacherName;
            this.department = department;
            this.classSection = classSection;
            this.periodName = periodName;
            this.durationMins = durationMins;
            this.startedAt = startedAt;
            this.endedAt = endedAt;
            this.status = status;
            this.attendedCount = attendedCount;
            this.loggedCount = loggedCount;
        }

        @Override
        public String toString() {
            return String.format(
                    Locale.ROOT,
                    "#%d [%s] %s • %s (%dm) • %s/%s • %d/%d present • %s",
                    classId, status, subjectName, periodName, durationMins,
                    department, classSection, attendedCount, loggedCount, startedAt
            );
        }
    }

    public static class AuditRecord {
        public final int auditId;
        public final int classId;
        public final String department;
        public final String classSection;
        public final String subjectName;
        public final String studentRollNo;
        public final String oldStatus;
        public final String newStatus;
        public final String changedBy;
        public final String reason;
        public final String changedAt;

        public AuditRecord(
                int auditId,
                int classId,
                String department,
                String classSection,
                String subjectName,
                String studentRollNo,
                String oldStatus,
                String newStatus,
                String changedBy,
                String reason,
                String changedAt
        ) {
            this.auditId = auditId;
            this.classId = classId;
            this.department = department;
            this.classSection = classSection;
            this.subjectName = subjectName;
            this.studentRollNo = studentRollNo;
            this.oldStatus = oldStatus;
            this.newStatus = newStatus;
            this.changedBy = changedBy;
            this.reason = reason;
            this.changedAt = changedAt;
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

        try (Connection conn = DriverManager.getConnection(dbUrl());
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
                            formatDisplayTimestamp(rs.getString("changed_at"))
                    ));
                }
            }
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Failed to load audit logs: " + e.getMessage());
        }
        return list;
    }

    public static class PasswordResetRequest {
        public final int requestId;
        public final String role;
        public final String accountId;
        public final String note;
        public final String status;
        public final String requestedAt;
        public final String resolvedAt;

        public PasswordResetRequest(
                int requestId,
                String role,
                String accountId,
                String note,
                String status,
                String requestedAt,
                String resolvedAt
        ) {
            this.requestId = requestId;
            this.role = role;
            this.accountId = accountId;
            this.note = note;
            this.status = status;
            this.requestedAt = requestedAt;
            this.resolvedAt = resolvedAt;
        }
    }

    public static class SessionReport {
        public final int classId;
        public final String subjectName;
        public final String teacherName;
        public final String department;
        public final String classSection;
        public final String periodName;
        public final int durationMins;
        public final String startedAt;
        public final String endedAt;
        public final int totalRoster;
        public final int presentCount;
        public final int onDutyCount;
        public final int absentCount;
        public final int newlyMarkedAbsent;
        public final double turnoutPercentage;
        public final List<String> absentStudents;

        public SessionReport(
                int classId,
                String subjectName,
                String teacherName,
                String department,
                String classSection,
                String periodName,
                int durationMins,
                String startedAt,
                String endedAt,
                int totalRoster,
                int presentCount,
                int onDutyCount,
                int absentCount,
                int newlyMarkedAbsent,
                double turnoutPercentage,
                List<String> absentStudents
        ) {
            this.classId = classId;
            this.subjectName = subjectName;
            this.teacherName = teacherName;
            this.department = department;
            this.classSection = classSection;
            this.periodName = periodName;
            this.durationMins = durationMins;
            this.startedAt = startedAt;
            this.endedAt = endedAt;
            this.totalRoster = totalRoster;
            this.presentCount = presentCount;
            this.onDutyCount = onDutyCount;
            this.absentCount = absentCount;
            this.newlyMarkedAbsent = newlyMarkedAbsent;
            this.turnoutPercentage = turnoutPercentage;
            this.absentStudents = absentStudents;
        }

        public String formatSummary() {
            StringBuilder sb = new StringBuilder();
            sb.append("=== END-OF-SESSION ATTENDANCE REPORT ===\n");
            sb.append("Session #").append(classId).append(" • ").append(subjectName)
                    .append(" • ").append(periodName).append(" (").append(durationMins).append(" mins)\n");
            sb.append("Scope: ").append(department).append(" / ").append(classSection)
                    .append("  |  Faculty: ").append(teacherName).append("\n");
            sb.append("Started: ").append(startedAt).append("  |  Ended: ").append(endedAt).append("\n");
            sb.append(String.format(
                    Locale.ROOT,
                    "Turnout: %d / %d (%.1f%%)  [Present: %d | On-Duty: %d | Absent: %d]\n",
                    (presentCount + onDutyCount), totalRoster, turnoutPercentage, presentCount, onDutyCount, absentCount
            ));
            sb.append("Auto-Absent Sweep: ").append(newlyMarkedAbsent).append(" non-checked-in student(s) marked ABSENT.\n");
            if (absentStudents.isEmpty()) {
                sb.append("Absent List: None (100% attendance!)");
            } else {
                sb.append("Absent Students:\n");
                for (String s : absentStudents) {
                    sb.append("  • ").append(s).append("\n");
                }
            }
            return sb.toString().trim();
        }
    }

    public static void initializeDatabase() {
        try (Connection conn = DriverManager.getConnection(dbUrl());
             Statement stmt = conn.createStatement()) {

            String studentsSql = "CREATE TABLE IF NOT EXISTS students (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "roll_no TEXT UNIQUE NOT NULL, " +
                    "name TEXT NOT NULL, " +
                    "email TEXT NOT NULL, " +
                    "department TEXT NOT NULL DEFAULT 'BCA', " +
                    "class_section TEXT NOT NULL DEFAULT 'BCA-2026-A', " +
                    "password_hash TEXT NOT NULL" +
                    ");";
            stmt.execute(studentsSql);

            ensureColumnExists(conn, "students", "department", "TEXT NOT NULL DEFAULT 'BCA'");
            ensureColumnExists(conn, "students", "class_section", "TEXT NOT NULL DEFAULT 'BCA-2026-A'");

            stmt.execute("UPDATE students SET department = 'BCA' WHERE department IS NULL OR TRIM(department) = '';");
            stmt.execute("UPDATE students SET class_section = 'BCA-2026-A' WHERE class_section IS NULL OR TRIM(class_section) = '';");

            stmt.execute("INSERT OR IGNORE INTO students (roll_no, name, email, department, class_section, password_hash) " +
                    "VALUES ('BCA2026001', 'Kirtiman Student', 'kirtiman@student.com', 'BCA', 'BCA-2026-A', 'password123');");
            stmt.execute("INSERT OR IGNORE INTO students (roll_no, name, email, department, class_section, password_hash) " +
                    "VALUES ('BBA2026001', 'Ananya Nair', 'ananya.bba@student.com', 'BBA', 'BBA-2026-A', 'password123');");
            stmt.execute("INSERT OR IGNORE INTO students (roll_no, name, email, department, class_section, password_hash) " +
                    "VALUES ('EC2026001', 'Rahul Menon', 'rahul.ec@student.com', 'EC', 'EC-2026-A', 'password123');");

            String teachersSql = "CREATE TABLE IF NOT EXISTS teachers (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "teacher_id TEXT UNIQUE NOT NULL, " +
                    "name TEXT NOT NULL, " +
                    "department TEXT NOT NULL, " +
                    "password_hash TEXT NOT NULL" +
                    ");";
            stmt.execute(teachersSql);

            stmt.execute("UPDATE teachers SET department = 'BCA' WHERE department = 'Computer Applications';");
            stmt.execute("INSERT OR IGNORE INTO teachers (teacher_id, name, department, password_hash) " +
                    "VALUES ('TCH001', 'Faculty Instructor', 'BCA', 'teach123');");
            stmt.execute("INSERT OR IGNORE INTO teachers (teacher_id, name, department, password_hash) " +
                    "VALUES ('TCH002', 'Meera Krishnan', 'BBA', 'teach123');");
            stmt.execute("INSERT OR IGNORE INTO teachers (teacher_id, name, department, password_hash) " +
                    "VALUES ('TCH003', 'Arjun Varma', 'EC', 'teach123');");

            // Shared college-wide periods (Period 1..5 default, expandable/removable by faculty/HOD)
            String periodsSql = "CREATE TABLE IF NOT EXISTS college_periods (" +
                    "period_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "period_name TEXT UNIQUE NOT NULL, " +
                    "sort_order INTEGER NOT NULL DEFAULT 1" +
                    ");";
            stmt.execute(periodsSql);
            stmt.execute("INSERT OR IGNORE INTO college_periods (period_name, sort_order) VALUES ('Period 1', 1);");
            stmt.execute("INSERT OR IGNORE INTO college_periods (period_name, sort_order) VALUES ('Period 2', 2);");
            stmt.execute("INSERT OR IGNORE INTO college_periods (period_name, sort_order) VALUES ('Period 3', 3);");
            stmt.execute("INSERT OR IGNORE INTO college_periods (period_name, sort_order) VALUES ('Period 4', 4);");
            stmt.execute("INSERT OR IGNORE INTO college_periods (period_name, sort_order) VALUES ('Period 5', 5);");

            // Classes / Sessions Table (status: ACTIVE | ENDED | CANCELLED)
            String classesSql = "CREATE TABLE IF NOT EXISTS classes (" +
                    "class_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "subject_name TEXT, " +
                    "teacher_name TEXT, " +
                    "department TEXT NOT NULL DEFAULT 'BCA', " +
                    "class_section TEXT NOT NULL DEFAULT 'BCA-2026-A', " +
                    "period_name TEXT NOT NULL DEFAULT 'Period 1', " +
                    "duration_mins INTEGER NOT NULL DEFAULT 50, " +
                    "date_time TEXT, " +
                    "status TEXT NOT NULL DEFAULT 'ACTIVE', " +
                    "ended_at TEXT" +
                    ");";
            stmt.execute(classesSql);

            ensureColumnExists(conn, "classes", "department", "TEXT NOT NULL DEFAULT 'BCA'");
            ensureColumnExists(conn, "classes", "class_section", "TEXT NOT NULL DEFAULT 'BCA-2026-A'");
            ensureColumnExists(conn, "classes", "period_name", "TEXT NOT NULL DEFAULT 'Period 1'");
            ensureColumnExists(conn, "classes", "duration_mins", "INTEGER NOT NULL DEFAULT 50");
            ensureColumnExists(conn, "classes", "status", "TEXT NOT NULL DEFAULT 'ACTIVE'");
            ensureColumnExists(conn, "classes", "ended_at", "TEXT");

            stmt.execute("UPDATE classes SET department = 'BCA' WHERE department IS NULL OR TRIM(department) = '';");
            stmt.execute("UPDATE classes SET class_section = 'BCA-2026-A' WHERE class_section IS NULL OR TRIM(class_section) = '';");
            stmt.execute("UPDATE classes SET period_name = 'Period 1' WHERE period_name IS NULL OR TRIM(period_name) = '';");
            stmt.execute("UPDATE classes SET duration_mins = 50 WHERE duration_mins IS NULL OR duration_mins <= 0;");
            stmt.execute("UPDATE classes SET status = 'ACTIVE' WHERE status IS NULL OR TRIM(status) = '';");

            String logsSql = "CREATE TABLE IF NOT EXISTS attendance_logs (" +
                    "log_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "class_id INTEGER NOT NULL, " +
                    "student_roll_no TEXT NOT NULL, " +
                    "status TEXT NOT NULL, " +
                    "timestamp TEXT NOT NULL, " +
                    "UNIQUE(class_id, student_roll_no)" +
                    ");";
            stmt.execute(logsSql);

            stmt.execute("DELETE FROM attendance_logs WHERE log_id NOT IN (" +
                    "SELECT MIN(log_id) FROM attendance_logs GROUP BY class_id, student_roll_no);");

            stmt.execute("CREATE UNIQUE INDEX IF NOT EXISTS idx_unique_session_student " +
                    "ON attendance_logs(class_id, student_roll_no);");

            String auditSql = "CREATE TABLE IF NOT EXISTS attendance_audit_log (" +
                    "audit_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "class_id INTEGER NOT NULL, " +
                    "student_roll_no TEXT NOT NULL, " +
                    "old_status TEXT NOT NULL, " +
                    "new_status TEXT NOT NULL, " +
                    "changed_by TEXT NOT NULL, " +
                    "reason TEXT NOT NULL, " +
                    "changed_at TEXT NOT NULL" +
                    ");";
            stmt.execute(auditSql);

            String resetSql = "CREATE TABLE IF NOT EXISTS password_reset_requests (" +
                    "request_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "role TEXT NOT NULL, " +
                    "account_id TEXT NOT NULL, " +
                    "note TEXT NOT NULL, " +
                    "status TEXT NOT NULL DEFAULT 'PENDING', " +
                    "requested_at TEXT NOT NULL, " +
                    "resolved_at TEXT" +
                    ");";
            stmt.execute(resetSql);

            stmt.execute("CREATE TABLE IF NOT EXISTS hod_accounts (" +
                    "hod_id TEXT PRIMARY KEY, " +
                    "name TEXT NOT NULL, " +
                    "department TEXT NOT NULL, " +
                    "password_hash TEXT NOT NULL, " +
                    "created_at TEXT NOT NULL" +
                    ");");

            // Seed default HOD accounts if missing
            ensureDefaultHodAccount(conn, "HOD_ADMIN", "College Administrator", "ALL", "HOD2026");
            ensureDefaultHodAccount(conn, "HOD_BCA", "BCA Department HOD", "BCA", "HOD2026");
            ensureDefaultHodAccount(conn, "HOD_BBA", "BBA Department HOD", "BBA", "HOD2026");
            ensureDefaultHodAccount(conn, "HOD_EC", "EC Department HOD", "EC", "HOD2026");

            System.out.println("[DB] Database initialized (Priority 11 schema ready).");

        } catch (SQLException e) {
            System.out.println("[DB ERROR] Error initializing database: " + e.getMessage());
        }
    }

    private static void ensureDefaultHodAccount(Connection conn, String hodId, String name,
                                                String department, String rawPassword) throws SQLException {
        String sql = "INSERT OR IGNORE INTO hod_accounts " +
                "(hod_id, name, department, password_hash, created_at) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, hodId);
            ps.setString(2, name);
            ps.setString(3, department);
            ps.setString(4, hashPassword(rawPassword));
            ps.setString(5, nowTimestamp());
            ps.executeUpdate();
        }
    }

    private static void ensureColumnExists(Connection conn, String tableName, String columnName, String columnDefinition) {
        String pragma = "PRAGMA table_info(" + tableName + ")";
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(pragma)) {
            while (rs.next()) {
                if (columnName.equalsIgnoreCase(rs.getString("name"))) {
                    return;
                }
            }
        } catch (SQLException e) {
            System.out.println("[DB WARN] Could not inspect table " + tableName + ": " + e.getMessage());
        }

        try (Statement alter = conn.createStatement()) {
            alter.execute("ALTER TABLE " + tableName + " ADD COLUMN " + columnName + " " + columnDefinition + ";");
            System.out.println("[DB MIGRATION] Added column " + tableName + "." + columnName);
        } catch (SQLException e) {
            System.out.println("[DB WARN] Column add skipped for " + tableName + "." + columnName + ": " + e.getMessage());
        }
    }

    // --- Shared College Periods (+ / -) ---
    public static List<String> getCollegePeriods() {
        List<String> periods = new ArrayList<>();
        String sql = "SELECT period_name FROM college_periods ORDER BY sort_order ASC, period_id ASC";
        try (Connection conn = DriverManager.getConnection(dbUrl());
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
        try (Connection conn = DriverManager.getConnection(dbUrl())) {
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
        try (Connection conn = DriverManager.getConnection(dbUrl())) {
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

    public static String hashPassword(String plainPassword) {
        if (plainPassword == null) {
            throw new IllegalArgumentException("Password cannot be null");
        }
        byte[] salt = new byte[16];
        SECURE_RANDOM.nextBytes(salt);
        String saltHex = toHex(salt);
        String hashHex = sha256Hex(saltHex + ":" + plainPassword);
        return saltHex + ":" + hashHex;
    }

    public static boolean verifyPassword(String candidatePassword, String storedHash) {
        if (candidatePassword == null || storedHash == null) {
            return false;
        }
        int colonIdx = storedHash.indexOf(':');
        if (colonIdx > 0 && colonIdx < storedHash.length() - 1) {
            String saltHex = storedHash.substring(0, colonIdx);
            String expectedHashHex = storedHash.substring(colonIdx + 1);
            String actualHashHex = sha256Hex(saltHex + ":" + candidatePassword);
            return MessageDigest.isEqual(
                    expectedHashHex.getBytes(StandardCharsets.UTF_8),
                    actualHashHex.getBytes(StandardCharsets.UTF_8)
            );
        }
        return storedHash.equals(candidatePassword);
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return toHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format(Locale.ROOT, "%02x", b));
        }
        return sb.toString();
    }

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
        String cleanStart = formatDisplayTimestamp(dateTime);

        String sql = "INSERT INTO classes (subject_name, teacher_name, department, class_section, period_name, duration_mins, date_time, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, 'ACTIVE')";

        try (Connection conn = DriverManager.getConnection(dbUrl());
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
        String nowStr = nowTimestamp();
        String actor = (cancelledBy == null || cancelledBy.isBlank()) ? "FACULTY" : cancelledBy.trim();
        String why = (reason == null || reason.isBlank()) ? "Session voided / cancelled" : reason.trim();

        try (Connection conn = DriverManager.getConnection(dbUrl())) {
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
        String nowStr = nowTimestamp();
        String subjectName = "CLASS";
        String teacherName = "Faculty";
        String department = "BCA";
        String classSection = "BCA-2026-A";
        String periodName = "Period 1";
        int durationMins = 50;
        String startedAt = nowStr;

        try (Connection conn = DriverManager.getConnection(dbUrl())) {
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
                            startedAt = formatDisplayTimestamp(rs.getString("date_time"));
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

        try (Connection conn = DriverManager.getConnection(dbUrl());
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
                            formatDisplayTimestamp(rs.getString("date_time")),
                            (endRaw == null || endRaw.isBlank()) ? "—" : formatDisplayTimestamp(endRaw),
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

    public static int getDailySessionNumber(String datePrefix) {
        String sql = "SELECT COUNT(*) FROM classes WHERE date_time LIKE ? AND UPPER(COALESCE(status, 'ACTIVE')) <> 'CANCELLED'";
        try (Connection conn = DriverManager.getConnection(dbUrl());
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

    public static boolean authenticateStudent(String rollNo, String password) {
        if (rollNo == null || password == null) {
            return false;
        }
        String sql = "SELECT password_hash FROM students WHERE UPPER(roll_no) = ?";

        try (Connection conn = DriverManager.getConnection(dbUrl());
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, rollNo.trim().toUpperCase(Locale.ROOT));

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    String storedHash = rs.getString("password_hash");
                    return verifyPassword(password.trim(), storedHash);
                }
                return false;
            }

        } catch (SQLException e) {
            System.out.println("[DB ERROR] Authentication query failed: " + e.getMessage());
            return false;
        }
    }

    public static boolean registerStudent(String rollNo, String name, String email, String password) {
        return registerStudent(rollNo, name, email, "BCA", "BCA-2026-A", password);
    }

    public static boolean registerStudent(
            String rollNo,
            String name,
            String email,
            String department,
            String classSection,
            String password
    ) {
        if (rollNo == null || name == null || email == null || password == null
                || rollNo.trim().isEmpty() || name.trim().isEmpty() || password.trim().isEmpty()) {
            return false;
        }
        String cleanDept = (department == null || department.trim().isEmpty())
                ? "BCA"
                : department.trim().toUpperCase(Locale.ROOT);
        String cleanSection = (classSection == null || classSection.trim().isEmpty())
                ? cleanDept + "-2026-A"
                : classSection.trim().toUpperCase(Locale.ROOT);

        String sql = "INSERT INTO students (roll_no, name, email, department, class_section, password_hash) " +
                "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DriverManager.getConnection(dbUrl());
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, rollNo.trim().toUpperCase(Locale.ROOT));
            pstmt.setString(2, name.trim());
            pstmt.setString(3, email.trim());
            pstmt.setString(4, cleanDept);
            pstmt.setString(5, cleanSection);
            pstmt.setString(6, hashPassword(password.trim()));
            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Failed to register student: " + e.getMessage());
            return false;
        }
    }

    public static boolean registerTeacher(String teacherId, String name, String department, String password) {
        if (teacherId == null || name == null || department == null || password == null
                || teacherId.trim().isEmpty() || name.trim().isEmpty() || password.trim().isEmpty()) {
            return false;
        }
        String sql = "INSERT INTO teachers (teacher_id, name, department, password_hash) VALUES (?, ?, ?, ?)";
        try (Connection conn = DriverManager.getConnection(dbUrl());
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, teacherId.trim().toUpperCase(Locale.ROOT));
            pstmt.setString(2, name.trim());
            pstmt.setString(3, department.trim().toUpperCase(Locale.ROOT));
            pstmt.setString(4, hashPassword(password.trim()));
            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Failed to register teacher: " + e.getMessage());
            return false;
        }
    }

    // --- Add or update accounts (overwrites name/password if the ID exists) ---
    public static boolean addTeacherAccount(String teacherId, String name, String department, String rawPassword) {
        if (teacherId == null || teacherId.isBlank()
                || name == null || name.isBlank()
                || department == null || department.isBlank()
                || rawPassword == null || rawPassword.trim().length() < 4) {
            return false;
        }
        String sql = "INSERT INTO teachers (teacher_id, name, department, password_hash) VALUES (?, ?, ?, ?) " +
                "ON CONFLICT(teacher_id) DO UPDATE SET name = excluded.name, " +
                "department = excluded.department, password_hash = excluded.password_hash";
        try (Connection conn = DriverManager.getConnection(dbUrl());
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, teacherId.trim().toUpperCase(Locale.ROOT));
            ps.setString(2, name.trim());
            ps.setString(3, department.trim().toUpperCase(Locale.ROOT));
            ps.setString(4, hashPassword(rawPassword.trim()));
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Failed to save teacher: " + e.getMessage());
            return false;
        }
    }

    public static boolean addHodAccount(String hodId, String name, String department, String rawPassword) {
        if (hodId == null || hodId.isBlank()
                || name == null || name.isBlank()
                || department == null || department.isBlank()
                || rawPassword == null || rawPassword.trim().length() < 4) {
            return false;
        }
        String sql = "INSERT INTO hod_accounts (hod_id, name, department, password_hash, created_at) " +
                "VALUES (?, ?, ?, ?, ?) ON CONFLICT(hod_id) DO UPDATE SET name = excluded.name, " +
                "department = excluded.department, password_hash = excluded.password_hash";
        try (Connection conn = DriverManager.getConnection(dbUrl());
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, hodId.trim().toUpperCase(Locale.ROOT));
            ps.setString(2, name.trim());
            ps.setString(3, department.trim().toUpperCase(Locale.ROOT));
            ps.setString(4, hashPassword(rawPassword.trim()));
            ps.setString(5, nowTimestamp());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Failed to save HOD: " + e.getMessage());
            return false;
        }
    }

    public static boolean addStudentAccount(String rollNo, String name, String department,
                                            String classSection, String rawPassword) {
        if (rollNo == null || rollNo.isBlank()
                || name == null || name.isBlank()
                || department == null || department.isBlank()
                || classSection == null || classSection.isBlank()
                || rawPassword == null || rawPassword.trim().length() < 4) {
            return false;
        }
        String sql = "INSERT INTO students (roll_no, name, email, department, class_section, password_hash) " +
                "VALUES (?, ?, '', ?, ?, ?) ON CONFLICT(roll_no) DO UPDATE SET name = excluded.name, " +
                "department = excluded.department, class_section = excluded.class_section, " +
                "password_hash = excluded.password_hash";
        try (Connection conn = DriverManager.getConnection(dbUrl());
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, rollNo.trim().toUpperCase(Locale.ROOT));
            ps.setString(2, name.trim());
            ps.setString(3, department.trim().toUpperCase(Locale.ROOT));
            ps.setString(4, classSection.trim().toUpperCase(Locale.ROOT));
            ps.setString(5, hashPassword(rawPassword.trim()));
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Failed to save student: " + e.getMessage());
            return false;
        }
    }

    public static List<String> getAllDepartments() {
        Set<String> depts = new LinkedHashSet<>();
        depts.add("BCA");
        depts.add("BBA");
        depts.add("EC");

        try (Connection conn = DriverManager.getConnection(dbUrl());
             Statement st = conn.createStatement()) {
            try (ResultSet rs = st.executeQuery("SELECT DISTINCT UPPER(TRIM(department)) AS d FROM students WHERE department IS NOT NULL AND TRIM(department) <> ''")) {
                while (rs.next()) {
                    depts.add(rs.getString("d"));
                }
            }
            try (ResultSet rs = st.executeQuery("SELECT DISTINCT UPPER(TRIM(department)) AS d FROM teachers WHERE department IS NOT NULL AND TRIM(department) <> ''")) {
                while (rs.next()) {
                    depts.add(rs.getString("d"));
                }
            }
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Failed to list departments: " + e.getMessage());
        }
        return new ArrayList<>(depts);
    }

    public static List<String> getClassSectionsForDepartment(String department) {
        Set<String> sections = new LinkedHashSet<>();
        String cleanDept = (department == null || department.trim().isEmpty())
                ? "BCA"
                : department.trim().toUpperCase(Locale.ROOT);
        if (!"ALL".equals(cleanDept)) {
            sections.add(cleanDept + "-2026-A");
        }

        StringBuilder sql = new StringBuilder(
                "SELECT DISTINCT UPPER(TRIM(class_section)) AS sec FROM students " +
                        "WHERE class_section IS NOT NULL AND TRIM(class_section) <> '' "
        );
        List<String> params = new ArrayList<>();
        if (!"ALL".equals(cleanDept)) {
            sql.append("AND UPPER(TRIM(department)) = ? ");
            params.add(cleanDept);
        }
        sql.append("ORDER BY sec ASC");

        try (Connection conn = DriverManager.getConnection(dbUrl());
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    sections.add(rs.getString("sec"));
                }
            }
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Failed to list class sections: " + e.getMessage());
        }
        return new ArrayList<>(sections);
    }

    public static List<StudentProfile> getStudentsByScope(String departmentFilter, String sectionFilter, String searchFilter) {
        List<StudentProfile> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT roll_no, name, email, COALESCE(department, 'BCA') AS department, " +
                        "COALESCE(class_section, 'BCA-2026-A') AS class_section " +
                        "FROM students WHERE 1=1 "
        );
        List<String> params = new ArrayList<>();

        if (departmentFilter != null && !departmentFilter.trim().isEmpty()
                && !"ALL".equalsIgnoreCase(departmentFilter.trim())) {
            sql.append("AND UPPER(TRIM(department)) = ? ");
            params.add(departmentFilter.trim().toUpperCase(Locale.ROOT));
        }
        if (sectionFilter != null && !sectionFilter.trim().isEmpty()
                && !"ALL".equalsIgnoreCase(sectionFilter.trim())) {
            sql.append("AND UPPER(TRIM(class_section)) = ? ");
            params.add(sectionFilter.trim().toUpperCase(Locale.ROOT));
        }
        if (searchFilter != null && !searchFilter.trim().isEmpty()) {
            sql.append("AND (UPPER(roll_no) LIKE ? OR UPPER(name) LIKE ?) ");
            String q = "%" + searchFilter.trim().toUpperCase(Locale.ROOT) + "%";
            params.add(q);
            params.add(q);
        }
        sql.append("ORDER BY department ASC, class_section ASC, roll_no ASC");

        try (Connection conn = DriverManager.getConnection(dbUrl());
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new StudentProfile(
                            rs.getString("roll_no"),
                            rs.getString("name"),
                            rs.getString("email"),
                            rs.getString("department"),
                            rs.getString("class_section")
                    ));
                }
            }
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Failed to query scoped students: " + e.getMessage());
        }
        return list;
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

        try (Connection conn = DriverManager.getConnection(dbUrl());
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

        try (Connection conn = DriverManager.getConnection(dbUrl())) {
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

    public static String authenticateTeacher(String teacherId, String password) {
        TeacherInfo info = authenticateTeacherProfile(teacherId, password);
        return info != null ? info.name : null;
    }

    public static TeacherInfo authenticateTeacherProfile(String teacherId, String password) {
        if (teacherId == null || password == null) {
            return null;
        }
        String sql = "SELECT teacher_id, name, department, password_hash FROM teachers WHERE UPPER(teacher_id) = ?";
        try (Connection conn = DriverManager.getConnection(dbUrl());
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, teacherId.trim().toUpperCase(Locale.ROOT));
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    String storedHash = rs.getString("password_hash");
                    if (verifyPassword(password.trim(), storedHash)) {
                        return new TeacherInfo(
                                rs.getString("teacher_id"),
                                rs.getString("name"),
                                rs.getString("department")
                        );
                    }
                }
            }
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Teacher authentication failed: " + e.getMessage());
        }
        return null;
    }

    public static boolean submitPasswordResetRequest(String role, String accountId, String note) {
        if (role == null || accountId == null || role.trim().isEmpty() || accountId.trim().isEmpty()) {
            return false;
        }
        String cleanRole = role.trim().toUpperCase(Locale.ROOT);
        String cleanAccount = accountId.trim().toUpperCase(Locale.ROOT);
        String cleanNote = (note == null || note.trim().isEmpty())
                ? "Password reset requested by user"
                : note.trim();

        String sql = "INSERT INTO password_reset_requests (role, account_id, note, status, requested_at) " +
                "VALUES (?, ?, ?, 'PENDING', ?)";
        try (Connection conn = DriverManager.getConnection(dbUrl());
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, cleanRole);
            pstmt.setString(2, cleanAccount);
            pstmt.setString(3, cleanNote);
            pstmt.setString(4, nowTimestamp());
            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Failed to submit password reset request: " + e.getMessage());
            return false;
        }
    }

    public static List<PasswordResetRequest> getPasswordResetRequests() {
        List<PasswordResetRequest> list = new ArrayList<>();
        String sql = "SELECT request_id, role, account_id, note, status, requested_at, resolved_at " +
                "FROM password_reset_requests ORDER BY request_id DESC";
        try (Connection conn = DriverManager.getConnection(dbUrl());
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new PasswordResetRequest(
                        rs.getInt("request_id"),
                        rs.getString("role"),
                        rs.getString("account_id"),
                        rs.getString("note"),
                        rs.getString("status"),
                        rs.getString("requested_at"),
                        rs.getString("resolved_at")
                ));
            }
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Failed to fetch password reset requests: " + e.getMessage());
        }
        return list;
    }

    public static boolean approvePasswordReset(int requestId, String newTempPassword) {
        if (newTempPassword == null || newTempPassword.trim().isEmpty()) {
            return false;
        }
        String hashedTemp = hashPassword(newTempPassword.trim());

        String selectSql = "SELECT role, account_id, status FROM password_reset_requests WHERE request_id = ?";
        String resolveSql = "UPDATE password_reset_requests SET status = 'RESOLVED', resolved_at = ? WHERE request_id = ?";

        try (Connection conn = DriverManager.getConnection(dbUrl())) {
            conn.setAutoCommit(false);

            String role;
            String accountId;
            try (PreparedStatement sel = conn.prepareStatement(selectSql)) {
                sel.setInt(1, requestId);
                try (ResultSet rs = sel.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        return false;
                    }
                    role = rs.getString("role");
                    accountId = rs.getString("account_id");
                }
            }

            int updatedRows = 0;
            if ("TEACHER".equalsIgnoreCase(role)) {
                try (PreparedStatement upd = conn.prepareStatement(
                        "UPDATE teachers SET password_hash = ? WHERE UPPER(teacher_id) = ?")) {
                    upd.setString(1, hashedTemp);
                    upd.setString(2, accountId.trim().toUpperCase(Locale.ROOT));
                    updatedRows = upd.executeUpdate();
                }
            } else {
                try (PreparedStatement upd = conn.prepareStatement(
                        "UPDATE students SET password_hash = ? WHERE UPPER(roll_no) = ?")) {
                    upd.setString(1, hashedTemp);
                    upd.setString(2, accountId.trim().toUpperCase(Locale.ROOT));
                    updatedRows = upd.executeUpdate();
                }
            }

            if (updatedRows == 0) {
                conn.rollback();
                return false;
            }

            try (PreparedStatement res = conn.prepareStatement(resolveSql)) {
                res.setString(1, nowTimestamp());
                res.setInt(2, requestId);
                res.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Failed to approve password reset: " + e.getMessage());
            return false;
        }
    }

    public static void getAllStudents() {
        String sql = "SELECT * FROM students";

        try (Connection conn = DriverManager.getConnection(dbUrl());
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            System.out.println("\n--- DATABASE RECORDS: STUDENTS TABLE ---");
            while (rs.next()) {
                System.out.println("ID: " + rs.getInt("id") +
                        " | Roll No: " + rs.getString("roll_no") +
                        " | Name: " + rs.getString("name") +
                        " | Dept: " + rs.getString("department") +
                        " | Section: " + rs.getString("class_section") +
                        " | Email: " + rs.getString("email"));
            }
        } catch (SQLException e) {
            System.out.println("Error querying database: " + e.getMessage());
        }
    }

    public static void addStudent(String rollNo, String name, String email, String passwordHash) {
        String sql = "INSERT INTO students (roll_no, name, email, department, class_section, password_hash) VALUES (?, ?, ?, 'BCA', 'BCA-2026-A', ?)";

        try (Connection conn = DriverManager.getConnection(dbUrl());
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, rollNo);
            pstmt.setString(2, name);
            pstmt.setString(3, email);
            pstmt.setString(4, passwordHash);

            pstmt.executeUpdate();
            System.out.println("Successfully added student: " + name);

        } catch (SQLException e) {
            System.out.println("Error inserting student: " + e.getMessage());
        }
    }

    public static void addStudent(String rollNo, String name, String email) {
        addStudent(rollNo, name, email, "password123");
    }

    public static void addStudent(int rollNo, String name, String email) {
        addStudent(String.valueOf(rollNo), name, email, "password123");
    }

    public static void updateAttendanceStatus(String rollNo, int classId, String newStatus) {
        String sql = "UPDATE attendance_logs SET status = ? WHERE student_roll_no = ? AND class_id = ?";

        try (Connection conn = DriverManager.getConnection(dbUrl());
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
        String nowStr = nowTimestamp();

        String selectSql = "SELECT status FROM attendance_logs WHERE class_id = ? AND student_roll_no = ?";
        String updateSql = "UPDATE attendance_logs SET status = ? WHERE class_id = ? AND student_roll_no = ?";
        String insertLogSql = "INSERT INTO attendance_logs (class_id, student_roll_no, status, timestamp) VALUES (?, ?, ?, ?)";
        String auditSql = "INSERT INTO attendance_audit_log " +
                "(class_id, student_roll_no, old_status, new_status, changed_by, reason, changed_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(dbUrl())) {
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

        try (Connection conn = DriverManager.getConnection(dbUrl());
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

    public static LogStatus addAttendanceLog(int classId, String studentRollNo, String status, String timestamp) {
        String sql = "INSERT INTO attendance_logs (class_id, student_roll_no, status, timestamp) VALUES (?, ?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(dbUrl());
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, classId);
            pstmt.setString(2, studentRollNo);
            pstmt.setString(3, status);
            pstmt.setString(4, formatDisplayTimestamp(timestamp));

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
}
