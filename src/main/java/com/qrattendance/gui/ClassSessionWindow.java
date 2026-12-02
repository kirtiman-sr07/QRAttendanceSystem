package com.qrattendance.gui;

import com.qrattendance.analytics.ClassAnalyticsAssistant;
import com.qrattendance.db.DatabaseManager;
import com.qrattendance.security.QRCodeGenerator;
import com.qrattendance.server.WebServer;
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
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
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

public class ClassSessionWindow extends Application {

    private final DatabaseManager.TeacherInfo authenticatedTeacher;
    private Timeline qrTimeline;
    private int timeLeft = 15;
    private int activeSessionId = -1;

    public ClassSessionWindow() {
        this(new DatabaseManager.TeacherInfo("TCH001", "Faculty Instructor", "BCA"));
    }

    public ClassSessionWindow(DatabaseManager.TeacherInfo authenticatedTeacher) {
        this.authenticatedTeacher = (authenticatedTeacher != null)
                ? authenticatedTeacher
                : new DatabaseManager.TeacherInfo("TCH001", "Faculty Instructor", "BCA");
    }

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("QRAttendance — Classroom & Admin Workspace");

        DatabaseManager.initializeDatabase();
        WebServer.startServer();

        // --- Top Role & Portal Bar ---
        Button backBtn = new Button("← Back");
        backBtn.getStyleClass().add("btn-secondary");

        Label brandTitle = new Label("QRAttendance");
        brandTitle.getStyleClass().add("app-title");

        Label brandSub = new Label("Teacher: " + authenticatedTeacher.name
                + " (" + authenticatedTeacher.teacherId + " • " + authenticatedTeacher.department + ")  •  Port 8080 Active");
        brandSub.getStyleClass().add("app-subtitle");

        VBox brandBox = new VBox(2, brandTitle, brandSub);

        Button studentUrlBtn = new Button("Copy Student URL");
        studentUrlBtn.getStyleClass().add("btn-secondary");

