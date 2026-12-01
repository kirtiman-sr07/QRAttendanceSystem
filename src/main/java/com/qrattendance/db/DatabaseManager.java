package com.qrattendance.db;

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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class DatabaseManager {
    private static final String URL = "jdbc:sqlite:attendance.db";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    public enum LogStatus {
        SUCCESS,
        DUPLICATE,
        ERROR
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
        public final int attendedClasses;
        public final int totalClasses;
        public final double attendancePercentage;
        public final String standing;

        public StudentDirectoryRow(
                String rollNo,
                String name,
                String email,
                String department,
                String classSection,
                int attendedClasses,
                int totalClasses,
                double attendancePercentage,
                String standing
        ) {
            this.rollNo = rollNo;
            this.name = name;
            this.email = email;
            this.department = department;
            this.classSection = classSection;
            this.attendedClasses = attendedClasses;
            this.totalClasses = totalClasses;
            this.attendancePercentage = attendancePercentage;
            this.standing = standing;
        }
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

    public static void initializeDatabase() {
        try (Connection conn = DriverManager.getConnection(URL);
             Statement stmt = conn.createStatement()) {

            // 1. Students table (with department & class_section)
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

            // Seed default multi-department students (BCA, BBA, EC)
            stmt.execute("INSERT OR IGNORE INTO students (roll_no, name, email, department, class_section, password_hash) " +
                    "VALUES ('BCA2026001', 'Kirtiman Student', 'kirtiman@student.com', 'BCA', 'BCA-2026-A', 'password123');");
            stmt.execute("INSERT OR IGNORE INTO students (roll_no, name, email, department, class_section, password_hash) " +
                    "VALUES ('BBA2026001', 'Ananya Nair', 'ananya.bba@student.com', 'BBA', 'BBA-2026-A', 'password123');");
            stmt.execute("INSERT OR IGNORE INTO students (roll_no, name, email, department, class_section, password_hash) " +
                    "VALUES ('EC2026001', 'Rahul Menon', 'rahul.ec@student.com', 'EC', 'EC-2026-A', 'password123');");

            // 1B. Teachers table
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

            // 2. Classes / Sessions Table (with department & class_section)
            String classesSql = "CREATE TABLE IF NOT EXISTS classes (" +
                    "class_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "subject_name TEXT, " +
                    "teacher_name TEXT, " +
                    "department TEXT NOT NULL DEFAULT 'BCA', " +
                    "class_section TEXT NOT NULL DEFAULT 'BCA-2026-A', " +
                    "date_time TEXT" +
                    ");";
            stmt.execute(classesSql);

            ensureColumnExists(conn, "classes", "department", "TEXT NOT NULL DEFAULT 'BCA'");
            ensureColumnExists(conn, "classes", "class_section", "TEXT NOT NULL DEFAULT 'BCA-2026-A'");
            stmt.execute("UPDATE classes SET department = 'BCA' WHERE department IS NULL OR TRIM(department) = '';");
            stmt.execute("UPDATE classes SET class_section = 'BCA-2026-A' WHERE class_section IS NULL OR TRIM(class_section) = '';");

            // 3. Attendance Logs Table with strict UNIQUE(class_id, student_roll_no) anti-duplicate constraint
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

            // 4. Attendance Audit Log Table for HOD / Admin manual overrides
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

            // 5. Password Reset Requests Table for Student/Teacher recovery & HOD approval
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

            System.out.println("[DB] Database initialized with multi-department (BCA, BBA, EC) & class/section schema!");

        } catch (SQLException e) {
            System.out.println("[DB ERROR] Error initializing database: " + e.getMessage());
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
        return createClassSession(subjectName, teacherName, "BCA", "BCA-2026-A", dateTime);
    }

    public static int createClassSession(
            String subjectName,
            String teacherName,
            String department,
            String classSection,
            String dateTime
    ) {
        String cleanDept = (department == null || department.trim().isEmpty())
                ? "BCA"
                : department.trim().toUpperCase(Locale.ROOT);
        String cleanSection = (classSection == null || classSection.trim().isEmpty())
                ? cleanDept + "-2026-A"
                : classSection.trim().toUpperCase(Locale.ROOT);

        String sql = "INSERT INTO classes (subject_name, teacher_name, department, class_section, date_time) " +
                "VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setString(1, subjectName);
            pstmt.setString(2, teacherName);
            pstmt.setString(3, cleanDept);
            pstmt.setString(4, cleanSection);
            pstmt.setString(5, dateTime);
            pstmt.executeUpdate();

            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                if (keys.next()) {
                    int sessionId = keys.getInt(1);
                    System.out.println("[DB] Created session ID: " + sessionId + " (" + cleanDept + " / " + cleanSection + " • " + subjectName + ")");
                    return sessionId;
                }
            }
        } catch (SQLException e) {
            System.out.println("[DB ERROR] Failed to create class session: " + e.getMessage());
        }
        return 1;
    }

    public static int getDailySessionNumber(String datePrefix) {
        String sql = "SELECT COUNT(*) FROM classes WHERE date_time LIKE ?";
        try (Connection conn = DriverManager.getConnection(URL);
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

        try (Connection conn = DriverManager.getConnection(URL);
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
        try (Connection conn = DriverManager.getConnection(URL);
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
        try (Connection conn = DriverManager.getConnection(URL);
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

    public static List<String> getAllDepartments() {
        Set<String> depts = new LinkedHashSet<>();
        depts.add("BCA");
        depts.add("BBA");
        depts.add("EC");

        try (Connection conn = DriverManager.getConnection(URL);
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

        try (Connection conn = DriverManager.getConnection(URL);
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

        try (Connection conn = DriverManager.getConnection(URL);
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
                        "COUNT(a.log_id) AS total_classes, " +
                        "COALESCE(SUM(CASE WHEN UPPER(a.status) IN ('PRESENT', 'ON-DUTY') THEN 1 ELSE 0 END), 0) AS attended_classes " +
                        "FROM students s " +
                        "LEFT JOIN attendance_logs a ON UPPER(s.roll_no) = UPPER(a.student_roll_no) " +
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

        try (Connection conn = DriverManager.getConnection(URL);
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
                    int total = rs.getInt("total_classes");
                    int attended = rs.getInt("attended_classes");
                    double pct = total > 0 ? ((double) attended / total) * 100.0 : 0.0;
                    String standing = total == 0
                            ? "NO LOGS"
                            : (pct >= 75.0 ? "ELIGIBLE (>=75%)" : "BELOW 75%");

                    rows.add(new StudentDirectoryRow(
                            roll, name, email, dept, sec, attended, total, pct, standing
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

        try (Connection conn = DriverManager.getConnection(URL)) {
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

            int total = 0;
            int attended = 0;
            Map<String, int[]> subjectStats = new LinkedHashMap<>();

            String sql = "SELECT COALESCE(c.subject_name, 'CLASS') AS subj, a.status " +
                    "FROM attendance_logs a " +
                    "LEFT JOIN classes c ON a.class_id = c.class_id " +
                    "WHERE UPPER(a.student_roll_no) = ? " +
                    "ORDER BY a.log_id ASC";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, cleanRoll);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String subj = rs.getString("subj");
                        String st = rs.getString("status");
                        total++;
                        boolean ok = "PRESENT".equalsIgnoreCase(st) || "ON-DUTY".equalsIgnoreCase(st);
                        if (ok) attended++;

                        int[] pair = subjectStats.computeIfAbsent(subj, k -> new int[]{0, 0});
                        pair[1]++;
                        if (ok) pair[0]++;
                    }
                }
            }

            double pct = total > 0 ? ((double) attended / total) * 100.0 : 0.0;
            String standing = total == 0 ? "No sessions logged yet" : (pct >= 75.0 ? "Eligible (>= 75%)" : "Below 75% Shortage Warning");

            out.append("Student: ").append(name).append(" (").append(cleanRoll).append(")\n");
            out.append("Scope: ").append(dept).append(" • ").append(sec).append(" | Email: ").append(email).append("\n");
            out.append(String.format(Locale.ROOT, "Overall: %d / %d classes (%.1f%%) — %s\n", attended, total, pct, standing));

            if (subjectStats.isEmpty()) {
                out.append("Subject Breakdown: No recorded attendance entries yet.");
            } else {
                out.append("Subject Breakdown:\n");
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
        try (Connection conn = DriverManager.getConnection(URL);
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
        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, cleanRole);
            pstmt.setString(2, cleanAccount);
            pstmt.setString(3, cleanNote);
            pstmt.setString(4, LocalDateTime.now().toString());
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
        try (Connection conn = DriverManager.getConnection(URL);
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

        try (Connection conn = DriverManager.getConnection(URL)) {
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
                res.setString(1, LocalDateTime.now().toString());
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

        try (Connection conn = DriverManager.getConnection(URL);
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

        try (Connection conn = DriverManager.getConnection(URL);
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

        try (Connection conn = DriverManager.getConnection(URL);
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
        String nowStr = LocalDateTime.now().toString();

        String selectSql = "SELECT status FROM attendance_logs WHERE class_id = ? AND student_roll_no = ?";
        String updateSql = "UPDATE attendance_logs SET status = ? WHERE class_id = ? AND student_roll_no = ?";
        String insertLogSql = "INSERT INTO attendance_logs (class_id, student_roll_no, status, timestamp) VALUES (?, ?, ?, ?)";
        String auditSql = "INSERT INTO attendance_audit_log " +
                "(class_id, student_roll_no, old_status, new_status, changed_by, reason, changed_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(URL)) {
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
        String sql = "SELECT student_roll_no, " +
                "COUNT(*) AS total_classes, " +
                "SUM(CASE WHEN status = 'PRESENT' OR status = 'ON-DUTY' THEN 1 ELSE 0 END) AS present_classes " +
                "FROM attendance_logs GROUP BY student_roll_no";

        try (Connection conn = DriverManager.getConnection(URL);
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

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, classId);
            pstmt.setString(2, studentRollNo);
            pstmt.setString(3, status);
            pstmt.setString(4, timestamp);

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
