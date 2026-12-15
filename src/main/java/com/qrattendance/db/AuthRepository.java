package com.qrattendance.db;

import com.qrattendance.db.DatabaseManager.PasswordResetRequest;
import com.qrattendance.db.DatabaseManager.TeacherInfo;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Password hashing, login checks and password-reset requests. */
public final class AuthRepository {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private AuthRepository() {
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

    public static boolean authenticateStudent(String rollNo, String password) {
        if (rollNo == null || password == null) {
            return false;
        }
        String sql = "SELECT password_hash FROM students WHERE UPPER(roll_no) = ?";

        try (Connection conn = DatabaseConnection.open();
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

    public static String authenticateTeacher(String teacherId, String password) {
        TeacherInfo info = authenticateTeacherProfile(teacherId, password);
        return info != null ? info.name : null;
    }

    public static TeacherInfo authenticateTeacherProfile(String teacherId, String password) {
        if (teacherId == null || password == null) {
            return null;
        }
        String sql = "SELECT teacher_id, name, department, password_hash FROM teachers WHERE UPPER(teacher_id) = ?";
        try (Connection conn = DatabaseConnection.open();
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
        try (Connection conn = DatabaseConnection.open();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, cleanRole);
            pstmt.setString(2, cleanAccount);
            pstmt.setString(3, cleanNote);
            pstmt.setString(4, DbUtil.nowTimestamp());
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
        try (Connection conn = DatabaseConnection.open();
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

        try (Connection conn = DatabaseConnection.open()) {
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
                res.setString(1, DbUtil.nowTimestamp());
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
}
