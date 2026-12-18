# Project Daily Development Logs

## Week 1: Environment Setup & Core Basics

### Day 1 - Environment & Project Architecture
- **Implemented**: Created Maven project architecture in IntelliJ IDEA with JDK 25.
- **Configured**: `.gitignore`, package structure (`com.qrattendance.*`), dependencies, and project documentation.
- **Git**: Pushed initial setup to GitHub repository (`kirtiman-sr07/QRAttendanceSystem`).

### Day 2 - Java Variables & Data Types
- **Learned**: Primitive types (`int`, `double`, `boolean`), reference types (`String`), and console output formatting.
- **Implemented**: Created `Main.java` in `com.qrattendance` to model and print student profile attributes.
- **Status**: Code compiled and executed successfully via IntelliJ runner.

### Day 3 - Control Flow & Loops
- **Learned**: Conditional logic (`if`, `else if`, `else`) and iteration (`for` loops).
- **Implemented**: Logic for calculating attendance thresholds and simulating a 5-day QR scan log in `Main.java`.
- **Status**: Tested and output verified in console.

### Day 4 - Java Classes & Objects (OOP Basics)
- **Learned**: Object-Oriented Programming fundamentals (Classes, Objects, Constructors, Encapsulation).
- **Implemented**: Created `Student.java` inside `com.qrattendance.model` with private fields and methods. Tested instantiation in `Main.java`.
- **Status**: Code compiled and executed successfully.

### Day 5 - Java ArrayList & Iteration (Week 1 Deliverable)
- **Learned**: Dynamic arrays using `java.util.ArrayList` and enhanced `for-each` loop collection traversal.
- **Implemented**: Created a dynamic list storing 5 `Student` objects and printed their details in `Main.java`.
- **Deliverable**: Week 1 core functionality verified and completed.

### Week 1 Summary & Milestone Completion: Core Java & OOP Fundamentals
- **Overview**: Established the core project architecture and mastered foundational object-oriented programming concepts in Java.
- **Key Technical Accomplishments**:
  - Initialized a structured Maven project layout using JDK 25 and configured version control (`.gitignore`).
  - Practiced primitive data types, reference handling, conditional control flows, and iterative loops.
  - Designed and implemented the `Student` class encapsulating private attributes and object constructors.
  - Harnessed Java collections (`ArrayList`) and enhanced `for-each` loops to manage dynamic sets of student records.
- **Status**: Week 1 core functionality successfully verified and completed.


## Week 2: SQLite Database & JDBC Integration

### Day 6 - SQLite & JDBC Driver Verification
- **Verified**: Confirmed `sqlite-jdbc` dependency is active in `pom.xml` and loaded via Maven.
- **Status**: Project configuration ready for local database creation.

### Day 7 - SQL Fundamentals
- **Learned**: Core SQL concepts (Tables, Columns, Rows) and basic commands (`CREATE TABLE`, `INSERT INTO`, `SELECT * FROM`).
- **Status**: Database query theory completed.

### Day 8 - SQLite Database & Table Creation
- **Learned**: JDBC connection strings (`jdbc:sqlite:...`), `Connection`, `Statement`, and error handling via `try-catch`.
- **Implemented**: Created `DatabaseManager.java` in `com.qrattendance.db` to automatically generate `attendance.db` and the `students` table on startup.
- **Status**: Code compiled and executed successfully, `attendance.db` file generated.

### Day 9 - JDBC Querying & ResultSet
- **Learned**: How to execute `SELECT` queries using `Statement.executeQuery()` and iterate through rows using `ResultSet`.
- **Implemented**: Added `getAllStudents()` method in `DatabaseManager.java` to read data from `attendance.db`.
- **Status**: Code compiled and executed successfully.

### Day 10 - Programmatic Database Insertion
- **Learned**: Secure data manipulation using `PreparedStatement` and parameter binding (`pstmt.setInt`, `pstmt.setString`).
- **Implemented**: Added `addStudent()` method in `DatabaseManager.java` to programmatically insert student records into `attendance.db`.
- **Status**: End-of-week deliverable successfully met and verified via terminal output.

### Week 2 Summary & Milestone Completion: SQLite Database & JDBC Integration
- **Overview**: Integrated local relational data storage into the application using SQLite and the JDBC API.
- **Key Technical Accomplishments**:
  - Configured and verified the `sqlite-jdbc` dependency via Maven for local database connectivity.
  - Mastered foundational SQL commands (`CREATE TABLE`, `INSERT INTO`, `SELECT`).
  - Engineered `DatabaseManager.java` to automate database and table initialization (`attendance.db`, `students`).
  - Implemented secure data retrieval using `ResultSet` iteration and safe programmatic insertion via parameter-bound `PreparedStatement`.
- **Status**: Week 2 database persistence pipeline fully achieved and verified.


## Week 3: Relational Architecture & Attendance Analytics

### Day 11 - Multi-Table Database Design (`classes`)
- **Learned**: Relational database design concepts and structuring secondary tables.
- **Implemented**: Added `initializeClassesTable()` method in `DatabaseManager.java` to create the `classes` table in `attendance.db`.
- **Status**: Code compiled and executed successfully.

### Day 12 - Relational Database Bridge (`attendance_logs`)
- **Learned**: How relational mapping tables connect primary entities (`students` and `classes`) using foreign key references (`student_roll_no` and `class_id`).
- **Implemented**: Added `initializeAttendanceLogsTable()` method in `DatabaseManager.java` to create the `attendance_logs` table in `attendance.db`.
- **Status**: Code compiled and executed successfully.

### Day 13 - SQL UPDATE Queries & HOD Overrides
- **Learned**: How to modify existing database records using SQL `UPDATE` combined with `WHERE` clauses and `PreparedStatement`.
- **Implemented**: Added `updateAttendanceStatus()` method in `DatabaseManager.java` to handle status changes (e.g., `ABSENT` to `ON-DUTY`).
- **Status**: Code compiled and executed successfully.

