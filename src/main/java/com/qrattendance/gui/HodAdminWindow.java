package com.qrattendance.gui;

import com.qrattendance.db.DatabaseManager;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Separator;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HodAdminWindow {

    private static final String URL = "jdbc:sqlite:attendance.db";
    private static final String HOD_USER = "hod";
    private static final String HOD_PASS = "admin123";

    public static class AttendanceRow {
        private final SimpleIntegerProperty logId;
        private final SimpleIntegerProperty classId;
        private final SimpleStringProperty sessionDay;
        private final SimpleStringProperty department;
        private final SimpleStringProperty classSection;
        private final SimpleStringProperty subject;
        private final SimpleStringProperty rollNo;
        private final SimpleStringProperty studentName;
        private final SimpleStringProperty status;
        private final SimpleStringProperty timestamp;

        public AttendanceRow(
                int logId,
                int classId,
                String sessionDay,
                String department,
                String classSection,
                String subject,
                String rollNo,
                String studentName,
                String status,
                String timestamp
        ) {
            this.logId = new SimpleIntegerProperty(logId);
            this.classId = new SimpleIntegerProperty(classId);
            this.sessionDay = new SimpleStringProperty(sessionDay);
            this.department = new SimpleStringProperty(department);
            this.classSection = new SimpleStringProperty(classSection);
            this.subject = new SimpleStringProperty(subject);
            this.rollNo = new SimpleStringProperty(rollNo);
            this.studentName = new SimpleStringProperty(studentName);
            this.status = new SimpleStringProperty(status);
            this.timestamp = new SimpleStringProperty(timestamp);
        }

        public int getLogId() { return logId.get(); }
        public int getClassId() { return classId.get(); }
        public String getSessionDay() { return sessionDay.get(); }
        public String getDepartment() { return department.get(); }
        public String getClassSection() { return classSection.get(); }
        public String getSubject() { return subject.get(); }
        public String getRollNo() { return rollNo.get(); }
        public String getStudentName() { return studentName.get(); }
        public String getStatus() { return status.get(); }
        public String getTimestamp() { return timestamp.get(); }
    }

    public static class AuditRow {
        private final SimpleIntegerProperty auditId;
        private final SimpleIntegerProperty classId;
        private final SimpleStringProperty rollNo;
        private final SimpleStringProperty oldStatus;
        private final SimpleStringProperty newStatus;
        private final SimpleStringProperty changedBy;
        private final SimpleStringProperty reason;
        private final SimpleStringProperty changedAt;

        public AuditRow(int auditId, int classId, String rollNo, String oldStatus, String newStatus, String changedBy, String reason, String changedAt) {
            this.auditId = new SimpleIntegerProperty(auditId);
            this.classId = new SimpleIntegerProperty(classId);
            this.rollNo = new SimpleStringProperty(rollNo);
            this.oldStatus = new SimpleStringProperty(oldStatus);
            this.newStatus = new SimpleStringProperty(newStatus);
            this.changedBy = new SimpleStringProperty(changedBy);
            this.reason = new SimpleStringProperty(reason);
            this.changedAt = new SimpleStringProperty(changedAt);
        }

        public int getAuditId() { return auditId.get(); }
        public int getClassId() { return classId.get(); }
        public String getRollNo() { return rollNo.get(); }
        public String getOldStatus() { return oldStatus.get(); }
        public String getNewStatus() { return newStatus.get(); }
        public String getChangedBy() { return changedBy.get(); }
        public String getReason() { return reason.get(); }
        public String getChangedAt() { return changedAt.get(); }
    }

    public static class ResetRequestRow {
        private final SimpleIntegerProperty requestId;
        private final SimpleStringProperty role;
        private final SimpleStringProperty accountId;
        private final SimpleStringProperty status;
        private final SimpleStringProperty note;
        private final SimpleStringProperty requestedAt;
        private final SimpleStringProperty resolvedAt;

        public ResetRequestRow(DatabaseManager.PasswordResetRequest r) {
            this.requestId = new SimpleIntegerProperty(r.requestId);
            this.role = new SimpleStringProperty(r.role);
            this.accountId = new SimpleStringProperty(r.accountId);
            this.status = new SimpleStringProperty(r.status);
            this.note = new SimpleStringProperty(r.note);
            this.requestedAt = new SimpleStringProperty(r.requestedAt);
            this.resolvedAt = new SimpleStringProperty(r.resolvedAt == null ? "-" : r.resolvedAt);
        }

        public int getRequestId() { return requestId.get(); }
        public String getRole() { return role.get(); }
        public String getAccountId() { return accountId.get(); }
        public String getStatus() { return status.get(); }
        public String getNote() { return note.get(); }
        public String getRequestedAt() { return requestedAt.get(); }
        public String getResolvedAt() { return resolvedAt.get(); }
    }

    public static void openLoginWindow() {
        DatabaseManager.initializeDatabase();

        Stage stage = new Stage();
        stage.setTitle("HOD / Admin Portal Login");

        Label heading = new Label("HOD / Administrative Login");
        heading.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        Label hint = new Label("Authorized Department Administration Only");
        hint.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");

        TextField userField = new TextField();
        userField.setPromptText("Admin Username");

        PasswordField passField = new PasswordField();
        passField.setPromptText("Admin Password");

        Label errorLabel = new Label();
        errorLabel.setStyle("-fx-text-fill: #c0392b;");

        Button loginBtn = new Button("Sign In to Admin Panel");
        loginBtn.setMaxWidth(Double.MAX_VALUE);

        Runnable handleLogin = () -> {
            String u = userField.getText().trim();
            String p = passField.getText();
            if (HOD_USER.equalsIgnoreCase(u) && DatabaseManager.verifyPassword(p, HOD_PASS)) {
                showDashboard(stage, u.toUpperCase(Locale.ROOT));
            } else {
                errorLabel.setText("Authentication failed. Invalid username or password.");
            }
        };

        loginBtn.setOnAction(e -> handleLogin.run());
        passField.setOnAction(e -> handleLogin.run());

        VBox layout = new VBox(12, heading, hint, userField, passField, loginBtn, errorLabel);
        layout.setPadding(new Insets(24));
        layout.setAlignment(Pos.CENTER);

        stage.setScene(new Scene(layout, 360, 270));
        stage.show();
    }

    private static void showDashboard(Stage stage, String adminUser) {
        stage.setTitle("HOD Attendance Control & Audit Trail (" + adminUser + ")");

        ObservableList<AttendanceRow> attendanceData = FXCollections.observableArrayList();
        ObservableList<AuditRow> auditData = FXCollections.observableArrayList();
        ObservableList<ResetRequestRow> resetData = FXCollections.observableArrayList();

        List<String> availableDepts = DatabaseManager.getAllDepartments();
        List<String> filterDeptOptions = new ArrayList<>();
        filterDeptOptions.add("ALL");
        filterDeptOptions.addAll(availableDepts);

        // --- Filter Controls ---
        ComboBox<String> deptFilterBox = new ComboBox<>(FXCollections.observableArrayList(filterDeptOptions));
        deptFilterBox.setValue("ALL");

        TextField sectionFilterField = new TextField();
        sectionFilterField.setPromptText("Section (e.g., BCA-2026-A)");
        sectionFilterField.setPrefWidth(140);

        TextField dateFilterField = new TextField();
        dateFilterField.setPromptText("Date (yyyy-MM-dd)");
        dateFilterField.setPrefWidth(135);

        TextField subjectFilterField = new TextField();
        subjectFilterField.setPromptText("Subject (e.g., JAVA_101)");
        subjectFilterField.setPrefWidth(145);

        Button filterBtn = new Button("Apply Filters");
        Button resetFilterBtn = new Button("Reset");

        HBox filterBar = new HBox(8, deptFilterBox, sectionFilterField, dateFilterField, subjectFilterField, filterBtn, resetFilterBtn);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        // --- Attendance Logs Table ---
        TableView<AttendanceRow> logsTable = new TableView<>(attendanceData);
        logsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<AttendanceRow, Number> colLogId = new TableColumn<>("Log ID");
        colLogId.setCellValueFactory(c -> c.getValue().logId);

        TableColumn<AttendanceRow, String> colSession = new TableColumn<>("Date / Session");
        colSession.setCellValueFactory(c -> new SimpleStringProperty(
                (c.getValue().getSessionDay().isEmpty() ? "N/A" : c.getValue().getSessionDay())
                        + " • #" + c.getValue().getClassId()
        ));

        TableColumn<AttendanceRow, String> colDeptSec = new TableColumn<>("Dept / Section");
        colDeptSec.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getDepartment() + " / " + c.getValue().getClassSection()
        ));

        TableColumn<AttendanceRow, String> colSubject = new TableColumn<>("Subject");
        colSubject.setCellValueFactory(c -> c.getValue().subject);

        TableColumn<AttendanceRow, String> colRoll = new TableColumn<>("Roll No");
        colRoll.setCellValueFactory(c -> c.getValue().rollNo);

        TableColumn<AttendanceRow, String> colName = new TableColumn<>("Student Name");
        colName.setCellValueFactory(c -> c.getValue().studentName);

        TableColumn<AttendanceRow, String> colStatus = new TableColumn<>("Status");
        colStatus.setCellValueFactory(c -> c.getValue().status);

        TableColumn<AttendanceRow, String> colTime = new TableColumn<>("Timestamp");
        colTime.setCellValueFactory(c -> c.getValue().timestamp);

        logsTable.getColumns().addAll(colLogId, colSession, colDeptSec, colSubject, colRoll, colName, colStatus, colTime);

        // --- Manual Override Controls ---
        Label overrideTitle = new Label("Manual Attendance Override (With Audit Logging)");
        overrideTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");

        TextField sessionIdField = new TextField();
        sessionIdField.setPromptText("Session ID");
        sessionIdField.setPrefWidth(90);

        TextField rollField = new TextField();
        rollField.setPromptText("Roll No (e.g., BCA2026001)");
        rollField.setPrefWidth(150);

        ComboBox<String> statusBox = new ComboBox<>(FXCollections.observableArrayList("ON-DUTY", "PRESENT", "ABSENT"));
        statusBox.setValue("ON-DUTY");

        TextField reasonField = new TextField();
        reasonField.setPromptText("Mandatory Reason (e.g., Official Hackathon / Medical Exemption)");
        HBox.setHgrow(reasonField, Priority.ALWAYS);

        Button applyOverrideBtn = new Button("Apply Override");
        Label feedbackLabel = new Label();

        logsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (newSel != null) {
                sessionIdField.setText(String.valueOf(newSel.getClassId()));
                rollField.setText(newSel.getRollNo());
            }
        });

        HBox overrideRow = new HBox(8, sessionIdField, rollField, statusBox, reasonField, applyOverrideBtn);
        overrideRow.setAlignment(Pos.CENTER_LEFT);

        // --- Audit Trail Table ---
        TableView<AuditRow> auditTable = new TableView<>(auditData);
        auditTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<AuditRow, Number> aIdCol = new TableColumn<>("Audit ID");
        aIdCol.setCellValueFactory(c -> c.getValue().auditId);

        TableColumn<AuditRow, Number> aSessCol = new TableColumn<>("Session");
        aSessCol.setCellValueFactory(c -> c.getValue().classId);

        TableColumn<AuditRow, String> aRollCol = new TableColumn<>("Roll No");
        aRollCol.setCellValueFactory(c -> c.getValue().rollNo);

        TableColumn<AuditRow, String> aOldCol = new TableColumn<>("Old Status");
        aOldCol.setCellValueFactory(c -> c.getValue().oldStatus);

        TableColumn<AuditRow, String> aNewCol = new TableColumn<>("New Status");
        aNewCol.setCellValueFactory(c -> c.getValue().newStatus);

        TableColumn<AuditRow, String> aByCol = new TableColumn<>("Changed By");
        aByCol.setCellValueFactory(c -> c.getValue().changedBy);

        TableColumn<AuditRow, String> aReasonCol = new TableColumn<>("Reason");
        aReasonCol.setCellValueFactory(c -> c.getValue().reason);

        TableColumn<AuditRow, String> aTimeCol = new TableColumn<>("Changed At");
        aTimeCol.setCellValueFactory(c -> c.getValue().changedAt);

        auditTable.getColumns().addAll(aIdCol, aSessCol, aRollCol, aOldCol, aNewCol, aByCol, aReasonCol, aTimeCol);

        // --- Tab 3: Manage Users & Credentials ---
        Label addStudentTitle = new Label("Add Student Account");
        addStudentTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");

        TextField stdRollField = new TextField();
        stdRollField.setPromptText("Roll No (e.g., BCA2026002)");

        TextField stdNameField = new TextField();
        stdNameField.setPromptText("Student Full Name");

        TextField stdEmailField = new TextField();
        stdEmailField.setPromptText("Student Email");

        ComboBox<String> stdDeptBox = new ComboBox<>(FXCollections.observableArrayList(availableDepts));
        stdDeptBox.setValue("BCA");
        stdDeptBox.setMaxWidth(Double.MAX_VALUE);

        TextField stdSectionField = new TextField();
        stdSectionField.setPromptText("Class / Section (e.g., BCA-2026-A)");
        stdSectionField.setText("BCA-2026-A");

        stdDeptBox.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && (stdSectionField.getText().trim().isEmpty()
                    || (oldVal != null && stdSectionField.getText().trim().equalsIgnoreCase(oldVal + "-2026-A")))) {
                stdSectionField.setText(newVal + "-2026-A");
            }
        });

        PasswordField stdPassField = new PasswordField();
        stdPassField.setPromptText("Initial Password");

        Button addStudentBtn = new Button("Create Student");
        Label stdStatusLabel = new Label();

        addStudentBtn.setOnAction(e -> {
            String r = stdRollField.getText().trim();
            String n = stdNameField.getText().trim();
            String em = stdEmailField.getText().trim();
            String dp = stdDeptBox.getValue();
            String sec = stdSectionField.getText().trim();
            String pw = stdPassField.getText().trim();

            if (r.isEmpty() || n.isEmpty() || em.isEmpty() || pw.isEmpty()) {
                stdStatusLabel.setStyle("-fx-text-fill: #c0392b;");
                stdStatusLabel.setText("All student fields (Roll No, Name, Email, Password) are required.");
                return;
            }

            boolean created = DatabaseManager.registerStudent(r, n, em, dp, sec, pw);
            if (created) {
                stdStatusLabel.setStyle("-fx-text-fill: #27ae60;");
                stdStatusLabel.setText("Student created: " + r.toUpperCase(Locale.ROOT) + " (" + dp + " • " + sec + ")");
                stdRollField.clear();
                stdNameField.clear();
                stdEmailField.clear();
                stdPassField.clear();
            } else {
                stdStatusLabel.setStyle("-fx-text-fill: #c0392b;");
                stdStatusLabel.setText("Could not create student (Roll No may already exist).");
            }
        });

        VBox addStudentBox = new VBox(
                10,
                addStudentTitle,
                stdRollField,
                stdNameField,
                stdEmailField,
                stdDeptBox,
                stdSectionField,
                stdPassField,
                addStudentBtn,
                stdStatusLabel
        );
        addStudentBox.setPadding(new Insets(12));
        addStudentBox.setStyle("-fx-border-color: #cbd5e1; -fx-border-radius: 6; -fx-background-color: #ffffff;");
        HBox.setHgrow(addStudentBox, Priority.ALWAYS);

        Label addTeacherTitle = new Label("Add Teacher Account");
        addTeacherTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");

        TextField tchIdField = new TextField();
        tchIdField.setPromptText("Teacher ID (e.g., TCH004)");

        TextField tchNameField = new TextField();
        tchNameField.setPromptText("Teacher Full Name");

        ComboBox<String> tchDeptBox = new ComboBox<>(FXCollections.observableArrayList(availableDepts));
        tchDeptBox.setValue("BCA");
        tchDeptBox.setMaxWidth(Double.MAX_VALUE);

        PasswordField tchPassField = new PasswordField();
        tchPassField.setPromptText("Initial Password");

        Button addTeacherBtn = new Button("Create Teacher");
        Label tchStatusLabel = new Label();

        addTeacherBtn.setOnAction(e -> {
            String tid = tchIdField.getText().trim();
            String tname = tchNameField.getText().trim();
            String dept = tchDeptBox.getValue();
            String tpw = tchPassField.getText().trim();

            if (tid.isEmpty() || tname.isEmpty() || dept == null || tpw.isEmpty()) {
                tchStatusLabel.setStyle("-fx-text-fill: #c0392b;");
                tchStatusLabel.setText("All teacher fields (ID, Name, Department, Password) are required.");
                return;
            }

            boolean created = DatabaseManager.registerTeacher(tid, tname, dept, tpw);
            if (created) {
                tchStatusLabel.setStyle("-fx-text-fill: #27ae60;");
                tchStatusLabel.setText("Teacher created: " + tid.toUpperCase(Locale.ROOT) + " (" + tname + " • " + dept + ")");
                tchIdField.clear();
                tchNameField.clear();
                tchPassField.clear();
            } else {
                tchStatusLabel.setStyle("-fx-text-fill: #c0392b;");
                tchStatusLabel.setText("Could not create teacher (Teacher ID may already exist).");
            }
        });

        VBox addTeacherBox = new VBox(
                10,
                addTeacherTitle,
                tchIdField,
                tchNameField,
                tchDeptBox,
                tchPassField,
                addTeacherBtn,
                tchStatusLabel
        );
        addTeacherBox.setPadding(new Insets(12));
        addTeacherBox.setStyle("-fx-border-color: #cbd5e1; -fx-border-radius: 6; -fx-background-color: #ffffff;");
        HBox.setHgrow(addTeacherBox, Priority.ALWAYS);

        HBox usersRow = new HBox(16, addStudentBox, addTeacherBox);
        usersRow.setPadding(new Insets(14));

        // --- Tab 4: Password Reset Requests ---
        TableView<ResetRequestRow> resetTable = new TableView<>(resetData);
        resetTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<ResetRequestRow, Number> rIdCol = new TableColumn<>("Req ID");
        rIdCol.setCellValueFactory(c -> c.getValue().requestId);

        TableColumn<ResetRequestRow, String> rRoleCol = new TableColumn<>("Role");
        rRoleCol.setCellValueFactory(c -> c.getValue().role);

        TableColumn<ResetRequestRow, String> rAcctCol = new TableColumn<>("Account ID");
        rAcctCol.setCellValueFactory(c -> c.getValue().accountId);

        TableColumn<ResetRequestRow, String> rStatusCol = new TableColumn<>("Status");
        rStatusCol.setCellValueFactory(c -> c.getValue().status);

        TableColumn<ResetRequestRow, String> rNoteCol = new TableColumn<>("Note");
        rNoteCol.setCellValueFactory(c -> c.getValue().note);

        TableColumn<ResetRequestRow, String> rReqAtCol = new TableColumn<>("Requested At");
        rReqAtCol.setCellValueFactory(c -> c.getValue().requestedAt);

        TableColumn<ResetRequestRow, String> rResAtCol = new TableColumn<>("Resolved At");
        rResAtCol.setCellValueFactory(c -> c.getValue().resolvedAt);

        resetTable.getColumns().addAll(rIdCol, rRoleCol, rAcctCol, rStatusCol, rNoteCol, rReqAtCol, rResAtCol);

        TextField resetReqIdField = new TextField();
        resetReqIdField.setPromptText("Req ID");
        resetReqIdField.setPrefWidth(80);

        TextField tempPassField = new TextField();
        tempPassField.setPromptText("New Temporary Password");
        HBox.setHgrow(tempPassField, Priority.ALWAYS);

        Button approveResetBtn = new Button("Approve & Reset Password");
        Button refreshResetBtn = new Button("Refresh Requests");
        Label resetFeedbackLabel = new Label();

        resetTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (newSel != null) {
                resetReqIdField.setText(String.valueOf(newSel.getRequestId()));
            }
        });

        HBox resetActionRow = new HBox(8, resetReqIdField, tempPassField, approveResetBtn, refreshResetBtn);
        resetActionRow.setAlignment(Pos.CENTER_LEFT);

        // --- Loaders ---
        Runnable refreshTables = () -> {
            attendanceData.setAll(fetchAttendanceRows(
                    deptFilterBox.getValue(),
                    sectionFilterField.getText(),
                    dateFilterField.getText(),
                    subjectFilterField.getText()
            ));
            auditData.setAll(fetchAuditRows());
            List<ResetRequestRow> rows = new ArrayList<>();
            for (DatabaseManager.PasswordResetRequest r : DatabaseManager.getPasswordResetRequests()) {
                rows.add(new ResetRequestRow(r));
            }
            resetData.setAll(rows);
        };

        refreshResetBtn.setOnAction(e -> refreshTables.run());

        approveResetBtn.setOnAction(e -> {
            String idText = resetReqIdField.getText().trim();
            String tempPass = tempPassField.getText().trim();
            if (idText.isEmpty() || tempPass.isEmpty()) {
                resetFeedbackLabel.setStyle("-fx-text-fill: #c0392b;");
                resetFeedbackLabel.setText("Enter both Request ID and a New Temporary Password.");
                return;
            }
            try {
                int reqId = Integer.parseInt(idText);
                boolean ok = DatabaseManager.approvePasswordReset(reqId, tempPass);
                if (ok) {
                    resetFeedbackLabel.setStyle("-fx-text-fill: #27ae60;");
                    resetFeedbackLabel.setText("Password reset & request #" + reqId + " marked RESOLVED.");
                    tempPassField.clear();
                    refreshTables.run();
                } else {
                    resetFeedbackLabel.setStyle("-fx-text-fill: #c0392b;");
                    resetFeedbackLabel.setText("Could not reset password. Verify Request ID and account.");
                }
            } catch (NumberFormatException ex) {
                resetFeedbackLabel.setStyle("-fx-text-fill: #c0392b;");
                resetFeedbackLabel.setText("Request ID must be a valid number.");
            }
        });

        filterBtn.setOnAction(e -> refreshTables.run());
        resetFilterBtn.setOnAction(e -> {
            deptFilterBox.setValue("ALL");
            sectionFilterField.clear();
            dateFilterField.clear();
            subjectFilterField.clear();
            refreshTables.run();
        });

        applyOverrideBtn.setOnAction(e -> {
            String sessText = sessionIdField.getText().trim();
            String rollText = rollField.getText().trim();
            String newStatus = statusBox.getValue();
            String reason = reasonField.getText().trim();

            if (sessText.isEmpty() || rollText.isEmpty() || reason.isEmpty()) {
                feedbackLabel.setStyle("-fx-text-fill: #c0392b;");
                feedbackLabel.setText("Error: Session ID, Roll No, and Reason are all required for audit compliance.");
                return;
            }

            try {
                int classId = Integer.parseInt(sessText);
                boolean ok = DatabaseManager.overrideAttendanceStatus(classId, rollText, newStatus, adminUser, reason);
                if (ok) {
                    feedbackLabel.setStyle("-fx-text-fill: #27ae60;");
                    feedbackLabel.setText("Override saved & logged in audit trail: " + rollText + " -> " + newStatus);
                    reasonField.clear();
                    refreshTables.run();
                } else {
                    feedbackLabel.setStyle("-fx-text-fill: #c0392b;");
                    feedbackLabel.setText("Failed to apply override. Check Session ID and Roll No.");
                }
            } catch (NumberFormatException ex) {
                feedbackLabel.setStyle("-fx-text-fill: #c0392b;");
                feedbackLabel.setText("Error: Session ID must be a valid number.");
            }
        });

        refreshTables.run();

        VBox logsPane = new VBox(10, filterBar, logsTable, new Separator(), overrideTitle, overrideRow, feedbackLabel);
        logsPane.setPadding(new Insets(12));
        VBox.setVgrow(logsTable, Priority.ALWAYS);

        VBox auditPane = new VBox(10, auditTable);
        auditPane.setPadding(new Insets(12));
        VBox.setVgrow(auditTable, Priority.ALWAYS);

        VBox resetPane = new VBox(10, resetTable, new Separator(), resetActionRow, resetFeedbackLabel);
        resetPane.setPadding(new Insets(12));
        VBox.setVgrow(resetTable, Priority.ALWAYS);

        Tab logsTab = new Tab("Attendance Logs & Overrides", logsPane);
        logsTab.setClosable(false);

        Tab auditTab = new Tab("Audit Trail History", auditPane);
        auditTab.setClosable(false);

        Tab usersTab = new Tab("Manage Users & Credentials", usersRow);
        usersTab.setClosable(false);

        Tab resetTab = new Tab("Password Reset Requests", resetPane);
        resetTab.setClosable(false);

        TabPane tabPane = new TabPane(logsTab, auditTab, usersTab, resetTab);

        stage.setScene(new Scene(tabPane, 1020, 560));
        stage.centerOnScreen();
    }

    private static List<AttendanceRow> fetchAttendanceRows(
            String deptFilter,
            String sectionFilter,
            String dateFilter,
            String subjectFilter
    ) {
        List<AttendanceRow> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT a.log_id, a.class_id, COALESCE(substr(c.date_time, 1, 10), '') AS session_day, " +
                        "COALESCE(s.department, c.department, 'BCA') AS department, " +
                        "COALESCE(s.class_section, c.class_section, 'BCA-2026-A') AS class_section, " +
                        "COALESCE(c.subject_name, 'N/A') AS subject_name, " +
                        "a.student_roll_no, COALESCE(s.name, 'Unknown') AS student_name, a.status, a.timestamp " +
                        "FROM attendance_logs a " +
                        "LEFT JOIN classes c ON a.class_id = c.class_id " +
                        "LEFT JOIN students s ON UPPER(a.student_roll_no) = UPPER(s.roll_no) " +
                        "WHERE 1=1 "
        );

        List<String> params = new ArrayList<>();
        if (deptFilter != null && !deptFilter.trim().isEmpty() && !"ALL".equalsIgnoreCase(deptFilter.trim())) {
            sql.append("AND UPPER(COALESCE(s.department, c.department, 'BCA')) = ? ");
            params.add(deptFilter.trim().toUpperCase(Locale.ROOT));
        }
        if (sectionFilter != null && !sectionFilter.trim().isEmpty()) {
            sql.append("AND UPPER(COALESCE(s.class_section, c.class_section, '')) LIKE ? ");
            params.add("%" + sectionFilter.trim().toUpperCase(Locale.ROOT) + "%");
        }
        if (dateFilter != null && !dateFilter.trim().isEmpty()) {
            sql.append("AND a.timestamp LIKE ? ");
            params.add(dateFilter.trim() + "%");
        }
        if (subjectFilter != null && !subjectFilter.trim().isEmpty()) {
            sql.append("AND UPPER(COALESCE(c.subject_name, '')) LIKE ? ");
            params.add("%" + subjectFilter.trim().toUpperCase(Locale.ROOT) + "%");
        }
        sql.append("ORDER BY a.log_id DESC");

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                pstmt.setString(i + 1, params.get(i));
            }

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    list.add(new AttendanceRow(
                            rs.getInt("log_id"),
                            rs.getInt("class_id"),
                            rs.getString("session_day"),
                            rs.getString("department"),
                            rs.getString("class_section"),
                            rs.getString("subject_name"),
                            rs.getString("student_roll_no"),
                            rs.getString("student_name"),
                            rs.getString("status"),
                            rs.getString("timestamp")
                    ));
                }
            }
        } catch (SQLException e) {
            System.out.println("[HOD UI ERROR] Failed to load attendance logs: " + e.getMessage());
        }
        return list;
    }

    private static List<AuditRow> fetchAuditRows() {
        List<AuditRow> list = new ArrayList<>();
        String sql = "SELECT audit_id, class_id, student_roll_no, old_status, new_status, changed_by, reason, changed_at " +
                "FROM attendance_audit_log ORDER BY audit_id DESC";

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                list.add(new AuditRow(
                        rs.getInt("audit_id"),
                        rs.getInt("class_id"),
                        rs.getString("student_roll_no"),
                        rs.getString("old_status"),
                        rs.getString("new_status"),
                        rs.getString("changed_by"),
                        rs.getString("reason"),
                        rs.getString("changed_at")
                ));
            }
        } catch (SQLException e) {
            System.out.println("[HOD UI ERROR] Failed to load audit logs: " + e.getMessage());
        }
        return list;
    }
}
