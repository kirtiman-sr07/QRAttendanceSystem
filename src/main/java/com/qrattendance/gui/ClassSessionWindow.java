package com.qrattendance.gui;

import com.qrattendance.analytics.ClassAnalyticsAssistant;
import com.qrattendance.db.DatabaseManager;
import com.qrattendance.security.QRCodeGenerator;
import com.qrattendance.server.WebServer;
import com.qrattendance.util.AppConfig;
import com.qrattendance.util.TeacherPreferenceCache;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.FileInputStream;
import java.io.IOException;
import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class ClassSessionWindow extends Application {

    // Shared by all ClassSessionWindow instances so the JVM shutdown hook is only added once.
    private static boolean shutdownHookRegistered = false;

    private final DatabaseManager.TeacherInfo authenticatedTeacher;
    private final String lockedDepartment;
    private Timeline qrTimeline;
    private int activeSessionId = -1;

    public ClassSessionWindow() {
        this(new DatabaseManager.TeacherInfo("TCH001", "Faculty Instructor", "BCA"));
    }

    public ClassSessionWindow(DatabaseManager.TeacherInfo authenticatedTeacher) {
        this.authenticatedTeacher = (authenticatedTeacher != null)
                ? authenticatedTeacher
                : new DatabaseManager.TeacherInfo("TCH001", "Faculty Instructor", "BCA");
        this.lockedDepartment = (this.authenticatedTeacher.department != null && !this.authenticatedTeacher.department.isBlank())
                ? this.authenticatedTeacher.department.trim().toUpperCase(Locale.ROOT)
                : "BCA";
    }

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("QRAttendance — " + lockedDepartment + " Session Workspace");

        // Register a JVM shutdown hook once so even abrupt window closes clean up the QR PNG
        synchronized (ClassSessionWindow.class) {
            if (!shutdownHookRegistered) {
                Runtime.getRuntime().addShutdownHook(new Thread(AppConfig::cleanupTempQrFiles));
                shutdownHookRegistered = true;
            }
        }

        DatabaseManager.initializeDatabase();
        WebServer.startServer();

        final String tid = authenticatedTeacher.teacherId;

        // --- Top App Bar ---
        Button backHomeBtn = new Button("← Home");
        backHomeBtn.getStyleClass().add("btn-secondary");

        Label brandTitle = new Label(lockedDepartment + " Live Classroom");
        brandTitle.getStyleClass().add("app-title");

        Label brandSub = new Label(authenticatedTeacher.name + " (" + tid + ") • Dept: " + lockedDepartment);
        brandSub.getStyleClass().add("app-subtitle");

        VBox brandBox = new VBox(2, brandTitle, brandSub);

        Button copyUrlBtn = new Button("Copy Student URL");
        copyUrlBtn.getStyleClass().add("btn-secondary");

        Button hodBtn = new Button("HOD / Admin");
        hodBtn.getStyleClass().add("btn-secondary");
        hodBtn.setOnAction(e -> HodAdminWindow.openLoginWindow());

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);

        HBox topBar = new HBox(10, backHomeBtn, brandBox, topSpacer, copyUrlBtn, hodBtn);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.getStyleClass().add("topbar");

        // --- App-Style Full-Screen View Switcher ---
        ToggleGroup navGroup = new ToggleGroup();
        ToggleButton tabLiveQr = new ToggleButton("Live QR");
        ToggleButton tabReportHistory = new ToggleButton("Report & History");
        ToggleButton tabAnalytics = new ToggleButton("Analytics");

        for (ToggleButton tb : List.of(tabLiveQr, tabReportHistory, tabAnalytics)) {
            tb.setToggleGroup(navGroup);
            tb.getStyleClass().add("btn-chip");
        }
        tabLiveQr.setSelected(true);

        HBox viewNavBar = new HBox(8, tabLiveQr, tabReportHistory, tabAnalytics);
        viewNavBar.setPadding(new Insets(12, 22, 0, 22));
        viewNavBar.setAlignment(Pos.CENTER_LEFT);

        Label statusLabel = new Label("Select period, duration, section, and subject to start a session.");
        statusLabel.getStyleClass().add("muted-label");

        // ============================================================
        // VIEW 1: LIVE QR SESSION (Full Screen)
        // ============================================================
        Label deptBadge = new Label("Department: " + lockedDepartment + " (Locked)");
        deptBadge.getStyleClass().add("muted-label");
        deptBadge.setStyle("-fx-font-weight: bold;");

        String defaultSection = TeacherPreferenceCache.getLastSection(tid, lockedDepartment + "-2026-A");
        ComboBox<String> sectionCombo = new ComboBox<>(
                FXCollections.observableArrayList(DatabaseManager.getClassSectionsForDepartment(lockedDepartment))
        );
        sectionCombo.setEditable(true);
        sectionCombo.setValue(defaultSection);
        HBox.setHgrow(sectionCombo, Priority.ALWAYS);

        // Period Selector + Shared College Periods (+ / -)
        ComboBox<String> periodCombo = new ComboBox<>(
                FXCollections.observableArrayList(DatabaseManager.getCollegePeriods())
        );
        String cachedPeriod = TeacherPreferenceCache.getLastPeriod(tid, "Period 1");
        periodCombo.setValue(periodCombo.getItems().contains(cachedPeriod) ? cachedPeriod : periodCombo.getItems().get(0));

        Button addPeriodBtn = new Button("+ Period");
        addPeriodBtn.getStyleClass().add("btn-chip");

        Button removePeriodBtn = new Button("- Period");
        removePeriodBtn.getStyleClass().add("btn-chip");

        HBox periodRow = new HBox(8, new Label("Period:"), periodCombo, addPeriodBtn, removePeriodBtn);
        periodRow.setAlignment(Pos.CENTER_LEFT);

        // Lecture Duration Selector (45m / 50m / 60m / Custom) - separate from live QR window
        int cachedDuration = TeacherPreferenceCache.getLastDurationMins(tid, 50);
        ComboBox<Integer> durationCombo = new ComboBox<>(FXCollections.observableArrayList(45, 50, 60));
        durationCombo.setEditable(true);
        durationCombo.setValue(cachedDuration);
        durationCombo.setPrefWidth(95);

        HBox durationRow = new HBox(8, new Label("Lecture Duration (mins):"), durationCombo);
        durationRow.setAlignment(Pos.CENTER_LEFT);

        // Subject with local teacher cache suggestions (never caches secret code word)
        ComboBox<String> subjectCombo = new ComboBox<>(
                FXCollections.observableArrayList(TeacherPreferenceCache.getSavedSubjects(tid))
        );
        subjectCombo.setEditable(true);
        subjectCombo.setPromptText("Subject Code (e.g., JAVA_101)");
        String cachedSubject = TeacherPreferenceCache.getLastSubject(tid, "");
        if (!cachedSubject.isBlank()) {
            subjectCombo.setValue(cachedSubject);
        }
        HBox.setHgrow(subjectCombo, Priority.ALWAYS);

        PasswordField secretPasswordField = new PasswordField();
        secretPasswordField.setPromptText("Secret Code Word (not cached)");
        secretPasswordField.getStyleClass().add("password-field");

        TextField secretPlainField = new TextField();
        secretPlainField.setPromptText("Secret Code Word (not cached)");
        secretPlainField.getStyleClass().add("text-field");
        secretPlainField.setManaged(false);
        secretPlainField.setVisible(false);

        secretPasswordField.textProperty().bindBidirectional(secretPlainField.textProperty());

        ToggleButton eyeToggle = new ToggleButton("Show");
        eyeToggle.getStyleClass().add("btn-secondary");
        eyeToggle.setFocusTraversable(false);
        eyeToggle.setOnAction(e -> {
            boolean show = eyeToggle.isSelected();
            eyeToggle.setText(show ? "Hide" : "Show");
            secretPlainField.setVisible(show);
            secretPlainField.setManaged(show);
            secretPasswordField.setVisible(!show);
            secretPasswordField.setManaged(!show);
        });

        StackPane secretStack = new StackPane(secretPasswordField, secretPlainField);
        HBox.setHgrow(secretStack, Priority.ALWAYS);
        HBox secretRow = new HBox(8, secretStack, eyeToggle);
        secretRow.setAlignment(Pos.CENTER_LEFT);

        Button startButton = new Button("Start Class & Auto-Refresh QR");
        startButton.getStyleClass().add("btn-primary");

        Button endButton = new Button("End Class & Finalize");
        endButton.getStyleClass().add("btn-secondary");
        endButton.setDisable(true);

        Button voidActiveBtn = new Button("Void / Cancel (-)");
        voidActiveBtn.getStyleClass().add("btn-secondary");
        voidActiveBtn.setDisable(true);

        HBox actionRow = new HBox(10, startButton, endButton, voidActiveBtn);
        actionRow.setAlignment(Pos.CENTER_LEFT);

        ImageView qrImageView = new ImageView();
        qrImageView.setFitWidth(210);
        qrImageView.setFitHeight(210);
        qrImageView.setPreserveRatio(true);

        VBox qrFrame = new VBox(qrImageView);
        qrFrame.setAlignment(Pos.CENTER);
        qrFrame.getStyleClass().add("qr-frame");
        VBox.setVgrow(qrFrame, Priority.ALWAYS);

        VBox liveQrView = new VBox(
                10,
                deptBadge,
                sectionCombo,
                periodRow,
                durationRow,
                subjectCombo,
                secretRow,
                actionRow,
                statusLabel,
                qrFrame
        );
        liveQrView.getStyleClass().add("card");
        VBox.setVgrow(liveQrView, Priority.ALWAYS);

        // ============================================================
        // VIEW 2: SESSION REPORT & HISTORY + CANCEL/VOID (-) (Full Screen)
        // ============================================================
        Label reportTitle = new Label("End-of-Session Attendance Report");
        reportTitle.getStyleClass().add("section-title");

        Button copyReportBtn = new Button("Copy Report");
        copyReportBtn.getStyleClass().add("btn-secondary");

        Region reportSpacer = new Region();
        HBox.setHgrow(reportSpacer, Priority.ALWAYS);
        HBox reportHeader = new HBox(8, reportTitle, reportSpacer, copyReportBtn);
        reportHeader.setAlignment(Pos.CENTER_LEFT);

        TextArea sessionReportArea = new TextArea();
        sessionReportArea.setEditable(false);
        sessionReportArea.setWrapText(true);
        sessionReportArea.setPrefRowCount(7);
        sessionReportArea.getStyleClass().add("output-area");

        Label historyTitle = new Label(lockedDepartment + " Session History & Cancel/Void (-)");
        historyTitle.getStyleClass().add("section-title");

        ComboBox<DatabaseManager.SessionRecord> sessionSelector = new ComboBox<>();
        HBox.setHgrow(sessionSelector, Priority.ALWAYS);

        Button voidSelectedBtn = new Button("Void Selected (-)");
        voidSelectedBtn.getStyleClass().add("btn-secondary");

        Button refreshHistoryBtn = new Button("Refresh History");
        refreshHistoryBtn.getStyleClass().add("btn-chip");

        HBox voidControls = new HBox(8, sessionSelector, voidSelectedBtn, refreshHistoryBtn);
        voidControls.setAlignment(Pos.CENTER_LEFT);

        TextArea sessionHistoryArea = new TextArea();
        sessionHistoryArea.setEditable(false);
        sessionHistoryArea.setWrapText(true);
        sessionHistoryArea.getStyleClass().add("output-area");
        VBox.setVgrow(sessionHistoryArea, Priority.ALWAYS);

        Runnable reloadSessionHistory = () -> {
            sessionHistoryArea.setText(DatabaseManager.getSessionHistorySummaryForDepartment(lockedDepartment));
            List<DatabaseManager.SessionRecord> recent = DatabaseManager.getRecentSessionsForDepartment(lockedDepartment, 20);
            sessionSelector.setItems(FXCollections.observableArrayList(recent));
            if (!recent.isEmpty()) {
                sessionSelector.setValue(recent.get(0));
            }
        };
        reloadSessionHistory.run();

        VBox reportHistoryView = new VBox(
                10,
                reportHeader,
                sessionReportArea,
                historyTitle,
                voidControls,
                sessionHistoryArea
        );
        reportHistoryView.getStyleClass().add("card");
        VBox.setVgrow(reportHistoryView, Priority.ALWAYS);

        // ============================================================
        // VIEW 3: SMART CLASS ANALYTICS (Full Screen)
        // ============================================================
        Label aiTitle = new Label("Smart Class Analytics (" + lockedDepartment + ")");
        aiTitle.getStyleClass().add("section-title");

        TextField queryField = new TextField();
        queryField.setPromptText("Ask e.g. 'Eligibility compliance summary' or 'Summarize today's turnout'");
        queryField.getStyleClass().add("text-field");
        HBox.setHgrow(queryField, Priority.ALWAYS);

        Button askButton = new Button("Ask");
        askButton.getStyleClass().add("btn-primary");

        HBox queryRow = new HBox(8, queryField, askButton);
        queryRow.setAlignment(Pos.CENTER_LEFT);

        Button turnoutBtn = new Button("Today's Turnout");
        turnoutBtn.getStyleClass().add("btn-chip");
        Button eligibilityBtn = new Button("Eligibility Summary");
        eligibilityBtn.getStyleClass().add("btn-chip");
        Button defaultersBtn = new Button("Below 75%");
        defaultersBtn.getStyleClass().add("btn-chip");
        Button subjectBtn = new Button("Subject Breakdown");
        subjectBtn.getStyleClass().add("btn-chip");

        HBox quickRow = new HBox(8, turnoutBtn, eligibilityBtn, defaultersBtn, subjectBtn);
        quickRow.setAlignment(Pos.CENTER_LEFT);

        TextArea aiOutputArea = new TextArea();
        aiOutputArea.setEditable(false);
        aiOutputArea.setWrapText(true);
        aiOutputArea.getStyleClass().add("output-area");
        VBox.setVgrow(aiOutputArea, Priority.ALWAYS);

        Runnable runAnalytics = () -> aiOutputArea.setText(ClassAnalyticsAssistant.answerQuery(queryField.getText()));
        askButton.setOnAction(e -> runAnalytics.run());
        queryField.setOnAction(e -> runAnalytics.run());
        turnoutBtn.setOnAction(e -> { queryField.setText("Summarize today's attendance turnout"); runAnalytics.run(); });
        eligibilityBtn.setOnAction(e -> { queryField.setText("Eligibility compliance summary"); runAnalytics.run(); });
        defaultersBtn.setOnAction(e -> { queryField.setText("Which students have below 75% attendance?"); runAnalytics.run(); });
        subjectBtn.setOnAction(e -> { queryField.setText("Subject breakdown"); runAnalytics.run(); });

        VBox analyticsView = new VBox(12, aiTitle, queryRow, quickRow, aiOutputArea);
        analyticsView.getStyleClass().add("card");
        VBox.setVgrow(analyticsView, Priority.ALWAYS);

        // --- View Switching ---
        StackPane activeViewContainer = new StackPane(liveQrView);
        VBox.setVgrow(activeViewContainer, Priority.ALWAYS);

        tabLiveQr.setOnAction(e -> {
            tabLiveQr.setSelected(true);
            activeViewContainer.getChildren().setAll(liveQrView);
        });
        tabReportHistory.setOnAction(e -> {
            tabReportHistory.setSelected(true);
            reloadSessionHistory.run();
            activeViewContainer.getChildren().setAll(reportHistoryView);
        });
        tabAnalytics.setOnAction(e -> {
            tabAnalytics.setSelected(true);
            activeViewContainer.getChildren().setAll(analyticsView);
        });

        // --- Period + / - Handlers ---
        addPeriodBtn.setOnAction(e -> {
            TextInputDialog dialog = new TextInputDialog("Period 6");
            dialog.setTitle("Add College Period");
            dialog.setHeaderText("Add a shared period for all faculty (e.g., Period 6, Extra Lab)");
            dialog.setContentText("Period label:");
            Optional<String> res = dialog.showAndWait();
            if (res.isPresent() && DatabaseManager.addCollegePeriod(res.get())) {
                List<String> updated = DatabaseManager.getCollegePeriods();
                periodCombo.setItems(FXCollections.observableArrayList(updated));
                periodCombo.setValue(res.get().trim());
                statusLabel.setStyle("-fx-text-fill: #059669; -fx-font-weight: bold;");
                statusLabel.setText("Added shared period: " + res.get().trim());
            }
        });

        removePeriodBtn.setOnAction(e -> {
            String selectedPeriod = periodCombo.getValue();
            if (selectedPeriod != null && DatabaseManager.removeCollegePeriod(selectedPeriod)) {
                List<String> updated = DatabaseManager.getCollegePeriods();
                periodCombo.setItems(FXCollections.observableArrayList(updated));
                periodCombo.setValue(updated.get(0));
                statusLabel.setStyle("-fx-text-fill: #0f172a; -fx-font-weight: bold;");
                statusLabel.setText("Removed period: " + selectedPeriod);
            } else {
                statusLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
                statusLabel.setText("Cannot remove period (at least one period must remain).");
            }
        });

        // --- Start Live Session & 15s QR Rotation ---
        startButton.setOnAction(e -> {
            String subject = subjectCombo.getEditor().getText() != null
                    ? subjectCombo.getEditor().getText().trim()
                    : "";
            if (subject.isEmpty() && subjectCombo.getValue() != null) {
                subject = subjectCombo.getValue().trim();
            }
            String secretWord = secretPasswordField.getText().trim();

            if (subject.isEmpty() || secretWord.isEmpty()) {
                statusLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
                statusLabel.setText("Please enter both a Subject Code and a Secret Code Word.");
                return;
            }

            String rawSec = sectionCombo.getEditor().getText() != null
                    ? sectionCombo.getEditor().getText().trim()
                    : "";
            if (rawSec.isEmpty() && sectionCombo.getValue() != null) {
                rawSec = sectionCombo.getValue().trim();
            }
            final String chosenSection = rawSec.isEmpty()
                    ? lockedDepartment + "-2026-A"
                    : rawSec.toUpperCase(Locale.ROOT);

            final String chosenPeriod = periodCombo.getValue() != null ? periodCombo.getValue() : "Period 1";

            int parsedDuration = 50;
            Object durVal = durationCombo.getValue();
            String durText = durationCombo.getEditor() != null && !durationCombo.getEditor().getText().isBlank()
                    ? durationCombo.getEditor().getText().trim()
                    : (durVal != null ? durVal.toString().trim() : "50");
            try {
                int v = Integer.parseInt(durText);
                if (v > 0 && v <= 240) {
                    parsedDuration = v;
                }
            } catch (NumberFormatException ignored) {}
            final int chosenDuration = parsedDuration;

            // Save non-sensitive preferences locally per teacher (never secret word/password)
            TeacherPreferenceCache.setLastSection(tid, chosenSection);
            TeacherPreferenceCache.setLastSubject(tid, subject);
            TeacherPreferenceCache.setLastPeriod(tid, chosenPeriod);
            TeacherPreferenceCache.setLastDurationMins(tid, chosenDuration);
            subjectCombo.setItems(FXCollections.observableArrayList(TeacherPreferenceCache.getSavedSubjects(tid)));

            if (eyeToggle.isSelected()) {
                eyeToggle.fire();
            }

            final int sessionId = DatabaseManager.createClassSession(
                    subject,
                    authenticatedTeacher.name,
                    lockedDepartment,
                    chosenSection,
                    chosenPeriod,
                    chosenDuration,
                    DatabaseManager.nowTimestamp()
            );
            activeSessionId = sessionId;
            WebServer.setSessionCredentials(sessionId, subject, secretWord);

            endButton.setDisable(false);
            voidActiveBtn.setDisable(false);
            sessionReportArea.clear();

            if (qrTimeline != null) {
                qrTimeline.stop();
            }

            final String finalSubject = subject;
            Runnable generateAndDisplayQR = () -> {
                String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                String payload = finalSubject + "_" + secretWord + "_" + stamp.replace(' ', '_').replace(':', '-');
                String outputPath = AppConfig.getQrTempFilePath().toString();

                QRCodeGenerator.generateQRCode(payload, 300, 300, outputPath);

                try (FileInputStream fis = new FileInputStream(outputPath)) {
                    qrImageView.setImage(new Image(fis));
                    statusLabel.setStyle("-fx-text-fill: #059669; -fx-font-weight: bold;");
                    statusLabel.setText("Session #" + sessionId + " • " + lockedDepartment + "/" + chosenSection
                            + " • " + chosenPeriod + " (" + chosenDuration + "m) • " + finalSubject + " • Updated " + stamp);
                } catch (IOException ex) {
                    statusLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
                    statusLabel.setText("Error loading QR image: " + ex.getMessage());
                }
            };

            generateAndDisplayQR.run();
            qrTimeline = new Timeline(new KeyFrame(Duration.seconds(15), event -> generateAndDisplayQR.run()));
            qrTimeline.setCycleCount(Timeline.INDEFINITE);
            qrTimeline.play();

            reloadSessionHistory.run();
        });

        // --- End Session & Sweep Absent ---
        endButton.setOnAction(e -> {
            if (activeSessionId <= 0) {
                return;
            }
            if (qrTimeline != null) {
                qrTimeline.stop();
            }
            WebServer.endSession();
            qrImageView.setImage(null);
            AppConfig.cleanupTempQrFiles();
            endButton.setDisable(true);
            voidActiveBtn.setDisable(true);

            int closingId = activeSessionId;
            activeSessionId = -1;

            DatabaseManager.SessionReport report = DatabaseManager.endClassSessionAndSweepAbsent(closingId);
            sessionReportArea.setText(report.formatSummary());
            reloadSessionHistory.run();

            statusLabel.setStyle("-fx-text-fill: #0f172a; -fx-font-weight: bold;");
            statusLabel.setText("Session #" + closingId + " ended • Marked " + report.newlyMarkedAbsent + " absent.");

            tabReportHistory.setSelected(true);
            activeViewContainer.getChildren().setAll(reportHistoryView);
        });

        // --- Void / Cancel (-) Active Session ---
        voidActiveBtn.setOnAction(e -> {
            if (activeSessionId <= 0) {
                return;
            }
            int voidId = activeSessionId;
            if (qrTimeline != null) {
                qrTimeline.stop();
            }
            WebServer.endSession();
            qrImageView.setImage(null);
            AppConfig.cleanupTempQrFiles();
            endButton.setDisable(true);
            voidActiveBtn.setDisable(true);
            activeSessionId = -1;

            DatabaseManager.cancelClassSession(voidId, tid, "Cancelled from active session screen");
            reloadSessionHistory.run();
            statusLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
            statusLabel.setText("Session #" + voidId + " cancelled/voided (excluded from attendance totals).");
        });

        // --- Void / Cancel (-) Selected Session from History ---
        voidSelectedBtn.setOnAction(e -> {
            DatabaseManager.SessionRecord sel = sessionSelector.getValue();
            if (sel == null) {
                return;
            }
            if ("CANCELLED".equalsIgnoreCase(sel.status)) {
                statusLabel.setText("Session #" + sel.classId + " is already CANCELLED.");
                return;
            }
            if (sel.classId == activeSessionId) {
                voidActiveBtn.fire();
                return;
            }
            if (DatabaseManager.cancelClassSession(sel.classId, tid, "Voided from session history")) {
                reloadSessionHistory.run();
                statusLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
                statusLabel.setText("Voided Session #" + sel.classId + " — excluded from attendance calculations.");
            }
        });

        copyReportBtn.setOnAction(e -> {
            String text = sessionReportArea.getText();
            if (text != null && !text.isBlank()) {
                ClipboardContent content = new ClipboardContent();
                content.putString(text);
                Clipboard.getSystemClipboard().setContent(content);
                statusLabel.setText("Session report copied to clipboard.");
            }
        });

        copyUrlBtn.setOnAction(e -> {
            String studentUrl = "http://localhost:" + AppConfig.getServerPort() + "/login";
            ClipboardContent content = new ClipboardContent();
            content.putString(studentUrl);
            Clipboard.getSystemClipboard().setContent(content);
            statusLabel.setText("Copied " + studentUrl);
        });

        backHomeBtn.setOnAction(e -> {
            if (qrTimeline != null) {
                qrTimeline.stop();
            }
            if (activeSessionId > 0) {
                WebServer.endSession();
                activeSessionId = -1;
            }
            try {
                Stage homeStage = new Stage();
                FacultyHomeWindow.openForTeacher(homeStage, authenticatedTeacher);
                primaryStage.close();
            } catch (Exception ex) {
                statusLabel.setText("Could not return home: " + ex.getMessage());
            }
        });

        VBox contentArea = new VBox(12, viewNavBar, activeViewContainer);
        contentArea.setPadding(new Insets(0, 22, 22, 22));
        VBox.setVgrow(contentArea, Priority.ALWAYS);

        VBox shell = new VBox(topBar, contentArea);
        shell.getStyleClass().add("root-bg");

        Scene scene = new Scene(shell, 780, 740);
        URL cssUrl = getClass().getResource("/styles/app.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }

        primaryStage.setScene(scene);
        primaryStage.setMinWidth(600);
        primaryStage.setMinHeight(560);
        primaryStage.centerOnScreen();
        primaryStage.show();
    }

    @Override
    public void stop() {
        if (qrTimeline != null) {
            qrTimeline.stop();
        }
        WebServer.stopServer();
        AppConfig.cleanupTempQrFiles();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