        Button hodAdminButton = new Button("HOD / Admin");
        hodAdminButton.getStyleClass().add("btn-secondary");
        hodAdminButton.setOnAction(e -> HodAdminWindow.openLoginWindow());

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);

        HBox topBar = new HBox(12, backBtn, brandBox, topSpacer, studentUrlBtn, hodAdminButton);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.getStyleClass().add("topbar");

        // --- Card 1: Live Class Session & Dynamic QR ---
        Label sessionTitle = new Label("Live Class Session");
        sessionTitle.getStyleClass().add("section-title");

        Label sessionHint = new Label("Start a lecture to generate a rotating 15-second anti-proxy QR code.");
        sessionHint.getStyleClass().add("muted-label");

        List<String> deptList = DatabaseManager.getAllDepartments();
        ComboBox<String> deptCombo = new ComboBox<>(FXCollections.observableArrayList(deptList));
        String defaultDept = (authenticatedTeacher.department != null && !authenticatedTeacher.department.isBlank())
                ? authenticatedTeacher.department.trim().toUpperCase(Locale.ROOT)
                : "BCA";
        if (!deptCombo.getItems().contains(defaultDept)) {
            deptCombo.getItems().add(defaultDept);
        }
        deptCombo.setValue(defaultDept);

        TextField sectionField = new TextField(defaultDept + "-2026-A");
        sectionField.setPromptText("Class / Section (e.g., BCA-2026-A)");
        sectionField.getStyleClass().add("text-field");
        HBox.setHgrow(sectionField, Priority.ALWAYS);

        deptCombo.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && (sectionField.getText().trim().isEmpty()
                    || (oldVal != null && sectionField.getText().trim().equalsIgnoreCase(oldVal + "-2026-A")))) {
                sectionField.setText(newVal + "-2026-A");
            }
        });

        HBox scopeRow = new HBox(8, deptCombo, sectionField);
        scopeRow.setAlignment(Pos.CENTER_LEFT);

        TextField subjectField = new TextField();
        subjectField.setPromptText("Subject Code (e.g., JAVA_101)");
        subjectField.getStyleClass().add("text-field");

        PasswordField secretPasswordField = new PasswordField();
        secretPasswordField.setPromptText("Secret Code Word (e.g., coffee99)");
        secretPasswordField.getStyleClass().add("password-field");

        TextField secretPlainField = new TextField();
        secretPlainField.setPromptText("Secret Code Word (e.g., coffee99)");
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

        StackPane secretInputStack = new StackPane(secretPasswordField, secretPlainField);
        HBox.setHgrow(secretInputStack, Priority.ALWAYS);
        HBox secretRow = new HBox(8, secretInputStack, eyeToggle);
        secretRow.setAlignment(Pos.CENTER_LEFT);

        Button startButton = new Button("Start Class & Auto-Refresh QR");
        startButton.getStyleClass().add("btn-primary");

        Button endButton = new Button("End Class & Finalize Attendance");
        endButton.getStyleClass().add("btn-secondary");
        endButton.setDisable(true);

        Label countdownLabel = new Label("Next Refresh: --s");
        countdownLabel.getStyleClass().add("countdown-pill");

        Region actionSpacer = new Region();
        HBox.setHgrow(actionSpacer, Priority.ALWAYS);

        HBox sessionActionRow = new HBox(10, startButton, endButton, actionSpacer, countdownLabel);
        sessionActionRow.setAlignment(Pos.CENTER_LEFT);

        Label statusLabel = new Label("Ready to launch a new session.");
        statusLabel.getStyleClass().add("muted-label");

        backBtn.setOnAction(e -> {
            if (qrTimeline != null) {
                qrTimeline.stop();
            }
            if (activeSessionId > 0) {
                WebServer.endSession();
                activeSessionId = -1;
            }
            try {
                Stage launcherStage = new Stage();
                FacultyHomeWindow.openForTeacher(launcherStage, authenticatedTeacher);
                primaryStage.close();
            } catch (Exception ex) {
                statusLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
                statusLabel.setText("Could not return to faculty home: " + ex.getMessage());
            }
        });

        Label urlNoticeLabel = new Label("Student Web Portal: http://localhost:8080/login");
        urlNoticeLabel.getStyleClass().add("muted-label");

        studentUrlBtn.setOnAction(e -> {
            String url = "http://localhost:8080/login";
            ClipboardContent content = new ClipboardContent();
            content.putString(url);
            Clipboard.getSystemClipboard().setContent(content);
            urlNoticeLabel.setStyle("-fx-text-fill: #059669; -fx-font-weight: bold;");
            urlNoticeLabel.setText("Copied " + url + " (use your cloudflared HTTPS link on mobile)");
        });

        ImageView qrImageView = new ImageView();
        qrImageView.setFitWidth(190);
        qrImageView.setFitHeight(190);
        qrImageView.setPreserveRatio(true);

        VBox qrFrame = new VBox(qrImageView);
        qrFrame.setAlignment(Pos.CENTER);
        qrFrame.getStyleClass().add("qr-frame");

        VBox sessionCard = new VBox(
                12,
                sessionTitle,
                sessionHint,
                scopeRow,
                subjectField,
                secretRow,
                sessionActionRow,
                statusLabel,
                urlNoticeLabel,
                qrFrame
        );
        sessionCard.getStyleClass().add("card");

        // --- Card 2: End-of-Session Attendance Report ---
        Label reportTitle = new Label("End-of-Session Attendance Report");
        reportTitle.getStyleClass().add("section-title");

        Label reportHint = new Label("Ending an active session sweeps non-checked-in students in the class section as ABSENT and summarizes turnout.");
        reportHint.getStyleClass().add("muted-label");

        Button copyReportBtn = new Button("Copy Report");
        copyReportBtn.getStyleClass().add("btn-secondary");

        Region reportSpacer = new Region();
        HBox.setHgrow(reportSpacer, Priority.ALWAYS);

        HBox reportHeaderRow = new HBox(8, reportTitle, reportSpacer, copyReportBtn);
        reportHeaderRow.setAlignment(Pos.CENTER_LEFT);

        TextArea sessionReportArea = new TextArea();
        sessionReportArea.setEditable(false);
        sessionReportArea.setWrapText(true);
        sessionReportArea.setPrefRowCount(6);
        sessionReportArea.getStyleClass().add("output-area");
        sessionReportArea.setPromptText("Click 'End Class & Finalize Attendance' after check-ins finish to generate the session report...");

        copyReportBtn.setOnAction(e -> {
            String text = sessionReportArea.getText();
            if (text != null && !text.isBlank()) {
                ClipboardContent content = new ClipboardContent();
                content.putString(text);
                Clipboard.getSystemClipboard().setContent(content);
                statusLabel.setStyle("-fx-text-fill: #059669; -fx-font-weight: bold;");
                statusLabel.setText("End-of-session attendance report copied to clipboard.");
            }
        });

        VBox reportCard = new VBox(10, reportHeaderRow, reportHint, sessionReportArea);
        reportCard.getStyleClass().add("card");

        // --- Card 3: Smart Class Analytics Assistant ---
        Label aiTitle = new Label("Smart Class Analytics Assistant");
        aiTitle.getStyleClass().add("section-title");

        Label aiHint = new Label("Official privacy-safe summaries for turnout, eligibility standing, shortage alerts, and courses.");
        aiHint.getStyleClass().add("muted-label");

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

        HBox quickPromptRow = new HBox(8, turnoutBtn, eligibilityBtn, defaultersBtn, subjectBtn);
        quickPromptRow.setAlignment(Pos.CENTER_LEFT);

        TextArea aiOutputArea = new TextArea();
        aiOutputArea.setEditable(false);
        aiOutputArea.setWrapText(true);
        aiOutputArea.setPrefRowCount(6);
        aiOutputArea.getStyleClass().add("output-area");
        aiOutputArea.setPromptText("Analytics results from SQLite will appear here...");

        Runnable runAnalyticsQuery = () -> aiOutputArea.setText(ClassAnalyticsAssistant.answerQuery(queryField.getText()));
        askButton.setOnAction(e -> runAnalyticsQuery.run());
        queryField.setOnAction(e -> runAnalyticsQuery.run());

        turnoutBtn.setOnAction(e -> {
            queryField.setText("Summarize today's attendance turnout");
            runAnalyticsQuery.run();
        });

        eligibilityBtn.setOnAction(e -> {
            queryField.setText("Eligibility compliance summary");
            runAnalyticsQuery.run();
        });

        defaultersBtn.setOnAction(e -> {
            queryField.setText("Which students have below 75% attendance?");
            runAnalyticsQuery.run();
        });

        subjectBtn.setOnAction(e -> {
            queryField.setText("Subject breakdown");
            runAnalyticsQuery.run();
        });

        VBox analyticsCard = new VBox(12, aiTitle, aiHint, queryRow, quickPromptRow, aiOutputArea);
        analyticsCard.getStyleClass().add("card");

        // --- Start Session & QR Rotation ---
        startButton.setOnAction(e -> {
            String subject = subjectField.getText().trim();
            String secretWord = secretPasswordField.getText().trim();

            if (subject.isEmpty() || secretWord.isEmpty()) {
                statusLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
                statusLabel.setText("Please enter both a Subject Code and a Secret Code Word.");
                return;
            }

            if (eyeToggle.isSelected()) {
                eyeToggle.fire();
            }

            final String chosenDept = deptCombo.getValue();
            final String chosenSection = sectionField.getText().trim().isEmpty()
                    ? chosenDept + "-2026-A"
                    : sectionField.getText().trim().toUpperCase(Locale.ROOT);

            final int sessionId = DatabaseManager.createClassSession(
                    subject,
                    authenticatedTeacher.name,
                    chosenDept,
                    chosenSection,
                    LocalDateTime.now().toString()
            );
            activeSessionId = sessionId;

            final String todayDate = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            final int dailyPeriod = DatabaseManager.getDailySessionNumber(todayDate);
            WebServer.setSessionCredentials(sessionId, subject, secretWord);

            endButton.setDisable(false);
            sessionReportArea.clear();

            if (qrTimeline != null) {
                qrTimeline.stop();
            }

            Runnable generateAndDisplayQR = () -> {
                String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
                String dynamicPayload = subject + "_" + secretWord + "_" + timestamp;
                String outputPath = "active_class_qr.png";

                QRCodeGenerator.generateQRCode(dynamicPayload, 300, 300, outputPath);

                try (FileInputStream fileInputStream = new FileInputStream(outputPath)) {
                    qrImageView.setImage(new Image(fileInputStream));
                    statusLabel.setStyle("-fx-text-fill: #059669; -fx-font-weight: bold;");
                    statusLabel.setText(todayDate + " • Period #" + dailyPeriod + " (Session #" + sessionId + " • " + chosenDept + " / " + chosenSection + " • " + subject + ") • Refreshed " + timestamp.substring(11));
                } catch (IOException ex) {
                    statusLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
                    statusLabel.setText("Error loading QR image: " + ex.getMessage());
                }
            };

            timeLeft = 15;
            generateAndDisplayQR.run();
            countdownLabel.setText("Next Refresh: " + timeLeft + "s");

            qrTimeline = new Timeline(new KeyFrame(Duration.seconds(1), event -> {
                timeLeft--;
                if (timeLeft <= 0) {
                    generateAndDisplayQR.run();
                    timeLeft = 15;
                }
                countdownLabel.setText("Next Refresh: " + timeLeft + "s");
            }));
            qrTimeline.setCycleCount(Timeline.INDEFINITE);
            qrTimeline.play();
        });

        // --- End Session, Auto-Absent Sweep & Report Generation ---
        endButton.setOnAction(e -> {
            if (activeSessionId <= 0) {
                statusLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
                statusLabel.setText("No active session to end.");
                return;
            }

            if (qrTimeline != null) {
                qrTimeline.stop();
            }
            WebServer.endSession();
            qrImageView.setImage(null);
            countdownLabel.setText("Session Ended");
            endButton.setDisable(true);

            int closingSessionId = activeSessionId;
            activeSessionId = -1;

            DatabaseManager.SessionReport report = DatabaseManager.endClassSessionAndSweepAbsent(closingSessionId);
            sessionReportArea.setText(report.formatSummary());

            statusLabel.setStyle("-fx-text-fill: #0f172a; -fx-font-weight: bold;");
            statusLabel.setText("Session #" + closingSessionId + " finalized • Auto-absent swept: " + report.newlyMarkedAbsent + " student(s).");
        });

        // --- Scrollable Content & Scene ---
        VBox cardsColumn = new VBox(16, sessionCard, reportCard, analyticsCard);
        cardsColumn.setPadding(new Insets(20, 22, 24, 22));
        cardsColumn.setMaxWidth(680);

        HBox centeredContainer = new HBox(cardsColumn);
        centeredContainer.setAlignment(Pos.TOP_CENTER);
        HBox.setHgrow(cardsColumn, Priority.ALWAYS);

        ScrollPane scrollPane = new ScrollPane(centeredContainer);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        VBox shell = new VBox(topBar, scrollPane);
        shell.getStyleClass().add("root-bg");

        Scene scene = new Scene(shell, 680, 840);
        URL cssUrl = getClass().getResource("/styles/app.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }

        primaryStage.setScene(scene);
        primaryStage.setMinWidth(520);
        primaryStage.setMinHeight(580);
        primaryStage.show();
    }

    @Override
    public void stop() {
        if (qrTimeline != null) {
            qrTimeline.stop();
        }
        WebServer.stopServer();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
