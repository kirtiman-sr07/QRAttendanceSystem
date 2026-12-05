package com.qrattendance;

import com.qrattendance.db.DatabaseManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LifecycleAndAttendanceTest {

    @BeforeEach
    void setup() {
        DatabaseManager.initializeDatabase();
    }

    @Test
    void saltedPasswordHashVerifiesAndRejectsWrongPassword() {
        String hash1 = DatabaseManager.hashPassword("secretPass123");
        String hash2 = DatabaseManager.hashPassword("secretPass123");

        assertNotEquals(hash1, hash2, "Each hash should use a fresh random salt");
        assertTrue(DatabaseManager.verifyPassword("secretPass123", hash1));
        assertFalse(DatabaseManager.verifyPassword("wrongPass", hash1));
    }

    @Test
    void duplicateCheckInInSameSessionIsRejected() {
        int sessionId = DatabaseManager.createClassSession(
                "TEST_CS101",
                "Faculty Instructor",
                "BCA",
                "BCA-2026-A",
                "Period 1",
                50,
                "2026-12-03 10:00:00"
        );

        DatabaseManager.LogStatus first = DatabaseManager.addAttendanceLog(
                sessionId, "BCA2026001", "PRESENT", "2026-12-03 10:02:00"
        );
        DatabaseManager.LogStatus second = DatabaseManager.addAttendanceLog(
                sessionId, "BCA2026001", "PRESENT", "2026-12-03 10:03:00"
        );

        assertEquals(DatabaseManager.LogStatus.SUCCESS, first);
        assertEquals(DatabaseManager.LogStatus.DUPLICATE, second);
    }

    @Test
    void endSessionSweepsAbsentOnlyInTargetDepartmentAndSection() {
        int sessionId = DatabaseManager.createClassSession(
                "TEST_SWEEP",
                "Faculty Instructor",
                "BCA",
                "BCA-2026-A",
                "Period 2",
                50,
                "2026-12-03 11:00:00"
        );

        DatabaseManager.SessionReport report = DatabaseManager.endClassSessionAndSweepAbsent(sessionId);

        assertTrue(report.absentStudents.stream().anyMatch(s -> s.startsWith("BCA2026001")),
                "Unchecked BCA-2026-A student should be swept as ABSENT");
        assertFalse(report.absentStudents.stream().anyMatch(s -> s.startsWith("BBA2026001")),
                "BBA student must not be swept into a BCA session");
    }

    @Test
    void cancelledSessionIsExcludedFromConductedDenominator() {
        long suffix = System.nanoTime();
        String uniqueRoll = "TESTROLL" + suffix;
        String uniqueSection = "BCA-TEST-" + suffix;

        DatabaseManager.registerStudent(
                uniqueRoll, "Test Student", "t" + suffix + "@example.com", "BCA", uniqueSection, "pass123"
        );

        int validSession = DatabaseManager.createClassSession(
                "TEST_VALID",
                "Faculty Instructor",
                "BCA",
                uniqueSection,
                "Period 1",
                50,
                "2026-12-03 09:00:00"
        );
        int voidedSession = DatabaseManager.createClassSession(
                "TEST_VOID",
                "Faculty Instructor",
                "BCA",
                uniqueSection,
                "Period 2",
                50,
                "2026-12-03 10:00:00"
        );

        DatabaseManager.addAttendanceLog(validSession, uniqueRoll, "PRESENT", "2026-12-03 09:01:00");
        DatabaseManager.addAttendanceLog(voidedSession, uniqueRoll, "ABSENT", "2026-12-03 10:01:00");

        assertTrue(DatabaseManager.cancelClassSession(voidedSession, "TCH001", "Class cancelled"));

        List<DatabaseManager.StudentDirectoryRow> rows =
                DatabaseManager.getStudentDirectory("BCA", uniqueSection, uniqueRoll);

        assertEquals(1, rows.size());
        DatabaseManager.StudentDirectoryRow row = rows.get(0);
        assertEquals(1, row.attendedPeriods);
        assertEquals(1, row.totalConductedPeriods);
        assertEquals(100.0, row.periodPercentage, 0.01);
        assertEquals(1, row.attendedDays);
        assertEquals(1, row.totalWorkingDays);
    }

    @Test
    void hodOverrideUpdatesAttendanceStatus() {
        int sessionId = DatabaseManager.createClassSession(
                "TEST_OVR",
                "Faculty Instructor",
                "BCA",
                "BCA-2026-A",
                "Period 3",
                50,
                "2026-12-03 12:00:00"
        );
        DatabaseManager.addAttendanceLog(sessionId, "BCA2026001", "ABSENT", "2026-12-03 12:01:00");

        boolean ok = DatabaseManager.overrideAttendanceStatus(
                sessionId, "BCA2026001", "ON-DUTY", "HOD_BCA", "Approved college event"
        );
        assertTrue(ok);
    }
}
