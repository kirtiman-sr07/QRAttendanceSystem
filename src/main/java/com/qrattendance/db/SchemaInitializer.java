package com.qrattendance.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** Table creation, migrations and default seed data. */
public final class SchemaInitializer {
    private SchemaInitializer() {
    }

    public static void initializeDatabase() {
        try (Connection conn = DatabaseConnection.open();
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
            ps.setString(4, AuthRepository.hashPassword(rawPassword));
            ps.setString(5, DbUtil.nowTimestamp());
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
}
