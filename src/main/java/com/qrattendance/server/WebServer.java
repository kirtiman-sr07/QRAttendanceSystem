package com.qrattendance.server;

import com.qrattendance.db.DatabaseManager;
import com.qrattendance.security.TokenValidator;
import com.qrattendance.util.AppConfig;
import io.javalin.Javalin;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public class WebServer {
    private static final String DB_URL = "jdbc:sqlite:attendance.db";

    private static Javalin app;
    private static int activeSessionId = -1;
    private static String activeSubject = "";
    private static String activeSecretWord = "";
    private static boolean sessionActive = false;

    public static void setSessionCredentials(int sessionId, String subject, String secretWord) {
        activeSessionId = sessionId;
        activeSubject = subject;
        activeSecretWord = secretWord;
        sessionActive = true;
    }

    public static void endSession() {
        sessionActive = false;
        activeSessionId = -1;
        activeSubject = "";
        activeSecretWord = "";
    }

    public static void startServer() {
        if (app != null) {
            return;
        }

        app = Javalin.create().start(AppConfig.getServerPort());

        // 1. Student Login Page (GET /login)
        app.get("/login", ctx -> {
            ctx.cookie("student_session", "");
            ctx.html(
                    "<!DOCTYPE html>" +
                            "<html lang='en'>" +
                            "<head>" +
                            "    <meta charset='UTF-8'>" +
                            "    <meta name='viewport' content='width=device-width, initial-scale=1.0'>" +
                            "    <title>Student Login - QRAttendance</title>" +
                            "    <style>" +
                            "        body { font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color: #f4f7f6; display: flex; justify-content: center; align-items: center; height: 100vh; margin: 0; }" +
                            "        .card { background: white; padding: 30px; border-radius: 12px; box-shadow: 0 4px 15px rgba(0,0,0,0.1); width: 100%; max-width: 360px; box-sizing: border-box; }" +
                            "        h2 { color: #2c3e50; margin-top: 0; text-align: center; font-size: 22px; }" +
                            "        .subtitle { color: #7f8c8d; font-size: 13px; text-align: center; margin-bottom: 25px; }" +
                            "        .form-group { margin-bottom: 18px; }" +
                            "        label { display: block; margin-bottom: 6px; font-weight: 600; color: #34495e; font-size: 14px; }" +
                            "        input { width: 100%; padding: 10px 12px; border: 1px solid #dcdde1; border-radius: 6px; font-size: 14px; box-sizing: border-box; }" +
                            "        input:focus { border-color: #3498db; outline: none; }" +
                            "        button { width: 100%; padding: 12px; background-color: #3498db; color: white; border: none; border-radius: 6px; font-size: 16px; font-weight: bold; cursor: pointer; transition: background 0.2s; }" +
                            "        button:hover { background-color: #2980b9; }" +
                            "    </style>" +
                            "</head>" +
                            "<body>" +
                            "    <div class='card'>" +
                            "        <h2>Student Portal</h2>" +
                            "        <div class='subtitle'>Secure Anti-Proxy Check-In</div>" +
                            "        <form action='/login' method='POST'>" +
                            "            <div class='form-group'>" +
                            "                <label for='roll_no'>Roll Number</label>" +
                            "                <input type='text' id='roll_no' name='roll_no' placeholder='e.g., BCA2026001' required>" +
                            "            </div>" +
                            "            <div class='form-group'>" +
                            "                <label for='password'>Password</label>" +
                            "                <input type='password' id='password' name='password' placeholder='Enter password' required>" +
                            "            </div>" +
                            "            <button type='submit'>Sign In</button>" +
                            "            <div style='margin-top:12px;text-align:center;'>" +
                            "                <button type='submit' formaction='/forgot-password' formnovalidate style='background:none;color:#475569;font-size:13px;font-weight:600;padding:6px;'>Forgot Password? Request HOD Reset</button>" +
                            "            </div>" +
                            "        </form>" +
                            "    </div>" +
                            "</body>" +
                            "</html>"
            );
        });

        // 2. Handle Student Login (POST /login)
        app.post("/login", ctx -> {
            String rollNo = ctx.formParam("roll_no");
            String password = ctx.formParam("password");

            boolean isAuthenticated = rollNo != null && password != null
                    && DatabaseManager.authenticateStudent(rollNo, password);
            System.out.println("[LOGIN ATTEMPT] Roll: " + rollNo + " | Success: " + isAuthenticated);

            if (isAuthenticated) {
                ctx.cookie("student_session", rollNo.trim().toUpperCase(Locale.ROOT));
                ctx.redirect("/dashboard");
            } else {
                ctx.html(
                        "<!DOCTYPE html>" +
                                "<html>" +
                                "<head><title>Login Failed</title><meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">" +
                                "<style>body { font-family: Arial; background: #f4f6f8; display: flex; justify-content: center; align-items: center; height: 100vh; margin: 0; }" +
                                ".card { background: white; padding: 25px; border-radius: 12px; box-shadow: 0 4px 12px rgba(0,0,0,0.1); width: 100%; max-width: 360px; text-align: center; }" +
                                "h2 { color: #c0392b; } a { color: #3498db; text-decoration: none; font-weight: bold; }</style></head>" +
                                "<body><div class=\"card\">" +
                                "<h2>Login Failed</h2>" +
                                "<p>Invalid Roll Number or Password.</p>" +
                                "<br><a href=\"/login\">Try Again</a>" +
                                "</div></body></html>"
                );
            }
        });

        // 2B. Student Forgot Password Request (POST /forgot-password)
        app.post("/forgot-password", ctx -> {
            String rollNo = ctx.formParam("roll_no");
            String note = ctx.formParam("note");
            boolean ok = DatabaseManager.submitPasswordResetRequest(
                    "STUDENT",
                    rollNo,
                    (note == null || note.trim().isEmpty()) ? "Requested via Student Portal" : note.trim()
            );
            ctx.html(
                    "<!DOCTYPE html><html><head><meta name='viewport' content='width=device-width, initial-scale=1.0'>" +
                            "<style>body{font-family:sans-serif;background:#f4f7f6;display:flex;justify-content:center;align-items:center;height:100vh;margin:0;}" +
                            ".card{background:#fff;padding:26px;border-radius:12px;max-width:360px;text-align:center;box-shadow:0 4px 14px rgba(0,0,0,0.08);}</style></head>" +
                            "<body><div class='card'><h3>" + (ok ? "Reset Request Submitted" : "Request Failed") + "</h3>" +
                            "<p>" + (ok ? "Your HOD / Admin will issue a temporary password." : "Please provide a valid Roll Number.") + "</p>" +
                            "<a href='/login'>Back to Login</a></div></body></html>"
            );
        });

        // 3. Student Home Page with Permanent Squares + Student AI (GET /dashboard)
        app.get("/dashboard", ctx -> {
            String studentSession = ctx.cookie("student_session");
            if (studentSession == null || studentSession.isEmpty()) {
                ctx.redirect("/login");
                return;
            }

            StudentStats stats = loadStudentStats(studentSession);
            String squaresHtml = buildPermanentSquaresHtml(stats);

            String html = "<!DOCTYPE html>" +
                    "<html lang='en'>" +
                    "<head>" +
                    "    <meta charset='UTF-8'>" +
                    "    <meta name='viewport' content='width=device-width, initial-scale=1.0'>" +
                    "    <title>Student Home - QRAttendance</title>" +
                    "    <style>" +
                    "        body { font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color: #f1f5f9; color: #0f172a; margin: 0; padding: 20px; }" +
                    "        .container { max-width: 780px; margin: 0 auto; display: flex; flex-direction: column; gap: 16px; }" +
                    "        .card { background: #ffffff; padding: 22px; border-radius: 14px; box-shadow: 0 4px 16px rgba(15, 23, 42, 0.06); border: 1px solid #e2e8f0; }" +
                    "        .top-row { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 12px; }" +
                    "        .badge { background: #ecfdf5; color: #059669; padding: 5px 12px; border-radius: 999px; font-size: 12px; font-weight: 700; display: inline-block; }" +
                    "        h2 { margin: 4px 0 0 0; font-size: 21px; color: #0f172a; }" +
                    "        h3 { margin: 0 0 8px 0; font-size: 16px; color: #1e293b; }" +
                    "        .muted { color: #64748b; font-size: 13px; margin: 0; }" +
                    "        .btn-group { display: flex; gap: 10px; flex-wrap: wrap; }" +
                    "        .btn { display: inline-block; padding: 10px 16px; background: #059669; color: #fff; text-decoration: none; border-radius: 8px; font-size: 14px; font-weight: 700; }" +
                    "        .btn:hover { background: #047857; }" +
                    "        .btn-outline { background: #ffffff; color: #334155; border: 1px solid #cbd5e1; }" +
                    "        .btn-outline:hover { background: #f8fafc; }" +
                    "        .stats-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(150px, 1fr)); gap: 12px; margin-top: 14px; }" +
                    "        .stat-box { background: #f8fafc; border: 1px solid #e2e8f0; border-radius: 10px; padding: 12px; }" +
                    "        .stat-val { font-size: 20px; font-weight: 800; color: #0f172a; }" +
                    "        .stat-lbl { font-size: 12px; color: #64748b; margin-top: 2px; }" +
                    "        .heatmap-scroll { overflow-x: auto; padding: 8px 0; }" +
                    "        .heatmap-grid { display: grid; grid-template-rows: repeat(7, 14px); grid-auto-flow: column; grid-auto-columns: 14px; gap: 4px; width: max-content; }" +
                    "        .sq { width: 14px; height: 14px; border-radius: 3px; background: #e2e8f0; }" +
                    "        .sq-1 { background: #86efac; }" +
                    "        .sq-2 { background: #22c55e; }" +
                    "        .sq-3 { background: #15803d; }" +
                    "        .legend { display: flex; align-items: center; gap: 6px; font-size: 11px; color: #64748b; margin-top: 10px; justify-content: flex-end; }" +
                    "        .chips { display: flex; flex-wrap: wrap; gap: 8px; margin: 12px 0; }" +
                    "        .chip { background: #eef2ff; color: #4338ca; border: 1px solid #c7d2fe; border-radius: 999px; padding: 6px 12px; font-size: 12px; font-weight: 600; cursor: pointer; }" +
                    "        .chip:hover { background: #e0e7ff; }" +
                    "        .ask-row { display: flex; gap: 8px; }" +
                    "        .ask-row input { flex: 1; padding: 10px 12px; border: 1px solid #cbd5e1; border-radius: 8px; font-size: 14px; }" +
                    "        .ask-row button { padding: 10px 16px; background: #4f46e5; color: #fff; border: none; border-radius: 8px; font-weight: 700; cursor: pointer; }" +
                    "        .ai-box { margin-top: 12px; background: #0f172a; color: #e2e8f0; padding: 14px; border-radius: 10px; font-size: 13px; white-space: pre-line; line-height: 1.5; }" +
                    "    </style>" +
                    "</head>" +
                    "<body>" +
                    "<div class='container'>" +
                    "  <div class='card'>" +
                    "    <div class='top-row'>" +
                    "      <div>" +
                    "        <span class='badge'>Student Home • " + escapeHtml(studentSession) + "</span>" +
                    "        <h2>" + escapeHtml(stats.studentName) + "</h2>" +
                    "        <p class='muted'>Permanent Attendance History & Personal Insights</p>" +
                    "      </div>" +
                    "      <div class='btn-group'>" +
                    "        <a href='/scan' class='btn'>Scan Live QR</a>" +
                    "        <a href='/login' class='btn btn-outline'>Sign Out</a>" +
                    "      </div>" +
                    "    </div>" +
                    "    <div class='stats-grid'>" +
                    "      <div class='stat-box'><div class='stat-val'>" + String.format(Locale.ROOT, "%.1f%%", stats.attendancePct) + "</div><div class='stat-lbl'>Attendance Rate</div></div>" +
                    "      <div class='stat-box'><div class='stat-val'>" + stats.attendedClasses + " / " + stats.totalRecordedClasses + "</div><div class='stat-lbl'>Classes Attended</div></div>" +
                    "      <div class='stat-box'><div class='stat-val'>" + stats.activeDaysCount + " days</div><div class='stat-lbl'>Active Check-In Days</div></div>" +
                    "      <div class='stat-box'><div class='stat-val'>" + (stats.attendancePct >= 75.0 ? "Eligible" : "At Risk") + "</div><div class='stat-lbl'>75% Rule Status</div></div>" +
                    "    </div>" +
                    "  </div>" +
                    "  <div class='card'>" +
                    "    <h3>Permanent Attendance Squares (All-Time History)</h3>" +
                    "    <p class='muted'>Every square represents a calendar day from your first recorded check-in (" + escapeHtml(stats.historyStartDate) + ") through today.</p>" +
                    "    <div class='heatmap-scroll'>" + squaresHtml + "</div>" +
                    "    <div class='legend'>" +
                    "      <span>Less</span>" +
                    "      <span class='sq'></span>" +
                    "      <span class='sq sq-1'></span>" +
                    "      <span class='sq sq-2'></span>" +
                    "      <span class='sq sq-3'></span>" +
                    "      <span>More</span>" +
                    "    </div>" +
                    "  </div>" +
                    "  <div class='card'>" +
                    "    <h3>Student AI Insights</h3>" +
                    "    <p class='muted'>Ask about your 75% standing, target percentage buffer, subjects, or permanent check-in log.</p>" +
                    "    <div class='chips'>" +
                    "      <button type='button' class='chip' onclick=\"askAi('75% eligibility check')\">75% Eligibility Check</button>" +
                    "      <button type='button' class='chip' onclick=\"askAi('Classes needed for 80%')\">Target 80% Plan</button>" +
                    "      <button type='button' class='chip' onclick=\"askAi('Subject breakdown')\">Subject Breakdown</button>" +
                    "      <button type='button' class='chip' onclick=\"askAi('Recent history')\">Recent Check-Ins</button>" +
                    "    </div>" +
                    "    <div class='ask-row'>" +
                    "      <input id='aiInput' type='text' placeholder='Ask Student AI e.g. Am I safe for 75%?' onkeydown=\"if(event.key==='Enter') askAi(this.value)\">" +
                    "      <button type='button' onclick=\"askAi(document.getElementById('aiInput').value)\">Ask AI</button>" +
                    "    </div>" +
                    "    <div id='aiOutput' class='ai-box'>" + escapeHtml(buildStudentAiResponse(studentSession, "75% eligibility check")) + "</div>" +
                    "  </div>" +
                    "</div>" +
                    "<script>" +
                    "  async function askAi(promptText) {" +
                    "    const q = (promptText || '').trim();" +
                    "    if (!q) return;" +
                    "    document.getElementById('aiInput').value = q;" +
                    "    const out = document.getElementById('aiOutput');" +
                    "    out.innerText = 'Analyzing your attendance record...';" +
                    "    try {" +
                    "      const res = await fetch('/api/student/ai?q=' + encodeURIComponent(q));" +
                    "      out.innerText = await res.text();" +
                    "    } catch (e) {" +
                    "      out.innerText = 'Could not fetch insights right now.';" +
                    "    }" +
                    "  }" +
                    "</script>" +
                    "</body></html>";

            ctx.html(html);
        });

        // Student AI endpoint backed by SQLite
        app.get("/api/student/ai", ctx -> {
            String studentSession = ctx.cookie("student_session");
            if (studentSession == null || studentSession.isEmpty()) {
                ctx.status(401).result("Please sign in first.");
                return;
            }
            String q = ctx.queryParam("q");
            ctx.contentType("text/plain; charset=utf-8").result(buildStudentAiResponse(studentSession, q));
        });

        // 4. Live Mobile Camera Scanner (GET /scan)
        app.get("/scan", ctx -> {
            String studentSession = ctx.cookie("student_session");
            if (studentSession == null || studentSession.isEmpty()) {
                ctx.redirect("/login");
                return;
            }

            String htmlPage = "<!DOCTYPE html>" +
                    "<html lang='en'>" +
                    "<head>" +
                    "    <meta charset='UTF-8'>" +
                    "    <meta name='viewport' content='width=device-width, initial-scale=1.0'>" +
                    "    <title>Live QR Scanner - QRAttendance</title>" +
                    "    <script src='https://unpkg.com/html5-qrcode@2.3.8/html5-qrcode.min.js'></script>" +
                    "    <style>" +
                    "        body { font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color: #f4f7f6; margin: 0; padding: 20px; display: flex; justify-content: center; align-items: center; min-height: 100vh; box-sizing: border-box; }" +
                    "        .card { background: white; padding: 24px; border-radius: 12px; box-shadow: 0 4px 15px rgba(0,0,0,0.1); width: 100%; max-width: 400px; text-align: center; }" +
                    "        h2 { color: #2c3e50; margin: 0 0 8px 0; font-size: 20px; }" +
                    "        .badge { background: #e8f8f5; color: #1abc9c; padding: 5px 12px; border-radius: 20px; font-size: 12px; font-weight: bold; display: inline-block; margin-bottom: 15px; }" +
                    "        #reader { width: 100%; border-radius: 8px; overflow: hidden; border: 2px solid #3498db; margin-bottom: 15px; }" +
                    "        #status { font-size: 13px; color: #7f8c8d; margin-bottom: 15px; font-weight: 500; }" +
                    "        .btn-back { display: inline-block; color: #7f8c8d; text-decoration: none; font-size: 13px; margin-top: 10px; }" +
                    "        .btn-back:hover { color: #2c3e50; }" +
                    "    </style>" +
                    "</head>" +
                    "<body>" +
                    "    <div class='card'>" +
                    "        <h2>Scan Class QR Code</h2>" +
                    "        <div class='badge'>Student: " + escapeHtml(studentSession) + "</div>" +
                    "        <div id='reader'></div>" +
                    "        <div id='status'>Requesting camera access... Point at projector screen.</div>" +
                    "        <form id='attendanceForm' action='/submit-attendance' method='POST' style='display:none;'>" +
                    "            <input type='hidden' id='qrToken' name='qrToken'>" +
                    "        </form>" +
                    "        <a href='/dashboard' class='btn-back'>Back to Student Home</a>" +
                    "    </div>" +
                    "    <script>" +
                    "        const statusEl = document.getElementById('status');" +
                    "        const html5QrCode = new Html5Qrcode('reader');" +
                    "        let isSubmitting = false;" +
                    "        function onScanSuccess(decodedText) {" +
                    "            if (isSubmitting) return;" +
                    "            isSubmitting = true;" +
                    "            statusEl.style.color = '#27ae60';" +
                    "            statusEl.innerText = 'QR Captured! Verifying token...';" +
                    "            html5QrCode.stop().then(() => {" +
                    "                document.getElementById('qrToken').value = decodedText;" +
                    "                document.getElementById('attendanceForm').submit();" +
                    "            }).catch(err => {" +
                    "                document.getElementById('qrToken').value = decodedText;" +
                    "                document.getElementById('attendanceForm').submit();" +
                    "            });" +
                    "        }" +
                    "        html5QrCode.start(" +
                    "            { facingMode: 'environment' }," +
                    "            { fps: 10, qrbox: { width: 240, height: 240 } }," +
                    "            onScanSuccess," +
                    "            (errorMessage) => { }" +
                    "        ).then(() => {" +
                    "            statusEl.innerText = 'Camera active. Align QR code inside the box.';" +
                    "        }).catch(err => {" +
                    "            statusEl.style.color = '#c0392b';" +
                    "            statusEl.innerText = 'Camera Error: ' + err;" +
                    "        });" +
                    "    </script>" +
                    "</body>" +
                    "</html>";

            ctx.html(htmlPage);
        });

        // 5. Handle QR Submission with Duplicate Prevention (POST /submit-attendance)
        app.post("/submit-attendance", ctx -> {
            String rollNumber = ctx.cookie("student_session");
            if (rollNumber == null || rollNumber.isEmpty()) {
                ctx.redirect("/login");
                return;
            }

            String qrToken = ctx.formParam("qrToken");
            boolean isValid = sessionActive && TokenValidator.isValidToken(qrToken, activeSubject, activeSecretWord);

            String heading;
            String textColor;
            String message;

            if (!isValid) {
                System.out.println("[ATTENDANCE REJECTED] Roll: " + rollNumber + " | Reason: Invalid or expired token");
                heading = "Check-In Failed";
                textColor = "#c0392b";
                message = "QR code expired, invalid secret, or no active class session.";
            } else {
                DatabaseManager.LogStatus logResult = DatabaseManager.addAttendanceLog(
                        activeSessionId, rollNumber, "PRESENT", LocalDateTime.now().toString()
                );

                if (logResult == DatabaseManager.LogStatus.SUCCESS) {
                    System.out.println("[ATTENDANCE MARKED] Session: " + activeSessionId + " | Roll: " + rollNumber);
                    heading = "Attendance Marked!";
                    textColor = "#27ae60";
                    message = "Your attendance has been securely recorded for " + activeSubject + ".";
                } else if (logResult == DatabaseManager.LogStatus.DUPLICATE) {
                    heading = "Already Checked In!";
                    textColor = "#e67e22";
                    message = "Duplicate scan blocked: your attendance for this class session is already recorded.";
                } else {
                    heading = "System Error";
                    textColor = "#c0392b";
                    message = "Database error while recording attendance. Please notify your instructor.";
                }
            }

            String responsePage = "<!DOCTYPE html>" +
                    "<html lang='en'>" +
                    "<head>" +
                    "    <meta charset='UTF-8'>" +
                    "    <meta name='viewport' content='width=device-width, initial-scale=1.0'>" +
                    "    <title>Check-In Status</title>" +
                    "    <style>" +
                    "        body { font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color: #f4f7f6; margin: 0; padding: 20px; display: flex; justify-content: center; align-items: center; height: 100vh; box-sizing: border-box; }" +
                    "        .card { background: white; padding: 28px; border-radius: 12px; box-shadow: 0 4px 15px rgba(0,0,0,0.1); width: 100%; max-width: 380px; text-align: center; }" +
                    "        h2 { color: " + textColor + "; margin-top: 0; }" +
                    "        p { color: #2c3e50; font-size: 14px; margin: 8px 0; line-height: 1.5; }" +
                    "        .btn { display: block; width: 100%; padding: 12px; background-color: #3498db; color: white; text-decoration: none; border-radius: 6px; font-size: 15px; font-weight: bold; box-sizing: border-box; margin-top: 20px; }" +
                    "    </style>" +
                    "</head>" +
                    "<body>" +
                    "    <div class='card'>" +
                    "        <h2>" + heading + "</h2>" +
                    "        <p>Roll Number: <strong>" + escapeHtml(rollNumber) + "</strong></p>" +
                    "        <p>" + escapeHtml(message) + "</p>" +
                    "        <a href='/dashboard' class='btn'>Return to Student Home</a>" +
                    "    </div>" +
                    "</body>" +
                    "</html>";

            ctx.html(responsePage);
        });

        System.out.println("Embedded Javalin HTTP server started on port " + AppConfig.getServerPort() + ".");
    }

    private static class StudentStats {
        String studentName = "Student";
        int totalRecordedClasses = 0;
        int attendedClasses = 0;
        double attendancePct = 0.0;
        int activeDaysCount = 0;
        String historyStartDate = LocalDate.now().toString();
        Map<String, Integer> dayCounts = new TreeMap<>();
        Map<String, String> daySubjects = new LinkedHashMap<>();
        Map<String, Integer> subjectAttended = new LinkedHashMap<>();
    }

    private static StudentStats loadStudentStats(String rollNo) {
        StudentStats stats = new StudentStats();
        String cleanRoll = rollNo.trim().toUpperCase(Locale.ROOT);

        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            try (PreparedStatement ps = conn.prepareStatement("SELECT name FROM students WHERE UPPER(roll_no) = ?")) {
                ps.setString(1, cleanRoll);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        stats.studentName = rs.getString("name");
                    }
                }
            }

            String sql = "SELECT a.status, a.timestamp, COALESCE(c.subject_name, 'CLASS') AS subj " +
                    "FROM attendance_logs a " +
                    "LEFT JOIN classes c ON a.class_id = c.class_id " +
                    "WHERE UPPER(a.student_roll_no) = ? " +
                    "ORDER BY a.timestamp ASC, a.log_id ASC";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, cleanRoll);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        stats.totalRecordedClasses++;
                        String status = rs.getString("status");
                        String ts = rs.getString("timestamp");
                        String subj = rs.getString("subj");
                        String day = (ts != null && ts.length() >= 10) ? ts.substring(0, 10) : LocalDate.now().toString();

                        boolean counted = "PRESENT".equalsIgnoreCase(status) || "ON-DUTY".equalsIgnoreCase(status);
                        if (counted) {
                            stats.attendedClasses++;
                            stats.dayCounts.put(day, stats.dayCounts.getOrDefault(day, 0) + 1);
                            stats.subjectAttended.put(subj, stats.subjectAttended.getOrDefault(subj, 0) + 1);

                            String existing = stats.daySubjects.get(day);
                            if (existing == null) {
                                stats.daySubjects.put(day, subj);
                            } else if (!existing.contains(subj)) {
                                stats.daySubjects.put(day, existing + ", " + subj);
                            }
                        }
                    }
                }
            }
        } catch (SQLException e) {
            System.out.println("[WEB STATS ERROR] " + e.getMessage());
        }

        stats.activeDaysCount = stats.dayCounts.size();
        stats.attendancePct = stats.totalRecordedClasses > 0
                ? ((double) stats.attendedClasses / stats.totalRecordedClasses) * 100.0
                : 0.0;

        if (!stats.dayCounts.isEmpty()) {
            stats.historyStartDate = stats.dayCounts.keySet().iterator().next();
        }
        return stats;
    }

    private static String buildPermanentSquaresHtml(StudentStats stats) {
        LocalDate today = LocalDate.now();
        LocalDate start;
        try {
            start = LocalDate.parse(stats.historyStartDate);
        } catch (Exception e) {
            start = today;
        }
        if (start.isAfter(today)) {
            start = today;
        }

        StringBuilder sb = new StringBuilder("<div class='heatmap-grid'>");
        for (LocalDate d = start; !d.isAfter(today); d = d.plusDays(1)) {
            String key = d.toString();
            int count = stats.dayCounts.getOrDefault(key, 0);
            String levelClass = "";
            if (count >= 3) {
                levelClass = " sq-3";
            } else if (count == 2) {
                levelClass = " sq-2";
            } else if (count == 1) {
                levelClass = " sq-1";
            }

            String subjInfo = stats.daySubjects.getOrDefault(key, "No class check-in");
            String title = key + ": " + count + (count == 1 ? " class" : " classes") + " (" + subjInfo + ")";
            sb.append("<div class='sq").append(levelClass).append("' title='").append(escapeHtml(title)).append("'></div>");
        }
        sb.append("</div>");
        return sb.toString();
    }

    private static String buildStudentAiResponse(String rollNo, String rawQuery) {
        StudentStats s = loadStudentStats(rollNo);
        String q = (rawQuery == null ? "" : rawQuery.trim().toLowerCase(Locale.ROOT));

        if (s.totalRecordedClasses == 0) {
            return "No attendance records found yet for " + rollNo + ". Scan a live class QR code to start your permanent attendance history.";
        }

        if (q.contains("80") || q.contains("target") || q.contains("plan")) {
            int neededFor80 = classesNeededForTarget(s.attendedClasses, s.totalRecordedClasses, 0.80);
            return String.format(Locale.ROOT,
                    "80%% Target Plan (%s)\n• Current: %d / %d (%.1f%%)\n• Consecutive attended classes needed to reach 80%%: %d",
                    rollNo, s.attendedClasses, s.totalRecordedClasses, s.attendancePct, neededFor80);
        }

        if (q.contains("subject") || q.contains("course")) {
            if (s.subjectAttended.isEmpty()) {
                return "No subject check-ins recorded yet for " + rollNo + ".";
            }
            StringBuilder sb = new StringBuilder("Subject Check-Ins (" + rollNo + "):\n");
            s.subjectAttended.forEach((subj, cnt) -> sb.append("• ").append(subj).append(": ").append(cnt).append(" attended\n"));
            return sb.toString().trim();
        }

        if (q.contains("recent") || q.contains("history") || q.contains("last")) {
            if (s.dayCounts.isEmpty()) {
                return "No check-in days recorded yet.";
            }
            StringBuilder sb = new StringBuilder("Permanent Check-In Days (" + s.activeDaysCount + " active days since " + s.historyStartDate + "):\n");
            s.dayCounts.entrySet().stream()
                    .sorted(Map.Entry.<String, Integer>comparingByKey().reversed())
                    .limit(7)
                    .forEach(entry -> sb.append("• ").append(entry.getKey()).append(" — ")
                            .append(entry.getValue()).append(" class(es) [")
                            .append(s.daySubjects.getOrDefault(entry.getKey(), "")).append("]\n"));
            return sb.toString().trim();
        }

        int neededFor75 = classesNeededForTarget(s.attendedClasses, s.totalRecordedClasses, 0.75);
        String standing = s.attendancePct >= 75.0
                ? "Eligible (>= 75.0% threshold)"
                : "Shortage Alert (< 75.0% threshold)";

        return String.format(Locale.ROOT,
                "75%% Eligibility Check (%s)\n• Current Attendance: %.1f%% (%d / %d recorded classes)\n• Standing: %s\n• Classes needed to reach/stay at 75%%: %d",
                rollNo, s.attendancePct, s.attendedClasses, s.totalRecordedClasses, standing, neededFor75);
    }

    private static int classesNeededForTarget(int attended, int total, double targetRatio) {
        if (total <= 0) {
            return 0;
        }
        double currentRatio = (double) attended / total;
        if (currentRatio >= targetRatio) {
            return 0;
        }
        double numerator = (targetRatio * total) - attended;
        double denominator = 1.0 - targetRatio;
        if (denominator <= 0.0) {
            return 0;
        }
        return Math.max(0, (int) Math.ceil(numerator / denominator));
    }

    private static String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    public static void stopServer() {
        if (app != null) {
            app.stop();
            app = null;
            System.out.println("Embedded Javalin HTTP server stopped.");
        }
        AppConfig.cleanupTempQrFiles();
    }
}
