package com.qrattendance.db;

import com.qrattendance.db.DatabaseManager.StudentProfile;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Teacher / HOD / Student account creation and directory lookups. */
public final class UserRepository {
    private UserRepository() {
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
        try (Connection conn = DatabaseConnection.open();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, rollNo.trim().toUpperCase(Locale.ROOT));
            pstmt.setString(2, name.trim());
            pstmt.setString(3, email.trim());
            pstmt.setString(4, cleanDept);
            pstmt.setString(5, cleanSection);
            pstmt.setString(6, AuthRepository.hashPassword(password.trim()));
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
        try (Connection conn = DatabaseConnection.open();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, teacherId.trim().toUpperCase(Locale.ROOT));
            pstmt.setString(2, name.trim());
            pstmt.setString(3, department.trim().toUpperCase(Locale.ROOT));
            pstmt.setString(4, AuthRepository.hashPassword(password.trim()));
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
        try (Connection conn = DatabaseConnection.open();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, teacherId.trim().toUpperCase(Locale.ROOT));
            ps.setString(2, name.trim());
            ps.setString(3, department.trim().toUpperCase(Locale.ROOT));
            ps.setString(4, AuthRepository.hashPassword(rawPassword.trim()));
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
        try (Connection conn = DatabaseConnection.open();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, hodId.trim().toUpperCase(Locale.ROOT));
            ps.setString(2, name.trim());
            ps.setString(3, department.trim().toUpperCase(Locale.ROOT));
            ps.setString(4, AuthRepository.hashPassword(rawPassword.trim()));
            ps.setString(5, DbUtil.nowTimestamp());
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
        try (Connection conn = DatabaseConnection.open();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, rollNo.trim().toUpperCase(Locale.ROOT));
            ps.setString(2, name.trim());
            ps.setString(3, department.trim().toUpperCase(Locale.ROOT));
            ps.setString(4, classSection.trim().toUpperCase(Locale.ROOT));
            ps.setString(5, AuthRepository.hashPassword(rawPassword.trim()));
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

        try (Connection conn = DatabaseConnection.open();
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

        try (Connection conn = DatabaseConnection.open();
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

        try (Connection conn = DatabaseConnection.open();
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

    public static void getAllStudents() {
        String sql = "SELECT * FROM students";

        try (Connection conn = DatabaseConnection.open();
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

        try (Connection conn = DatabaseConnection.open();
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
}