### Day 14 - SQL Aggregate Functions & Percentage Logic
- **Learned**: How to use SQL aggregate functions (`COUNT()`, `SUM()`, `GROUP BY`) and handle division casting in Java.
- **Implemented**: Added `checkAttendancePercentages()` method in `DatabaseManager.java` to calculate attendance ratios and flag students below 75%.
- **Status**: Code compiled and executed successfully.

### Day 15 - End-of-Week Deliverable: Attendance Percentages & Threshold Warnings
- **Learned**: End-to-end integration of multi-table insertion, aggregate SQL queries, and conditional threshold alerts.
- **Implemented**: Added `addAttendanceLog()` method and ran a complete test script in `Main.java` processing 10 attendance logs across 3 students.
- **Status**: Week 3 deliverable fully achieved and verified in terminal output.

### Week 3 Summary & Milestone Completion: Relational Architecture & Attendance Analytics
- **Overview**: Expanded the database schema into a multi-table relational architecture and implemented business logic for attendance tracking and reporting.
- **Key Technical Accomplishments**:
  - Designed secondary relational tables (`classes` and `attendance_logs`) linked via foreign key references.
  - Implemented database modification queries (`UPDATE`) with `WHERE` clauses to handle administrative overrides (e.g., HOD status changes).
  - Harnessed advanced SQL aggregate functions (`COUNT`, `SUM`, `GROUP BY`) alongside Java division casting.
  - Built threshold alert logic to automatically calculate attendance ratios and flag students falling below critical requirements.
- **Status**: Week 3 backend analytics deliverable successfully validated.


## Week 4: Desktop Interface & Database Integration

### Day 16 - First JavaFX GUI Window
- **Learned**: Configuring JavaFX dependencies and the Maven `javafx-maven-plugin` to bypass module restrictions.
- **Implemented**: Created `HelloJavaFX.java` and successfully launched the first desktop application window.
- **Status**: GUI environment operational.

### Day 17 - Teacher Login Desktop Window
- **Learned**: Implementing interactive JavaFX controls (`TextField`, `PasswordField`, `Button`) and event-driven action handlers (`setOnAction`).
- **Implemented**: Created `TeacherLogin.java` with credential validation logic and styled layout padding.
- **Status**: Tested and verified via `mvn javafx:run`.

### Day 18 - Student Registration Window UI
- **Learned**: Designing multi-field data input forms using JavaFX text controls and layout containers.
- **Implemented**: Created `StudentRegistration.java` with text fields for name, roll number, and email, alongside validation logic.
- **Status**: Tested and verified via `mvn javafx:run`.

### Day 19 - Connecting JavaFX UI to SQLite Backend
- **Learned**: Event-driven data binding, parsing text inputs to numeric types safely with `NumberFormatException`, and invoking backend database logic from a UI controller.
- **Implemented**: Connected the "Save Student" button in `StudentRegistration.java` to invoke `DatabaseManager.addStudent()`.
- **Status**: Tested and verified successfully via `mvn javafx:run`.

### Day 20 - End-to-End GUI to Database Integration & Audit
- **Learned**: End-to-end verification of GUI input mapping to SQLite persistent storage.
- **Implemented**: Connected JavaFX `StudentRegistration` form to `DatabaseManager.addStudent()` and verified records using the terminal SQLite CLI.
- **Status**: Week 4 Deliverable Complete!

### Week 4 Summary & Milestone Completion: GUI Architecture & Database Persistence
- **Overview**: Successfully engineered and integrated the desktop user interface layer using JavaFX with persistent data storage via SQLite (`attendance.db`).
- **Key Technical Accomplishments**:
- Configured Maven runtime plugins and JavaFX module dependencies (`javafx-controls`, `javafx-fxml`).
  - Developed functional desktop views (`TeacherLogin`, `StudentRegistration`) using standard layout containers (`VBox`).
  - Implemented robust input validation, exception handling (`NumberFormatException`), and early exit guard clauses.
  - Established secure backend data binding via `DatabaseManager.addStudent()` utilizing `PreparedStatement` to safely persist records.
  - Conducted end-to-end verification and data integrity checks via the SQLite command-line interface.
- **Status**: Week 4 successfully concluded and verified.

### Day 21 - Integrating ZXing Barcode Library
- **Learned**: The role of the ZXing library in encoding string data into graphical 2D matrix barcodes.
- **Implemented**: Added Google ZXing `core` and `javase` dependencies to `pom.xml`.
- **Status**: Library downloaded and synced successfully via Maven.

### Day 22 - Core QR Code Generation Function
- **Learned**: How ZXing's `QRCodeWriter` and `BitMatrix` convert text into a 2D matrix, rendered via `MatrixToImageWriter`.
- **Implemented**: Created `QRCodeGenerator.java` in `com.qrattendance.security` with a reusable method to output PNG QR images.
- **Status**: Tested and verified physical PNG generation via test execution.

### Day 23 - Secret Code Word Input UI
- **Learned**: Designing interactive JavaFX layout containers (`VBox`) equipped with multiple text inputs and event-driven guard clauses.
- **Implemented**: Created `ClassSessionWindow.java` featuring input fields for subject codes and dynamic secret code words.
- **Status**: Tested and verified user input capture and validation feedback successfully.

### Day 24 - Dynamic Anti-Proxy Payload Generation
- **Learned**: Utilizing Java's `LocalDateTime` and `DateTimeFormatter` to append precise temporal signatures to data payloads for security verification.
- **Implemented**: Integrated real-time timestamps with subject codes and secret words, passing the concatenated payload directly into `QRCodeGenerator`.
- **Status**: Tested and verified dynamic PNG generation containing timestamped anti-proxy signatures.

