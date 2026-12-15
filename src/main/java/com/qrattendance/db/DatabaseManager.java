package com.qrattendance.db;

import java.util.List;
import java.util.Locale;

/**
 * Thin facade: keeps the old public API so GUI/tests compile unchanged.
 * All SQL now lives in the *Repository classes and SchemaInitializer.
 * Model classes stay nested here so existing DatabaseManager.X references keep working.
 */
public class DatabaseManager {

    public enum LogStatus {
        SUCCESS,
        DUPLICATE,
        ERROR
    }

    // ---------------------------------------------------------------- models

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

    // ------------------------------------------------------------ utilities

    public static String nowTimestamp() {
        return DbUtil.nowTimestamp();
    }

    public static String formatDisplayTimestamp(String raw) {
        return DbUtil.formatDisplayTimestamp(raw);
    }

    public static String hashPassword(String plainPassword) {
        return AuthRepository.hashPassword(plainPassword);
    }

    public static boolean verifyPassword(String candidatePassword, String storedHash) {
        return AuthRepository.verifyPassword(candidatePassword, storedHash);
    }

    // --------------------------------------------------------------- schema

    public static void initializeDatabase() {
        SchemaInitializer.initializeDatabase();
    }

    // ----------------------------------------------------------------- auth

    public static boolean authenticateStudent(String rollNo, String password) {
        return AuthRepository.authenticateStudent(rollNo, password);
    }

    public static String authenticateTeacher(String teacherId, String password) {
        return AuthRepository.authenticateTeacher(teacherId, password);
    }

    public static TeacherInfo authenticateTeacherProfile(String teacherId, String password) {
        return AuthRepository.authenticateTeacherProfile(teacherId, password);
    }

    public static boolean submitPasswordResetRequest(String role, String accountId, String note) {
        return AuthRepository.submitPasswordResetRequest(role, accountId, note);
    }

    public static List<PasswordResetRequest> getPasswordResetRequests() {
        return AuthRepository.getPasswordResetRequests();
    }

    public static boolean approvePasswordReset(int requestId, String newTempPassword) {
        return AuthRepository.approvePasswordReset(requestId, newTempPassword);
    }

    // ---------------------------------------------------------------- users

    public static boolean registerStudent(String rollNo, String name, String email, String password) {
        return UserRepository.registerStudent(rollNo, name, email, password);
    }

    public static boolean registerStudent(String rollNo, String name, String email,
                                          String department, String classSection, String password) {
        return UserRepository.registerStudent(rollNo, name, email, department, classSection, password);
    }

    public static boolean registerTeacher(String teacherId, String name, String department, String password) {
        return UserRepository.registerTeacher(teacherId, name, department, password);
    }

    public static boolean addTeacherAccount(String teacherId, String name, String department, String rawPassword) {
        return UserRepository.addTeacherAccount(teacherId, name, department, rawPassword);
    }

    public static boolean addHodAccount(String hodId, String name, String department, String rawPassword) {
        return UserRepository.addHodAccount(hodId, name, department, rawPassword);
    }

    public static boolean addStudentAccount(String rollNo, String name, String department,
                                            String classSection, String rawPassword) {
        return UserRepository.addStudentAccount(rollNo, name, department, classSection, rawPassword);
    }

    public static List<String> getAllDepartments() {
        return UserRepository.getAllDepartments();
    }

    public static List<String> getClassSectionsForDepartment(String department) {
        return UserRepository.getClassSectionsForDepartment(department);
    }

    public static List<StudentProfile> getStudentsByScope(String departmentFilter, String sectionFilter, String searchFilter) {
        return UserRepository.getStudentsByScope(departmentFilter, sectionFilter, searchFilter);
    }

    public static void getAllStudents() {
        UserRepository.getAllStudents();
    }

    public static void addStudent(String rollNo, String name, String email, String passwordHash) {
        UserRepository.addStudent(rollNo, name, email, passwordHash);
    }

    public static void addStudent(String rollNo, String name, String email) {
        UserRepository.addStudent(rollNo, name, email);
    }

    public static void addStudent(int rollNo, String name, String email) {
        UserRepository.addStudent(rollNo, name, email);
    }

    // ------------------------------------------------------------- sessions

    public static List<String> getCollegePeriods() {
        return SessionRepository.getCollegePeriods();
    }

    public static boolean addCollegePeriod(String periodName) {
        return SessionRepository.addCollegePeriod(periodName);
    }

    public static boolean removeCollegePeriod(String periodName) {
        return SessionRepository.removeCollegePeriod(periodName);
    }

    public static int createClassSession(String subjectName, String teacherName, String dateTime) {
        return SessionRepository.createClassSession(subjectName, teacherName, dateTime);
    }

    public static int createClassSession(String subjectName, String teacherName,
                                         String department, String classSection, String dateTime) {
        return SessionRepository.createClassSession(subjectName, teacherName, department, classSection, dateTime);
    }

    public static int createClassSession(String subjectName, String teacherName, String department,
                                         String classSection, String periodName, int durationMins, String dateTime) {
        return SessionRepository.createClassSession(subjectName, teacherName, department,
                classSection, periodName, durationMins, dateTime);
    }

    public static boolean cancelClassSession(int classId, String cancelledBy, String reason) {
        return SessionRepository.cancelClassSession(classId, cancelledBy, reason);
    }

    public static SessionReport endClassSessionAndSweepAbsent(int classId) {
        return SessionRepository.endClassSessionAndSweepAbsent(classId);
    }

    public static List<SessionRecord> getRecentSessionsForDepartment(String departmentFilter, int limit) {
        return SessionRepository.getRecentSessionsForDepartment(departmentFilter, limit);
    }

    public static String getSessionHistorySummary() {
        return SessionRepository.getSessionHistorySummary();
    }

    public static String getSessionHistorySummaryForDepartment(String departmentFilter) {
        return SessionRepository.getSessionHistorySummaryForDepartment(departmentFilter);
    }

    public static int getDailySessionNumber(String datePrefix) {
        return SessionRepository.getDailySessionNumber(datePrefix);
    }

    // ----------------------------------------------------------- attendance

    public static LogStatus addAttendanceLog(int classId, String studentRollNo, String status, String timestamp) {
        return AttendanceRepository.addAttendanceLog(classId, studentRollNo, status, timestamp);
    }

    public static void updateAttendanceStatus(String rollNo, int classId, String newStatus) {
        AttendanceRepository.updateAttendanceStatus(rollNo, classId, newStatus);
    }

    public static boolean overrideAttendanceStatus(int classId, String studentRollNo, String newStatus,
                                                   String changedBy, String reason) {
        return AttendanceRepository.overrideAttendanceStatus(classId, studentRollNo, newStatus, changedBy, reason);
    }

    public static void checkAttendancePercentages() {
        AttendanceRepository.checkAttendancePercentages();
    }

    public static List<AuditRecord> getAuditLogs(String departmentFilter, String typeFilter, int limit) {
        return AttendanceRepository.getAuditLogs(departmentFilter, typeFilter, limit);
    }

    public static String exportStudentDirectoryCsv(String departmentFilter, String sectionFilter, String searchFilter) {
        return AttendanceRepository.exportStudentDirectoryCsv(departmentFilter, sectionFilter, searchFilter);
    }

    public static List<StudentDirectoryRow> getStudentDirectory(String departmentFilter,
                                                                String sectionFilter, String searchFilter) {
        return AttendanceRepository.getStudentDirectory(departmentFilter, sectionFilter, searchFilter);
    }

    public static String getStudentDetailReport(String rollNo) {
        return AttendanceRepository.getStudentDetailReport(rollNo);
    }
}
