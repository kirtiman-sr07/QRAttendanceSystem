package com.qrattendance.gui;

import com.qrattendance.db.DatabaseManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HodAdminWindow {

    public static class SessionTableRow {
        private final DatabaseManager.SessionRecord raw;
        private final SimpleStringProperty sessionId;
        private final SimpleStringProperty status;
        private final SimpleStringProperty deptSection;
        private final SimpleStringProperty subject;
        private final SimpleStringProperty periodDuration;
        private final SimpleStringProperty faculty;
        private final SimpleStringProperty attendance;
        private final SimpleStringProperty startedAt;

        public SessionTableRow(DatabaseManager.SessionRecord r) {
            this.raw = r;
            this.sessionId = new SimpleStringProperty("#" + r.classId);
            this.status = new SimpleStringProperty(r.status);
            this.deptSection = new SimpleStringProperty(r.department + " / " + r.classSection);
            this.subject = new SimpleStringProperty(r.subjectName);
            this.periodDuration = new SimpleStringProperty(r.periodName + " (" + r.durationMins + "m)");
            this.faculty = new SimpleStringProperty(r.teacherName);
            this.attendance = new SimpleStringProperty(r.attendedCount + " / " + r.loggedCount);
            this.startedAt = new SimpleStringProperty(r.startedAt);
        }
    }

    public static class AuditTableRow {
        private final SimpleStringProperty auditId;
        private final SimpleStringProperty sessionInfo;
        private final SimpleStringProperty target;
        private final SimpleStringProperty transition;
        private final SimpleStringProperty actor;
        private final SimpleStringProperty reason;
        private final SimpleStringProperty timestamp;

        public AuditTableRow(DatabaseManager.AuditRecord r) {
            this.auditId = new SimpleStringProperty("#" + r.auditId);
            this.sessionInfo = new SimpleStringProperty("#" + r.classId + " (" + r.department + " • " + r.subjectName + ")");
            this.target = new SimpleStringProperty(r.studentRollNo);
            this.transition = new SimpleStringProperty(r.oldStatus + " → " + r.newStatus);
            this.actor = new SimpleStringProperty(r.changedBy);
            this.reason = new SimpleStringProperty(r.reason);
            this.timestamp = new SimpleStringProperty(r.changedAt);
        }
    }

    public static void openLoginWindow() {
        Stage loginStage = new Stage();
        loginStage.setTitle("HOD / Admin Verification");

        Label title = new Label("HOD / Admin Access");
        title.getStyleClass().add("app-title");

        Label subtitle = new Label("Cross-department session, period, override & audit control");
        subtitle.getStyleClass().add("app-subtitle");

        TextField hodIdField = new TextField("HOD_ADMIN");
        hodIdField.setPromptText("HOD ID (e.g., HOD_BCA or HOD_ADMIN)");
        hodIdField.getStyleClass().add("text-field");

        PasswordField pinField = new PasswordField();
        pinField.setPromptText("Admin PIN (HOD2026)");
        pinField.getStyleClass().add("password-field");

        Label feedback = new Label("Enter HOD credentials to open console.");
        feedback.getStyleClass().add("muted-label");

        Button verifyBtn = new Button("Open HOD Console");
        verifyBtn.getStyleClass().add("btn-primary");

        Runnable attemptUnlock = () -> {
            String actor = hodIdField.getText() == null ? "" : hodIdField.getText().trim().toUpperCase(Locale.ROOT);
            String pin = pinField.getText() == null ? "" : pinField.getText().trim();
            if (actor.isEmpty()) {
                actor = "HOD_ADMIN";
            }
            if ("HOD2026".equals(pin) || "ADMIN123".equals(pin)) {
                openConsole(actor);
                loginStage.close();
            } else {
                feedback.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
                feedback.setText("Invalid HOD PIN. Hint: HOD2026");
            }
        };

        verifyBtn.setOnAction(e -> attemptUnlock.run());
        pinField.setOnAction(e -> attemptUnlock.run());

        VBox card = new VBox(12, title, subtitle, hodIdField, pinField, verifyBtn, feedback);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(20));

        VBox root = new VBox(card);
        root.setPadding(new Insets(18));
        root.getStyleClass().add("root-bg");

        Scene scene = new Scene(root, 420, 290);
        URL cssUrl = HodAdminWindow.class.getResource("/styles/app.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }
        loginStage.setScene(scene);
        loginStage.centerOnScreen();
        loginStage.show();
    }

    public static void openConsole(String hodActor) {
        DatabaseManager.initializeDatabase();

        Stage stage = new Stage();
        stage.setTitle("QRAttendance — HOD Console (" + hodActor + ")");

        // --- Top App Bar ---
        Button backToAppsBtn = new Button("← Apps");
        backToAppsBtn.getStyleClass().add("btn-secondary");
        backToAppsBtn.setVisible(false);
        backToAppsBtn.setManaged(false);

        Label title = new Label("HOD College-Wide Console");
        title.getStyleClass().add("app-title");

        Label subtitle = new Label(hodActor);
        subtitle.getStyleClass().add("app-subtitle");

        VBox titleBox = new VBox(2, title, subtitle);

        Button closeBtn = new Button("Close Console");
        closeBtn.getStyleClass().add("btn-secondary");
        closeBtn.setOnAction(e -> stage.close());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox topBar = new HBox(10, backToAppsBtn, titleBox, spacer, closeBtn);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.getStyleClass().add("topbar");

        Label globalStatus = new Label("Ready.");
        globalStatus.getStyleClass().add("muted-label");

        // ============================================================
        // VIEW 1: CROSS-DEPARTMENT SESSIONS, VOID (-) & SHARED PERIODS
        // ============================================================
        List<String> depts = new ArrayList<>();
        depts.add("ALL");
        depts.addAll(DatabaseManager.getAllDepartments());

        ComboBox<String> deptFilter = new ComboBox<>(FXCollections.observableArrayList(depts));
        deptFilter.setValue("ALL");

        TextField voidReasonField = new TextField();
        voidReasonField.setPromptText("Reason for voiding / force-ending selected session...");
        voidReasonField.getStyleClass().add("text-field");
        HBox.setHgrow(voidReasonField, Priority.ALWAYS);

        Button forceEndBtn = new Button("Force End Active");
        forceEndBtn.getStyleClass().add("btn-secondary");

        Button voidSessionBtn = new Button("Void / Cancel (-)");
        voidSessionBtn.getStyleClass().add("btn-secondary");

        Button refreshSessionsBtn = new Button("Refresh");
        refreshSessionsBtn.getStyleClass().add("btn-chip");

        HBox sessionControlBar = new HBox(8, new Label("Dept:"), deptFilter, voidReasonField, forceEndBtn, voidSessionBtn, refreshSessionsBtn);
        sessionControlBar.setAlignment(Pos.CENTER_LEFT);

        ObservableList<SessionTableRow> sessionRows = FXCollections.observableArrayList();
        TableView<SessionTableRow> sessionTable = new TableView<>(sessionRows);
        sessionTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(sessionTable, Priority.ALWAYS);

        TableColumn<SessionTableRow, String> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(c -> c.getValue().sessionId);
        colId.setMaxWidth(70);

        TableColumn<SessionTableRow, String> colSt = new TableColumn<>("Status");
        colSt.setCellValueFactory(c -> c.getValue().status);
        colSt.setMaxWidth(95);

        TableColumn<SessionTableRow, String> colScope = new TableColumn<>("Dept / Section");
        colScope.setCellValueFactory(c -> c.getValue().deptSection);

        TableColumn<SessionTableRow, String> colSubj = new TableColumn<>("Subject");
        colSubj.setCellValueFactory(c -> c.getValue().subject);

        TableColumn<SessionTableRow, String> colPer = new TableColumn<>("Period & Duration");
        colPer.setCellValueFactory(c -> c.getValue().periodDuration);

        TableColumn<SessionTableRow, String> colFac = new TableColumn<>("Faculty");
        colFac.setCellValueFactory(c -> c.getValue().faculty);

        TableColumn<SessionTableRow, String> colAtt = new TableColumn<>("Present/Logged");
        colAtt.setCellValueFactory(c -> c.getValue().attendance);

        TableColumn<SessionTableRow, String> colStart = new TableColumn<>("Started At");
        colStart.setCellValueFactory(c -> c.getValue().startedAt);

        sessionTable.getColumns().addAll(colId, colSt, colScope, colSubj, colPer, colFac, colAtt, colStart);

        Label periodMgmtTitle = new Label("College-Wide Shared Periods (+ / -)");
        periodMgmtTitle.getStyleClass().add("section-title");

        ListView<String> periodListView = new ListView<>(
                FXCollections.observableArrayList(DatabaseManager.getCollegePeriods())
        );
        periodListView.setPrefHeight(95);
        HBox.setHgrow(periodListView, Priority.ALWAYS);

        TextField newPeriodField = new TextField();
        newPeriodField.setPromptText("New period label (e.g., Period 6)");
        newPeriodField.getStyleClass().add("text-field");

        Button addPeriodBtn = new Button("+ Add Period");
        addPeriodBtn.getStyleClass().add("btn-primary");

        Button removePeriodBtn = new Button("- Remove Selected");
        removePeriodBtn.getStyleClass().add("btn-secondary");

        VBox periodButtonsCol = new VBox(8, newPeriodField, new HBox(8, addPeriodBtn, removePeriodBtn));
        HBox periodMgmtBox = new HBox(12, periodListView, periodButtonsCol);
        periodMgmtBox.setAlignment(Pos.CENTER_LEFT);

        Runnable reloadSessions = () -> {
            List<DatabaseManager.SessionRecord> list =
                    DatabaseManager.getRecentSessionsForDepartment(deptFilter.getValue(), 40);
            ObservableList<SessionTableRow> mapped = FXCollections.observableArrayList();
            for (DatabaseManager.SessionRecord r : list) {
                mapped.add(new SessionTableRow(r));
            }
            sessionRows.setAll(mapped);
        };
        reloadSessions.run();

        deptFilter.setOnAction(e -> reloadSessions.run());
        refreshSessionsBtn.setOnAction(e -> reloadSessions.run());

        forceEndBtn.setOnAction(e -> {
            SessionTableRow sel = sessionTable.getSelectionModel().getSelectedItem();
            if (sel == null) {
                globalStatus.setText("Select a session row first.");
                return;
            }
            if (!"ACTIVE".equalsIgnoreCase(sel.raw.status)) {
                globalStatus.setText("Session #" + sel.raw.classId + " is already " + sel.raw.status + ".");
                return;
            }
            DatabaseManager.SessionReport rep = DatabaseManager.endClassSessionAndSweepAbsent(sel.raw.classId);
            reloadSessions.run();
            globalStatus.setStyle("-fx-text-fill: #059669; -fx-font-weight: bold;");
            globalStatus.setText("Force-ended Session #" + sel.raw.classId + " • Swept " + rep.newlyMarkedAbsent + " absent.");
        });

        voidSessionBtn.setOnAction(e -> {
            SessionTableRow sel = sessionTable.getSelectionModel().getSelectedItem();
            if (sel == null) {
                globalStatus.setText("Select a session row to void/cancel.");
                return;
            }
            if ("CANCELLED".equalsIgnoreCase(sel.raw.status)) {
                globalStatus.setText("Session #" + sel.raw.classId + " is already CANCELLED.");
                return;
            }
            String reason = voidReasonField.getText() == null || voidReasonField.getText().isBlank()
                    ? "Voided by HOD (" + hodActor + ")"
                    : voidReasonField.getText().trim();
            if (DatabaseManager.cancelClassSession(sel.raw.classId, hodActor, reason)) {
                voidReasonField.clear();
                reloadSessions.run();
                globalStatus.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
                globalStatus.setText("Voided Session #" + sel.raw.classId + " across college totals.");
            }
        });

        addPeriodBtn.setOnAction(e -> {
            String label = newPeriodField.getText() == null ? "" : newPeriodField.getText().trim();
            if (label.isEmpty()) {
                globalStatus.setText("Enter a period name first.");
                return;
            }
            if (DatabaseManager.addCollegePeriod(label)) {
                periodListView.setItems(FXCollections.observableArrayList(DatabaseManager.getCollegePeriods()));
                newPeriodField.clear();
                globalStatus.setStyle("-fx-text-fill: #059669; -fx-font-weight: bold;");
                globalStatus.setText("Added shared period: " + label);
            } else {
                globalStatus.setText("Period already exists or invalid.");
            }
        });

        removePeriodBtn.setOnAction(e -> {
            String selPeriod = periodListView.getSelectionModel().getSelectedItem();
            if (selPeriod == null) {
                globalStatus.setText("Select a period from the list to remove.");
                return;
            }
            if (DatabaseManager.removeCollegePeriod(selPeriod)) {
                periodListView.setItems(FXCollections.observableArrayList(DatabaseManager.getCollegePeriods()));
                globalStatus.setStyle("-fx-text-fill: #0f172a; -fx-font-weight: bold;");
                globalStatus.setText("Removed shared period: " + selPeriod);
            } else {
                globalStatus.setText("Cannot remove period (at least one period must remain).");
            }
        });

        VBox sessionsView = new VBox(10, sessionControlBar, sessionTable, periodMgmtTitle, periodMgmtBox);
        sessionsView.getStyleClass().add("card");
        VBox.setVgrow(sessionsView, Priority.ALWAYS);

        // ============================================================
        // VIEW 2: ATTENDANCE OVERRIDE & PASSWORD RESET APPROVALS
        // ============================================================
        Label overrideTitle = new Label("Manual Attendance Status Override");
        overrideTitle.getStyleClass().add("section-title");

        TextField ovClassIdField = new TextField();
        ovClassIdField.setPromptText("Session ID (e.g., 1)");
        ovClassIdField.setPrefWidth(130);

        TextField ovRollField = new TextField();
        ovRollField.setPromptText("Student Roll No (e.g., BCA2026001)");
        ovRollField.setPrefWidth(190);

        ComboBox<String> ovStatusBox = new ComboBox<>(
                FXCollections.observableArrayList("PRESENT", "ON-DUTY", "ABSENT")
        );
        ovStatusBox.setValue("ON-DUTY");

        TextField ovReasonField = new TextField();
        ovReasonField.setPromptText("Mandatory audit reason (e.g., Medical / College event)");
        HBox.setHgrow(ovReasonField, Priority.ALWAYS);

        Button applyOverrideBtn = new Button("Apply Override");
        applyOverrideBtn.getStyleClass().add("btn-primary");

        HBox overrideRow = new HBox(8, ovClassIdField, ovRollField, ovStatusBox, ovReasonField, applyOverrideBtn);
        overrideRow.setAlignment(Pos.CENTER_LEFT);

        applyOverrideBtn.setOnAction(e -> {
            try {
                int cid = Integer.parseInt(ovClassIdField.getText().trim());
                String roll = ovRollField.getText().trim().toUpperCase(Locale.ROOT);
                String st = ovStatusBox.getValue();
                String reason = ovReasonField.getText().trim();

                if (DatabaseManager.overrideAttendanceStatus(cid, roll, st, hodActor, reason)) {
                    ovReasonField.clear();
                    reloadSessions.run();
                    globalStatus.setStyle("-fx-text-fill: #059669; -fx-font-weight: bold;");
                    globalStatus.setText("Override logged: Session #" + cid + " • " + roll + " → " + st);
                } else {
                    globalStatus.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
                    globalStatus.setText("Override failed: ensure Roll No and Reason are filled.");
                }
            } catch (NumberFormatException ex) {
                globalStatus.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
                globalStatus.setText("Enter a valid numeric Session ID.");
            }
        });

        Label resetTitle = new Label("Password Reset Requests");
        resetTitle.getStyleClass().add("section-title");

        TextArea resetListArea = new TextArea();
        resetListArea.setEditable(false);
        resetListArea.setWrapText(true);
        resetListArea.getStyleClass().add("output-area");
        VBox.setVgrow(resetListArea, Priority.ALWAYS);

        TextField reqIdField = new TextField();
        reqIdField.setPromptText("Request ID");
        reqIdField.setPrefWidth(110);

        TextField tempPassField = new TextField("Reset@2026");
        tempPassField.setPromptText("New Temp Password");
        tempPassField.setPrefWidth(160);

        Button approveResetBtn = new Button("Approve Reset");
        approveResetBtn.getStyleClass().add("btn-primary");

        Button refreshResetsBtn = new Button("Refresh Queue");
        refreshResetsBtn.getStyleClass().add("btn-chip");

        Runnable reloadResets = () -> {
            List<DatabaseManager.PasswordResetRequest> reqs = DatabaseManager.getPasswordResetRequests();
            if (reqs.isEmpty()) {
                resetListArea.setText("No password reset requests in queue.");
                return;
            }
            StringBuilder sb = new StringBuilder();
            for (DatabaseManager.PasswordResetRequest r : reqs) {
                sb.append(String.format(
                        Locale.ROOT,
                        "#%d [%s] %s (%s) — %s | Requested: %s\n",
                        r.requestId, r.status, r.accountId, r.role, r.note,
                        DatabaseManager.formatDisplayTimestamp(r.requestedAt)
                ));
            }
            resetListArea.setText(sb.toString().trim());
        };
        reloadResets.run();

        approveResetBtn.setOnAction(e -> {
            try {
                int rid = Integer.parseInt(reqIdField.getText().trim());
                String temp = tempPassField.getText().trim();
                if (DatabaseManager.approvePasswordReset(rid, temp)) {
                    reqIdField.clear();
                    reloadResets.run();
                    globalStatus.setStyle("-fx-text-fill: #059669; -fx-font-weight: bold;");
                    globalStatus.setText("Approved password reset #" + rid + " with salted SHA-256 hash.");
                } else {
                    globalStatus.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
                    globalStatus.setText("Could not approve request #" + rid + " (check ID/account).");
                }
            } catch (NumberFormatException ex) {
                globalStatus.setText("Enter a valid numeric Request ID.");
            }
        });
        refreshResetsBtn.setOnAction(e -> reloadResets.run());

        HBox resetActions = new HBox(8, reqIdField, tempPassField, approveResetBtn, refreshResetsBtn);
        resetActions.setAlignment(Pos.CENTER_LEFT);

        VBox overridesView = new VBox(12, overrideTitle, overrideRow, resetTitle, resetListArea, resetActions);
        overridesView.getStyleClass().add("card");
        VBox.setVgrow(overridesView, Priority.ALWAYS);

        // ============================================================
        // VIEW 3: AUDIT TRAIL INSPECTOR
        // ============================================================
        ComboBox<String> auditDeptFilter = new ComboBox<>(FXCollections.observableArrayList(depts));
        auditDeptFilter.setValue("ALL");

        ComboBox<String> auditTypeFilter = new ComboBox<>(
                FXCollections.observableArrayList("ALL", "OVERRIDE", "SESSION_VOID")
        );
        auditTypeFilter.setValue("ALL");

        Button refreshAuditBtn = new Button("Refresh Audit Log");
        refreshAuditBtn.getStyleClass().add("btn-primary");

        HBox auditFilterBar = new HBox(8, new Label("Dept:"), auditDeptFilter, new Label("Event Type:"), auditTypeFilter, refreshAuditBtn);
        auditFilterBar.setAlignment(Pos.CENTER_LEFT);

        ObservableList<AuditTableRow> auditRows = FXCollections.observableArrayList();
        TableView<AuditTableRow> auditTable = new TableView<>(auditRows);
        auditTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(auditTable, Priority.ALWAYS);

        TableColumn<AuditTableRow, String> aId = new TableColumn<>("Audit");
        aId.setCellValueFactory(c -> c.getValue().auditId);
        aId.setMaxWidth(70);

        TableColumn<AuditTableRow, String> aSes = new TableColumn<>("Session");
        aSes.setCellValueFactory(c -> c.getValue().sessionInfo);

        TableColumn<AuditTableRow, String> aTar = new TableColumn<>("Target / Roll");
        aTar.setCellValueFactory(c -> c.getValue().target);

        TableColumn<AuditTableRow, String> aTrn = new TableColumn<>("Change");
        aTrn.setCellValueFactory(c -> c.getValue().transition);

        TableColumn<AuditTableRow, String> aAct = new TableColumn<>("Actor");
        aAct.setCellValueFactory(c -> c.getValue().actor);

        TableColumn<AuditTableRow, String> aRea = new TableColumn<>("Reason");
        aRea.setCellValueFactory(c -> c.getValue().reason);

        TableColumn<AuditTableRow, String> aTim = new TableColumn<>("Timestamp");
        aTim.setCellValueFactory(c -> c.getValue().timestamp);

        auditTable.getColumns().addAll(aId, aSes, aTar, aTrn, aAct, aRea, aTim);

        Runnable reloadAudit = () -> {
            List<DatabaseManager.AuditRecord> logs = DatabaseManager.getAuditLogs(
                    auditDeptFilter.getValue(),
                    auditTypeFilter.getValue(),
                    60
            );
            ObservableList<AuditTableRow> mapped = FXCollections.observableArrayList();
            for (DatabaseManager.AuditRecord r : logs) {
                mapped.add(new AuditTableRow(r));
            }
            auditRows.setAll(mapped);
        };
        reloadAudit.run();

        auditDeptFilter.setOnAction(e -> reloadAudit.run());
        auditTypeFilter.setOnAction(e -> reloadAudit.run());
        refreshAuditBtn.setOnAction(e -> reloadAudit.run());

        VBox auditView = new VBox(10, auditFilterBar, auditTable);
        auditView.getStyleClass().add("card");
        VBox.setVgrow(auditView, Priority.ALWAYS);

        // ============================================================
        // VIEW 4: ADD TEACHER / HOD / STUDENT ACCOUNTS
        // ============================================================
        Label addUserTitle = new Label("Add Teacher, HOD, or Student");
        addUserTitle.getStyleClass().add("section-title");

        ComboBox<String> roleTypeCombo = new ComboBox<>(
                FXCollections.observableArrayList("TEACHER", "HOD", "STUDENT")
        );
        roleTypeCombo.setValue("TEACHER");

        TextField userIdField = new TextField();
        userIdField.setPromptText("ID / Roll No (e.g., TCH005, HOD_CS, BCA2026010)");
        userIdField.getStyleClass().add("text-field");

        TextField fullNameField = new TextField();
        fullNameField.setPromptText("Full Name");
        fullNameField.getStyleClass().add("text-field");

        ComboBox<String> userDeptCombo = new ComboBox<>(
                FXCollections.observableArrayList("BCA", "BBA", "EC", "ALL")
        );
        userDeptCombo.setValue("BCA");

        TextField sectionField = new TextField();
        sectionField.setPromptText("Section (for Student, e.g., BCA-2026-A)");
        sectionField.getStyleClass().add("text-field");
        sectionField.setDisable(true);

        PasswordField initPassField = new PasswordField();
        initPassField.setPromptText("Initial Password (min 4 chars)");
        initPassField.getStyleClass().add("password-field");

        roleTypeCombo.setOnAction(ev -> {
            boolean isStudent = "STUDENT".equals(roleTypeCombo.getValue());
            sectionField.setDisable(!isStudent);
            if (!isStudent) {
                sectionField.clear();
            }
        });

        Button createUserBtn = new Button("Create Account");
        createUserBtn.getStyleClass().add("btn-primary");

        createUserBtn.setOnAction(ev -> {
            String role = roleTypeCombo.getValue();
            String id = userIdField.getText().trim();
            String name = fullNameField.getText().trim();
            String dept = userDeptCombo.getValue();
            String sec = sectionField.getText().trim();
            String pass = initPassField.getText();

            boolean ok = switch (role) {
                case "TEACHER" -> DatabaseManager.addTeacherAccount(id, name, dept, pass);
                case "HOD" -> DatabaseManager.addHodAccount(id, name, dept, pass);
                case "STUDENT" -> DatabaseManager.addStudentAccount(id, name, dept, sec, pass);
                default -> false;
            };

            if (ok) {
                userIdField.clear();
                fullNameField.clear();
                sectionField.clear();
                initPassField.clear();
                globalStatus.setStyle("-fx-text-fill: #059669; -fx-font-weight: bold;");
                globalStatus.setText("Saved " + role + " account (" + id.toUpperCase(Locale.ROOT) + ").");
            } else {
                globalStatus.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
                globalStatus.setText("Check all required fields (password must be at least 4 characters).");
            }
        });

        VBox addUserCard = new VBox(
                10,
                addUserTitle,
                new HBox(8, new Label("Role:"), roleTypeCombo, new Label("Dept:"), userDeptCombo),
                userIdField,
                fullNameField,
                sectionField,
                initPassField,
                createUserBtn
        );
        addUserCard.getStyleClass().add("card");

        // ============================================================
        // VIEW 0: HOD / ADMIN APP LAUNCHER GRID (Default Entry Screen)
        // ============================================================
        Label launcherHeading = new Label("HOD & Admin Apps");
        launcherHeading.getStyleClass().add("section-title");

        Label launcherSub = new Label("Choose a management module to inspect sessions, apply overrides, or review audit logs.");
        launcherSub.getStyleClass().add("muted-label");

        GridPane appGrid = new GridPane();
        appGrid.setHgap(16);
        appGrid.setVgap(16);

        ColumnConstraints col1 = new ColumnConstraints();
        col1.setPercentWidth(50);
        ColumnConstraints col2 = new ColumnConstraints();
        col2.setPercentWidth(50);
        appGrid.getColumnConstraints().addAll(col1, col2);

        StackPane viewContainer = new StackPane();
        VBox.setVgrow(viewContainer, Priority.ALWAYS);

        VBox launcherView = new VBox(16, launcherHeading, launcherSub, appGrid);
        launcherView.setPadding(new Insets(8, 0, 0, 0));

        Runnable showLauncher = () -> {
            backToAppsBtn.setVisible(false);
            backToAppsBtn.setManaged(false);
            viewContainer.getChildren().setAll(launcherView);
        };

        java.util.function.Consumer<VBox> openModule = targetView -> {
            backToAppsBtn.setVisible(true);
            backToAppsBtn.setManaged(true);
            viewContainer.getChildren().setAll(targetView);
        };

        VBox tileSessions = buildAppTile(
                "Sessions & Periods",
                "Monitor cross-department sessions, force-end or void classes, and manage shared periods.",
                "Open Sessions",
                true,
                () -> {
                    reloadSessions.run();
                    openModule.accept(sessionsView);
                }
        );

        VBox tileOverrides = buildAppTile(
                "Overrides & Resets",
                "Apply manual attendance status overrides with audit reasons and approve reset requests.",
                "Open Overrides",
                false,
                () -> {
                    reloadResets.run();
                    openModule.accept(overridesView);
                }
        );

        VBox tileAudit = buildAppTile(
                "Audit Trail",
                "Inspect immutable records of attendance overrides and voided class sessions.",
                "View Audit Log",
                false,
                () -> {
                    reloadAudit.run();
                    openModule.accept(auditView);
                }
        );

        VBox tileFacultyHome = buildAppTile(
                "BCA Faculty Workspace",
                "Open the BCA faculty portal to launch live QR sessions or inspect student standings.",
                "Open Faculty Portal",
                false,
                () -> {
                    try {
                        Stage fStage = new Stage();
                        FacultyHomeWindow.openForTeacher(
                                fStage,
                                new DatabaseManager.TeacherInfo("TCH001", "Faculty Instructor", "BCA")
                        );
                    } catch (Exception ex) {
                        globalStatus.setText("Could not open faculty workspace: " + ex.getMessage());
                    }
                }
        );

        VBox tileAccounts = buildAppTile(
                "Add Accounts",
                "Create or update teacher, HOD, and student accounts.",
                "Open Accounts",
                false,
                () -> openModule.accept(addUserCard)
        );

        appGrid.add(tileSessions, 0, 0);
        appGrid.add(tileOverrides, 1, 0);
        appGrid.add(tileAudit, 0, 1);
        appGrid.add(tileFacultyHome, 1, 1);
        appGrid.add(tileAccounts, 0, 2);

        backToAppsBtn.setOnAction(e -> showLauncher.run());
        showLauncher.run();

        VBox body = new VBox(10, viewContainer, globalStatus);
        body.setPadding(new Insets(14, 22, 18, 22));
        VBox.setVgrow(body, Priority.ALWAYS);

        VBox shell = new VBox(topBar, body);
        shell.getStyleClass().add("root-bg");

        Scene scene = new Scene(shell, 960, 720);
        URL cssUrl = HodAdminWindow.class.getResource("/styles/app.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }

        stage.setScene(scene);
        stage.setMinWidth(760);
        stage.setMinHeight(560);
        stage.centerOnScreen();
        stage.show();
    }

    private static VBox buildAppTile(String heading, String description, String actionText, boolean primary, Runnable onClick) {
        Label titleLbl = new Label(heading);
        titleLbl.getStyleClass().add("section-title");

        Label descLbl = new Label(description);
        descLbl.getStyleClass().add("muted-label");
        descLbl.setWrapText(true);
        descLbl.setMinHeight(42);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Button actionBtn = new Button(actionText);
        actionBtn.getStyleClass().add(primary ? "btn-primary" : "btn-secondary");
        actionBtn.setMaxWidth(Double.MAX_VALUE);
        actionBtn.setOnAction(e -> onClick.run());

        VBox tile = new VBox(10, titleLbl, descLbl, spacer, actionBtn);
        tile.getStyleClass().add("card");
        tile.setPadding(new Insets(18));
        tile.setPrefHeight(165);
        tile.setMaxWidth(Double.MAX_VALUE);
        tile.setOnMouseClicked(e -> onClick.run());
        return tile;
    }
}