### Day 25 - Live JavaFX QR Code Rendering
- **Learned**: Utilizing JavaFX `Image` and `ImageView` components to dynamically load and display local image assets within desktop UI layouts.
- **Implemented**: Integrated `ImageView` into `ClassSessionWindow.java`, allowing teachers to generate and project live timestamped QR codes instantly with a single click.
- **Status**: Verified complete end-of-week deliverable via desktop execution and live mobile scanning.

### Week 5 Summary & Milestone Completion: Dynamic Anti-Proxy QR Generation Engine
- **Overview**: Successfully engineered and integrated a cryptographic, dynamic QR code generation engine embedded directly within the JavaFX desktop teacher portal, solving the core anti-proxy attendance requirement.
- **Key Technical Accomplishments**:
  - Integrated Google ZXing (`core` and `javase`) dependencies via Maven to handle matrix barcode encoding.
  - Developed the core rendering logic (`QRCodeGenerator.java`) utilizing `QRCodeWriter` and `MatrixToImageWriter` to convert raw text strings into high-resolution PNG QR images.
  - Developed the teacher desktop interface (`ClassSessionWindow.java`) featuring dedicated input fields for subject codes and dynamic secret words (`coffee99`) with validation guard clauses.
  - Engineered a secure anti-proxy payload format combining `Subject + SecretWord + Timestamp` using Java's `LocalDateTime` and `DateTimeFormatter`.
  - Integrated JavaFX `Image` and `ImageView` components to instantly load and project the live, timestamped QR code onto the desktop screen for mobile scanning.
- **Status**: Week 5 successfully concluded, tested, and verified via end-to-end execution.

### Day 26 - JavaFX Timeline & Thread Safety
- **Learned**: The architectural differences between backend background schedulers (`ScheduledExecutorService`) and UI-bound timers (`Timeline`), focusing on JavaFX Application Thread safety.
- **Implemented**: Researched and structured `Timeline` and `KeyFrame` syntax for 15-second repeating intervals.
- **Status**: Concept understood, prepared for integration into `ClassSessionWindow.java`.

### Day 27 - Automated 15-Second QR Refresh Loop
- **Learned**: Encapsulating UI refresh logic into reusable `Runnable` blocks and binding them to repeating JavaFX `Timeline` intervals.
- **Implemented**: Upgraded `ClassSessionWindow.java` to automatically re-generate payloads, update physical PNGs, and refresh `ImageView` contents every 15 seconds upon session launch.
- **Status**: Tested and verified live automated rotation successfully.

### Day 28 - Flicker-Free Stream-Based Image Loading
- **Learned**: Overcoming JavaFX aggressive URL string caching ("Ghost Cache") by utilizing `FileInputStream` data streams for dynamic asset reloading.
- **Implemented**: Upgraded `ClassSessionWindow.java` refresh loop to stream PNG file updates directly into memory, ensuring smooth, flicker-free rendering.
- **Status**: Tested and verified seamless periodic UI updates without memory caching bottlenecks.

### Day 29 - Visual 1-Second Countdown Timer UI
- **Learned**: Synchronizing visual text updates with backend state cycles using a unified 1-second JavaFX `Timeline` decrement loop.
- **Implemented**: Added `countdownLabel` to `ClassSessionWindow.java` tracking real-time expiration ticks down to zero prior to automated QR refreshes.
- **Status**: Tested and verified synchronized visual countdown alongside seamless image rotation.

### Day 30 (Week 6, Day 5) - Production Memory Stability & Stress Testing
- **Learned**: Monitoring JVM heap memory behavior, Garbage Collection "sawtooth" cycles, and preventing resource leaks during continuous UI asset reloading.
- **Implemented**: Conducted a continuous 5-minute stress test of the automated 15-second refresh loop and countdown timer under live runtime conditions.
- **Status**: Verified complete memory stability, zero resource leaks, and seamless multi-cycle UI performance.


### Week 6 Summary & Milestone Completion: 15-Second Dynamic QR Auto-Refresh
- **Overview**: Successfully engineered and integrated an automated, time-based cryptographic rotation engine into the JavaFX desktop teacher portal, eliminating static screenshot exploitation and ensuring robust anti-proxy concurrency.
- **Key Technical Accomplishments**:
  - Implemented event-driven UI scheduling using JavaFX `Timeline` and `KeyFrame` execution loops.
  - Upgraded the background engine to automatically recalculate timestamps, regenerate PNG matrices, and refresh payloads every 15 seconds.
  - Resolved aggressive JavaFX URL string caching ("Ghost Cache") by engineering stream-based `FileInputStream` asset loading for flicker-free rendering.
  - Synchronized a real-time, visual 1-second decrementing `countdownLabel` with the background rotation cycle to provide transparent classroom feedback.
  - Conducted rigorous 5-minute memory stress testing, confirming stable JVM heap consumption and clean Garbage Collection performance.
- **Status**: Week 6 successfully concluded, tested, and verified via end-to-end execution.

### Day 31 - Integrating Javalin Web Server Framework
- **Learned**: The architecture of embedded lightweight HTTP servers (Javalin/Jetty) and how desktop applications can host local micro-services for network communication.
- **Implemented**: Added Javalin (`io.javalin`) and SLF4J logger dependencies to `pom.xml` to prepare for local Wi-Fi mobile request handling.
- **Status**: Library dependencies successfully downloaded and synced via Maven.

### Day 32 - Booting Embedded Javalin HTTP Server
- **Learned**: Managing multi-threaded application lifecycles where a background embedded server (`Javalin`) runs concurrently with a JavaFX desktop user interface.
- **Implemented**: Created `WebServer.java` to handle server boot/shutdown routines on port 8080 and integrated startup/stop hooks into `ClassSessionWindow.java`.
- **Status**: Tested and verified local HTTP endpoint response via `http://localhost:8080/scan`.

### Day 33 - Serving Responsive Mobile HTML via Javalin
- **Learned**: Constructing dynamic HTML string responses and utilizing mobile viewport meta tags to render responsive web pages from an embedded Java server.
- **Implemented**: Upgraded the `/scan` GET route in `WebServer.java` to serve a styled, card-based mobile interface using Javalin's `ctx.html()` method.
- **Status**: Tested and verified rendered HTML layout successfully in browser.

### Day 34 - Building Mobile Check-In Form and POST Route Handler
- **Learned**: Handling HTTP POST form submissions (`ctx.formParam()`) in Javalin and structuring mobile-responsive input forms.
- **Implemented**: Added input fields for `rollNumber` and `qrToken` inside the HTML UI on `/scan` and created a companion `POST /submit-attendance` endpoint in `WebServer.java`.
- **Status**: Tested and verified end-to-end form rendering and request parameter extraction in browser.

### Day 35 - Local Wi-Fi Mobile-to-Desktop Integration & Testing
- **Learned**: Local network routing, binding embedded servers to host network interfaces, and cross-device HTTP packet transmission over Wi-Fi subnets.
- **Implemented**: Connected smartphone browser to laptop embedded Javalin server via local IP address, successfully transmitting form data (`POST`) into the running Java desktop runtime.
- **Status**: Tested and verified end-to-end mobile check-in data flow successfully.

### Week 7 Summary & Milestone Completion: Embedded Lightweight Web Server for Mobile Scans
- **Overview**: Successfully embedded a high-performance lightweight HTTP server (`Javalin`) directly inside the JavaFX desktop application lifecycle, enabling real-time student mobile browser communication over local Wi-Fi.
- **Key Technical Accomplishments**:
  - Integrated Javalin and SLF4J dependencies via Maven for embedded micro-service hosting.
  - Engineered `WebServer.java` with thread-safe start and stop routines synchronized with desktop application window lifecycles.
  - Served responsive, mobile-optimized HTML check-in interfaces complete with viewport scaling and structured CSS card layouts.
  - Built robust `GET /scan` rendering and `POST /submit-attendance` parameter extraction handlers.
  - Performed rigorous local Wi-Fi network testing, validating seamless mobile-to-desktop data payload delivery.
- **Status**: Week 7 successfully concluded, tested, and verified via end-to-end execution.

## Month 3: Web Server, Mobile Check-in & Attendance Logic

### Week 8: Token Validation & Thread Safety (Concurrent Scans)
- **Day 36 (Week 8, Day 1)**: Created `TokenValidator.java` to verify cryptographic time-hashes against a 30-second temporal tolerance window and updated `WebServer.java` with active session credential bindings.
- **Status**: Tested and verified token parsing, expiration checking, and rejection logic.

### Day 37 - (Week 8, Day 2): Enforcing 30-Second Token Expiration Window
- **Learned**: Calculating temporal delta using `ChronoUnit.SECONDS.between()` to invalidate outdated cryptographic payloads.
- **Implemented**: Updated `TokenValidator.java` to strictly reject QR tokens older than 30 seconds, preventing stale screenshot cheating.
- **Status**: Tested and verified expiration logic via terminal logs.

### Day 38 - Phase 2 Step 1: Student Authentication Database Setup
- **Learned**: Designing persistent authentication schemas in SQLite using text-based unique roll numbers and password hashing fields.
- **Implemented**: Upgraded `DatabaseManager.java` to initialize the secure `students` table (`roll_no`, `name`, `email`, `password_hash`), seeded a default test student (`BCA2026001`), added `authenticateStudent()` query logic, and hooked database initialization into `ClassSessionWindow.java` startup.
- **Status**: Verified table creation and student account seeding successfully on app launch.

### Day 38 - Phase 2 & Phase 3.1: Student Authentication, Session Routing, & Dashboard
- **Learned**: Implementing cookie-based session tracking in Javalin to manage authenticated student states, and designing redirection routing (`/login` -> `/dashboard` -> `/scan`).
- **Implemented**: 
  - Upgraded `DatabaseManager.java` with overloaded `addStudent` methods to maintain backward compatibility between legacy code and the new alphanumeric `roll_no` / `password_hash` schema.
  - Added the secure `POST /login` authentication handler with SQLite query validation and secure session cookie issuance (`student_session`).
  - Created the **Student Dashboard (`GET /dashboard`)** homepage displaying profile validation badges and navigation to the live camera scanner.
- **Status**: Successfully verified end-to-end login flow, session tracking, and redirection to the student portal dashboard.

### Phase 3: Live Mobile Camera QR Scanning & End-to-End Tunnel Verification
- **Learned**:
  - Integrating `html5-qrcode` in a mobile web view to access the device rear camera (`facingMode: "environment"`) and auto-submit decoded payloads without manual input.
  - Why mobile browsers enforce HTTPS/secure origins for camera APIs (`getUserMedia`), and how reverse tunnels (`cloudflared`) bridge a local Javalin server (`localhost:8080`) to external mobile networks.
  - Balancing security and network latency using a 15-second visual QR rotation paired with a 30-second server-side token acceptance window.
- **Implemented**:
  - Replaced manual token input on `GET /scan` with an authenticated `html5-qrcode` live camera scanner and zero-touch form auto-submission to `POST /submit-attendance`.
  - Bound attendance logging directly to the server-side `student_session` cookie and removed raw payload exposure from the student confirmation UI.
  - Upgraded `ClassSessionWindow.java` with a masked `PasswordField` and `👁` visibility toggle button so the teacher's secret code word stays hidden during projection.
- **Status**: Phase 3 complete. Verified end-to-end smartphone camera scan over 4G via Cloudflare HTTPS tunnel (`Token age: 3 seconds`, `Valid: true`).

### Phase 4: Anti-Proxy Validation & Duplicate Prevention Engine
- **Learned**:
  - Enforcing data integrity at the database storage layer using composite `UNIQUE(class_id, student_roll_no)` constraints and unique indexes (`CREATE UNIQUE INDEX`) rather than relying solely on application-level checks.
  - How SQLite handles index creation on pre-populated tables (requiring deduplication of legacy test rows before applying unique indexes) and how to catch `SQLITE_CONSTRAINT_UNIQUE` exceptions cleanly in JDBC.
  - Designing dynamic session lifecycles (`Statement.RETURN_GENERATED_KEYS`) so every lecture generates an isolated `class_id` instead of hardcoding a static session.
- **Implemented**:
  - Upgraded `DatabaseManager.java` with `createClassSession(...)` to generate unique `class_id` entries per lecture, deduplicate legacy rows, and enforce `UNIQUE(class_id, student_roll_no)` on `attendance_logs`.
  - Introduced `DatabaseManager.LogStatus` (`SUCCESS`, `DUPLICATE`, `ERROR`) to classify database insertion outcomes.
  - Updated `WebServer.java` (`POST /submit-attendance`) and `ClassSessionWindow.java` to track `activeSessionId` and render a dedicated orange **"Already Checked In!"** rejection screen when duplicate scans are blocked.
- **Status**: Phase 4 complete. Verified temporal expiration (30s window), same-session duplicate blocking (`Session ID: 7` & `8`), and automatic reset when launching a new class session.

### Phase 5: Teacher AI Feature / Smart Class Analytics Assistant
- **Learned**:
  - Translating natural-language teacher queries (attendance shortages, turnout summaries, and student roll-number lookups) into parameterized and aggregated SQLite SQL queries.
  - Designing reliable, offline-first analytics inside a JavaFX desktop portal so live demos and classroom queries run instantaneously without external API dependencies.
- **Implemented**:
  - Created `ClassAnalyticsAssistant.java` (`com.qrattendance.analytics`) to query `students`, `classes`, and `attendance_logs` in `attendance.db` and return formatted reports for threshold shortages (default `<75%`), session/daily turnout, and individual student records.
  - Added the **Smart Class Analytics Assistant** panel to `ClassSessionWindow.java` with query input, Enter-key and button triggers, quick-prompt buttons (`Below 75%`, `Today's Turnout`), and a read-only output `TextArea`.
- **Status**: Phase 5 complete. Verified threshold check, turnout summary, and student roll-number lookup in the live JavaFX portal.

### Phase 6: HOD / Admin Panel & Attendance Overrides
- **Learned**:
  - Wrapping multi-table state changes (`UPDATE`/`INSERT` on `attendance_logs` plus `INSERT` into `attendance_audit_log`) in a single JDBC transaction (`setAutoCommit(false)` / `commit()`) so status overrides and audit records stay consistent.
  - Building filterable JavaFX `TableView` interfaces backed by parameterized SQLite queries (`LIKE` filters on date and subject) with mandatory reason tracking for administrative accountability.
- **Implemented**:
  - Added the `attendance_audit_log` schema and `DatabaseManager.overrideAttendanceStatus(...)` transaction method in `DatabaseManager.java`.
  - Created `HodAdminWindow.java` with HOD authentication, date/subject filtering, row click-to-fill override controls (`ON-DUTY`, `PRESENT`, `ABSENT`), mandatory reason validation, and a live **Audit Trail History** tab.
  - Added an **HOD / Admin Portal** launcher button to `ClassSessionWindow.java`.
- **Status**: Phase 6 complete. Verified HOD login, subject/date filtering, manual status override, and persistent audit log entry.

### Session Checkpoint: HOD Override & Audit Trail Verification
- **What Changed**:
  - Verified HOD sign-in and multi-column attendance log viewing across sessions in `HodAdminWindow.java`.
  - Tested filtering attendance records by date (`2026-11-18`) and subject (`JAVA_101`), plus resetting filters cleanly.
  - Executed a live manual override on `BCA2026001` for Session `6` (`PRESENT` -> `ABSENT`, reason: `"Absent"`) via `DatabaseManager.overrideAttendanceStatus(...)` and confirmed the persisted record in the **Audit Trail History** tab.
- **Takeaway**:
  - Clicking a table row to auto-fill `Session ID` and `Roll No` speeds up manual corrections, while requiring a non-empty reason keeps every override traceable in SQLite.

### Session Checkpoint: CSS Styling & UI Polish Pass (Nov 22, 2026)
- **What Changed**:
  - Created `src/main/resources/styles/app.css` and wired a card-based JavaFX layout (`ScrollPane`, top bar, session card, and analytics card) in `ClassSessionWindow.java`[cite: 11, 14, 15, 16].
  - Tested live session startup (`Session #10`, subject `java`), 15-second refresh countdown, **Copy Student URL**, **Ask AI** quick actions, and **HOD / Admin** login flow[cite: 14, 15, 16, 18].
- **Issues Spotted for Next Pass**:
  - Clicking **Copy Student URL** overwrote the active session status message (`Session #10 active...`) instead of keeping both visible[cite: 14, 15, 16].
  - Raw session numbering (`#10`) needs clearer daily/period context, HOD login shows a plain hint, and user/credential creation (teachers/students) plus a GitHub-square style student home page are still needed.

### Session Checkpoint: Non-Destructive Student URL Copy (Nov 23, 2026)
- **What Changed**:
  - Added a dedicated `urlNoticeLabel` in `ClassSessionWindow.java` so clicking **Copy Student URL** copies `http://localhost:8080/login` without overwriting the active class session status banner.

### Session Checkpoint: Role Launcher Flow & Back Navigation Note (Nov 24, 2026)
- **What Changed**:
  - Designed `RoleLauncherWindow.java` as a single entry screen offering **Teacher Session Portal**, **HOD / Admin Portal**, and **Student Web Portal (Copy Link)** with shared `app.css` styling.
- **Note for Next Pass**:
  - Add a **Back** button / step-back action on sub-views so users can return to the previous screen instead of relying on closing windows or manual clicks by mistake.

### Session Checkpoint: Smarter Session & Period Labeling (Nov 25, 2026)
- **What Changed**:
  - Added `DatabaseManager.getDailySessionNumber(String datePrefix)` in `DatabaseManager.java` to count class sessions created on a given date (`yyyy-MM-dd`) via `date_time`.
  - Updated `ClassSessionWindow.java` so active session status banners display `yyyy-MM-dd • Period #N (Session #ID • SUBJECT)` instead of a bare running session number.
  - Updated `HodAdminWindow.java` (`AttendanceRow`, `fetchAttendanceRows`, and the `TableView`) with a **Date / Session** column (`yyyy-MM-dd • #ID`) while preserving exact numeric `classId` selection for overrides.
- **Status**: Priority 2 complete; ready to move on to Priority 3 (HOD login cleanup & teacher/student credential manager).

### Session Checkpoint: Clean HOD Login & User/Credential Manager (Nov 26, 2026)
- **What Changed**:
  - Added the `teachers` table (with default seeded `TCH001`) plus `registerStudent(...)`, `registerTeacher(...)`, and `authenticateTeacher(...)` in `DatabaseManager.java`.
  - Cleaned up `HodAdminWindow.openLoginWindow()` to remove exposed login credential hints and added the **Manage Users & Credentials** tab for creating student and teacher accounts directly from the HOD dashboard.
- **Next Session**:
  - Add a live directory view of registered students/teachers in the HOD tab and connect teacher login authentication before starting Priority 4.

### Session Checkpoint: Official-Grade Analytics & Action Triggers (Nov 27, 2026)
- **What Changed**:
  - Updated `ClassAnalyticsAssistant.java` to produce privacy-aware official summaries (aggregate turnout, eligibility compliance, masked roll numbers in shortage reports, and subject-wise breakdown) while still supporting explicit roll-number lookups when queried directly.
  - Updated `ClassSessionWindow.java` action chips to **Today's Turnout**, **Eligibility Summary**, **Below 75%**, and **Subject Breakdown**.
- **Next Session**:
  - Start Priority 5: Student Home Page with a GitHub-style attendance square grid and student insights/AI prompts.

### Session Checkpoint: Student Home Page with Permanent Squares & Student AI (Nov 28, 2026)
- **What Changed**:
  - Updated `WebServer.java` `/dashboard` to serve as a Student Home Page featuring live attendance/75% eligibility stats, a permanent all-time GitHub-style attendance square grid from the student's first recorded day through today, and a SQLite-backed **Student AI** panel (`/api/student/ai`) with quick prompt chips and a direct `/scan` shortcut.
- **Status**: Priority 5 complete; all core roadmap items implemented.

### Session Checkpoint: Student Home Page with Permanent Squares & Student AI (Nov 29, 2026)
- **What Changed**:
  - Updated `WebServer.java` `/dashboard` with live attendance and 75% eligibility stats, a permanent GitHub-style attendance square grid across recorded check-in dates, and a SQLite-backed **Student AI** panel (`/api/student/ai`) with prompt chips and `/scan` navigation.
  - Fixed `escapeHtml` HTML entity replacements and resolved the trailing text-block/brace issue so `WebServer.java` compiles cleanly.
- **Status**: Priority 5 verified; core roadmap complete.

### Session Checkpoint: Priority 6 Auth & Password Recovery (Nov 29, 2026)
- **What Changed**:
  - Added salted SHA-256 password hashing/verification (`hashPassword`, `verifyPassword`) and `password_reset_requests` workflow in `DatabaseManager.java`.
  - Added a mandatory Faculty Sign-In gate with a **Forgot Password?** request option in `RoleLauncherWindow.java` and passed authenticated teacher details into `ClassSessionWindow.java`.
  - Added a **Password Reset Requests** tab in `HodAdminWindow.java` so the HOD can issue temporary passwords and resolve tickets.
  - Added Student **Forgot Password?** reset request handling (`POST /forgot-password`) on `/login` in `WebServer.java` and fixed `escapeHtml` / trailing block issues.
- **Status**: Priority 6 wired; ready for Priority 7 (Multi-Department & Class/Section Data Model for BCA, BBA, EC).

### Session Checkpoint: Priority 7 Multi-Department & Class/Section Data Model (Nov 30, 2026)
- **What Changed**:
  - Migrated `students` and `classes` in `DatabaseManager.java` to include `department` and `class_section` (`BCA`, `BBA`, `EC` and `<DEPT>-2026-A`), backfilled existing rows, and seeded cross-department test accounts (`BCA2026001`, `BBA2026001`, `EC2026001`; `TCH001`–`TCH003`).
  - Added `getAllDepartments()`, `getClassSectionsForDepartment(...)`, and `getStudentsByScope(...)` helpers.
  - Added Department and Class/Section fields on user creation and log filtering in `HodAdminWindow.java`, plus Department/Section selection on session launch in `ClassSessionWindow.java`.
- **Status**: Priority 7 wired; ready for Priority 8 (Faculty Home Dashboard & Multi-Scope Student Directory).

### Session Checkpoint: Priority 8 Faculty Home Dashboard & Multi-Scope Student Directory (Dec 1, 2026)
- **What Changed**:
  - Added `StudentDirectoryRow`, `getStudentDirectory(...)`, and `getStudentDetailReport(...)` in `DatabaseManager.java` to support Department, Class/Section, and Individual attendance inspection plus subject breakdowns.
  - Created `FacultyHomeWindow.java` with multi-scope filtering, scope summary metrics, individual student breakdown, and one-click navigation to `ClassSessionWindow`.
  - Updated `RoleLauncherWindow.java` to open `FacultyHomeWindow` after teacher sign-in and fixed `Dialog` result conversion so the portal opens cleanly; updated `ClassSessionWindow.java` back navigation and fixed `getStyleClass()` on `secretPlainField`.
- **Status**: Priority 8 complete; ready for Priority 9 (End-to-End Event Lifecycle: Session Start -> Auto-Absent Sweep -> Session Report).

### Session Checkpoint: Priority 9 End-to-End Event Lifecycle (Dec 2, 2026)
- **What Changed**:
  - Added `status` (`ACTIVE` / `ENDED`) and `ended_at` columns to `classes` in `DatabaseManager.java` with safe migration for existing databases.
  - Implemented `endClassSessionAndSweepAbsent(int classId)` and `SessionReport` to close the session, mark non-checked-in students in the session's department/section as `ABSENT` (`INSERT OR IGNORE`), calculate turnout %, and list absentees.
  - Added **End Class & Finalize Attendance**, **End-of-Session Attendance Report**, and **Copy Report** in `ClassSessionWindow.java`, plus clean timestamp formatting (`yyyy-MM-dd HH:mm:ss.SS`).
- **Status**: Priority 9 complete; ready for Priority 10.

### Session Checkpoint: Priority 10 Exportable Reports & Session Lifecycle History (Dec 2, 2026)
- **What Changed**:
  - Standardized session & report timestamps to `yyyy-MM-dd HH:mm:ss.SS` in `DatabaseManager.java` so start/end times stay clean and readable.
  - Added `exportStudentDirectoryCsv(...)` (with formula-injection escaping) and `getSessionHistorySummary()` in `DatabaseManager.java`.
  - Added **Export CSV** and a **Session Lifecycle History** panel in `FacultyHomeWindow.java`.
- **Status**: Priority 10 complete.

### Session Checkpoint: Priority 11 Classroom UX, Department Isolation, Conducted-Session Math & Teacher Cache (Dec 3, 2026)
- **What Changed**:
  - Added `TeacherPreferenceCache.java` (`java.util.prefs.Preferences`) to remember non-sensitive per-teacher defaults (`classSection`, `subject`, `period`, `durationMins`) without storing passwords or secret code words.
  - Updated `DatabaseManager.java` with zero-millisecond timestamps (`yyyy-MM-dd HH:mm:ss`), shared `college_periods` (`+` / `-`), `period_name` & `duration_mins` metadata, `CANCELLED` session voiding (`cancelClassSession`), and dynamic conducted-session & working-day attendance denominators (no fixed 5-period assumption).
  - Refactored `FacultyHomeWindow.java` and `ClassSessionWindow.java` into full-view app navigation with strict department isolation for non-HOD faculty, period/duration pickers, session void (`-`) controls, and removal of the redundant yellow countdown pill.
- **Status**: Priority 11 complete.

### Session Checkpoint: Priority 12 Automated JUnit 5 Lifecycle & Attendance Test Suite (Dec 3, 2026)
- **What Changed**:
  - Added `LifecycleAndAttendanceTest.java` under `src/test/java/com/qrattendance/` and configured `maven-surefire-plugin` 3.5.2 in `pom.xml`.
  - Verified 5/5 automated tests passing: salted SHA-256 verification, duplicate check-in rejection, department-scoped auto-absent sweep, cancelled session exclusion from conducted denominators, and HOD override audit logging.
- **Status**: Priority 12 complete.

### Session Checkpoint: Priority 13 HOD Cross-Department Session, Period & Audit Inspection (Dec 4, 2026)
- **What Changed**:
  - Added `AuditRecord` and `getAuditLogs(departmentFilter, typeFilter, limit)` to `DatabaseManager.java` to surface `attendance_audit_log` entries joined with session metadata.
  - Upgraded `HodAdminWindow.java` into a full-view console with dedicated tabs for **Sessions & Periods** (cross-department `ALL`/`BCA`/`BBA`/`EC` session inspection, force-end active sessions, void/cancel `-` sessions college-wide, and shared `+`/`-` college period management), **Overrides & Resets**, and **Audit Trail** filtering (`OVERRIDE` vs. `SESSION_VOID`).
- **Status**: Priority 13 complete.

### Session Checkpoint: Priority 14 Production Hardening & Deployment Runbook (Dec 5, 2026)
- **What Changed**:
  - Added `AppConfig.java` (`com.qrattendance.util`) to externalize SQLite DB path/URL (`ATTENDANCE_DB_PATH` / `ATTENDANCE_DB_URL`), HTTP server port (`ATTENDANCE_SERVER_PORT`), and temporary QR image path (`ATTENDANCE_QR_FILE`).
  - Wired `AppConfig` into `DatabaseManager.java`, `WebServer.java`, and `ClassSessionWindow.java`, adding automatic cleanup of temporary `active_class_qr.png` files on session end/void, app stop, and JVM shutdown.
  - Updated `LifecycleAndAttendanceTest.java` with isolated section identifiers so `mvn clean test` passes reliably (5/5 tests) against persistent databases.
  - Added `RUNBOOK.md` documenting environment overrides, `mvn clean test` verification, startup commands, and `cloudflared` Cloudflare Tunnel deployment.
- **Status**: Priority 14 complete — Full Roadmap (Priorities 1–14) finished and verified.

### Session Checkpoint: Full Test Run & Product UX Audit (Dec 7, 2026)
- **What Changed**:
  - Executed `mvn clean test` and manual UI walkthrough across login/portal flow, BCA faculty directory, period `+` / `-` selector, lecture duration options, secret code validation, and session launch.
  - Documented UI/UX polish items for upcoming product refinement (app-style home/portal tiles after sign-in, removing printed server port text and extra header tags, clean end-based period removal and custom duration/optional subject support, clearer secret code validation and minimum length check, and human-readable session labels).
- **Status**: Test run completed; UX audit logged for next product polish session.

### Session Checkpoint: Light Check-In / Carry-Over (Dec 8, 2026)
- **What Changed**:
  - Carried forward the product UI polish items (app-style home/portal tiles after sign-in, header cleanup, period `+` / `-` and custom duration/subject handling, secret code validation, and session labels) and Python/Go assistant track for the next active session.
- **Status**: Logged carry-over and committed.

### Session Checkpoint: POM Dependency Cleanup (Dec 9, 2026)
- **What Changed**:
  - Removed duplicate `com.google.zxing:core` and `com.google.zxing:javase` dependency declarations from `pom.xml` to eliminate Maven effective-model warnings.
- **Status**: `pom.xml` cleaned and verified.

### Session Checkpoint: Step 1 UX Polish — App-Tile Launcher & Header Cleanup (Dec 10, 2026)
- **What Changed**:
  - Updated `RoleLauncherWindow.java` to remove the printed server port footer and pull the student portal port dynamically from `AppConfig`.
  - Refactored `FacultyHomeWindow.java` so teachers land on a 4-tile Workspace Apps launcher first (Live QR Classroom, Student Attendance Overview, Student Web Portal, HOD / Admin Console) with a `← Apps` toggle and clean header subtitle.
- **Status**: UX Polish Step 1 complete and verified.

### Session Checkpoint: Step 2 UX Polish — Period Order, Custom Duration & Session Labels (Dec 11, 2026)
- **What Changed**:
  - Updated `ClassSessionWindow.java` so `- Period` removes from the last/highest period rather than jumping from earlier periods, and `+ Period` suggests the next trailing period.
  - Added a `Custom` option to `Lecture Duration (mins)` and made `Subject Code` optional (defaulting to `GENERAL` when blank).
  - Cleaned up the Secret Code Word prompt, added a 4-character minimum validation check with targeted error messages, and replaced `Session #<id>` status text with a human-readable date/day/period/section/subject label.
- **Status**: UX Polish Step 2 complete.

### Session Checkpoint: Step 3 UX Polish — HOD App-Tile Launcher & Full Polish Wrap-Up (Dec 12, 2026)
- **What Changed**:
  - Refactored `HodAdminWindow.java` so HOD/Admin users land on a 4-tile app launcher grid first (Sessions & Periods, Overrides & Resets, Audit Trail, BCA Faculty Workspace) with `← Apps` navigation back to the launcher.
  - Verified build and UI flow across launcher, faculty portal, live classroom session controls, and HOD console.
- **Status**: Product UX polish track complete.

### Session Checkpoint: End-to-End Verification & Product Release Freeze (Dec 13, 2026)
- **What Changed**:
  - Verified clean `mvn clean test` build (5/5 JUnit 5 tests passing) and completed full end-to-end UI smoke test across Role Launcher, Faculty Workspace tiles, Live QR Classroom controls, Student Web check-in, and HOD/Admin console.
  - Confirmed temporary QR cleanup and clean repository state for portfolio release.
- **Status**: QRAttendanceSystem v1.0 complete and verified.

### Session Checkpoint: Add Teacher/HOD/Student Accounts & Today's Test Data (Dec 13, 2026)
- **What Changed**:
  - Added `addTeacherAccount`, `addHodAccount`, and `addStudentAccount` (plus `hod_accounts` table initialization) in `DatabaseManager.java` so admins/HODs can create new accounts with hashed passwords.
  - Added account creation controls in `HodAdminWindow.java` for Teachers, HODs, and Students.
  - Verified test entries across `BCA` (`TCH005`, `HOD_BCA2`, `BCA2026010`) and today's session flow.
- **Status**: Account creation and Dec 13 test setup complete.

### Session Checkpoint: Light Check-In / Carry-Over (Dec 14, 2026)
- **What Changed**:
  - Light check-in day; carried forward the next UI & structural cleanup items (strict role separation removing HOD/Admin controls from the Teacher portal, adding the desktop Student Portal & full student profile view, structured department/class/student drill-down views, and modularizing oversized files).
- **Status**: Logged carry-over and committed.

### Session Checkpoint: Database Layer Code Split (In Progress) (Dec 15, 2026)
- **What Changed**:
  - Split database responsibilities under `com.qrattendance.db` into modular classes (`AttendanceRepository`, `AuthRepository`, `DatabaseConnection`, `DatabaseManager`, `DbUtil`, `SchemaInitializer`, `SessionRepository`, and `UserRepository`)[cite: 4].
  - Deferred full testing until the remaining file splits are completed; full change details will be documented once refactoring wraps up.
- **Status**: Database package split in progress; remaining code splits and testing queued.

### Session Checkpoint: GUI Layer Modularization & View Refactoring (Dec 16, 2026)
- **What Changed**:
  - Split oversized GUI windows under `com.qrattendance.gui` into dedicated view and reusable component classes (`AnalyticsView`, `AppTile`, `HodAuditView`, `HodOverridesView`, `HodSessionsView`, `HodUsersView`, `LiveQrView`, `PeriodSelectorRow`, `ReportHistoryView`, `StudentDirectoryView`, and `UiStatus`)[cite: 5].
  - Slimmed down `FacultyHomeWindow`, `ClassSessionWindow`, and `HodAdminWindow` into clean shells delegating layout and actions to modular views[cite: 5].
- **Status**: GUI layer refactoring complete; ready for full build verification (`mvn clean test`) and end-to-end UI testing.

### Session Checkpoint: Light Check-In / Refactor Wrap-Up Carry-Over (Dec 17, 2026)
- **What Changed**:
  - Light check-in day following the `db` and `gui` modularization passes.
  - Queued full build verification (`mvn clean test`), end-to-end UI testing, and remaining role-separation updates (removing HOD/Admin access from the Teacher portal, desktop Student Portal, and structured HOD drill-down views).
- **Status**: Logged carry-over; ready for testing and next feature pass.

### Session Checkpoint: Post-Refactor Architecture Review & Role-Flow Scoping (Dec 18, 2026)
- **What Changed**:
  - Reviewed the refactored `com.qrattendance.db` and `com.qrattendance.gui` package layout and mapped out remaining cleanup points before full regression testing.
  - Scoped the next implementation pass: removing HOD/Admin navigation from Teacher screens, designing the desktop Student Portal + full-screen student profile view, and replacing flat session dumps with structured department → section → class drill-down views.
- **Status**: Scoping complete; ready to execute clean build verification and UI role-separation updates.
