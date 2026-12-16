package com.qrattendance.gui;

import com.qrattendance.db.DatabaseManager;
import com.qrattendance.security.QRCodeGenerator;
import com.qrattendance.server.WebServer;
import com.qrattendance.util.AppConfig;
import com.qrattendance.util.TeacherPreferenceCache;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.io.FileInputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.Consumer;

/** VIEW 1: Live QR session (start / end / void, QR rotation every 15s). */
final class LiveQrView {
    private static final String CUSTOM_DURATION_OPTION = "Custom";
    private static final int MIN_SECRET_LENGTH = 4;

    private final DatabaseManager.TeacherInfo teacher;
    private final String tid;
    private final String lockedDepartment;
    private final Label statusLabel;
    private final Runnable onSessionStarted;
    private final Runnable onSessionVoided;
    private final Consumer<DatabaseManager.SessionReport> onSessionEnded;

    private Timeline qrTimeline;
    private int activeSessionId = -1;

    private final ComboBox<String> sectionCombo;
    private final PeriodSelectorRow periodSelector;
    private final ComboBox<String> durationCombo;
    private final ComboBox<String> subjectCombo;
    private final PasswordField secretPasswordField = new PasswordField();
    private final ToggleButton eyeToggle = new ToggleButton("Show");
    private final Button startButton = new Button("Start Class & Auto-Refresh QR");
    private final Button endButton = new Button("End Class & Finalize");
    private final Button voidActiveBtn = new Button("Void / Cancel (-)");
    private final ImageView qrImageView = new ImageView();
    private final VBox root;

    LiveQrView(
            DatabaseManager.TeacherInfo teacher,
            String lockedDepartment,
            Label statusLabel,
            Runnable onSessionStarted,
            Consumer<DatabaseManager.SessionReport> onSessionEnded,
            Runnable onSessionVoided
    ) {
        this.teacher = teacher;
        this.tid = teacher.teacherId;
        this.lockedDepartment = lockedDepartment;
        this.statusLabel = statusLabel;
        this.onSessionStarted = onSessionStarted;
        this.onSessionEnded = onSessionEnded;
        this.onSessionVoided = onSessionVoided;

        Label deptBadge = new Label("Department: " + lockedDepartment + " (Locked)");
        deptBadge.getStyleClass().add("muted-label");
        deptBadge.setStyle("-fx-font-weight: bold;");

        String defaultSection = TeacherPreferenceCache.getLastSection(tid, lockedDepartment + "-2026-A");
        sectionCombo = new ComboBox<>(
                FXCollections.observableArrayList(DatabaseManager.getClassSectionsForDepartment(lockedDepartment))
        );
        sectionCombo.setEditable(true);
        sectionCombo.setValue(defaultSection);
        HBox.setHgrow(sectionCombo, Priority.ALWAYS);

        periodSelector = new PeriodSelectorRow(tid, statusLabel);

        // Lecture Duration Selector (45 / 50 / 60 / Custom)
        int cachedDuration = TeacherPreferenceCache.getLastDurationMins(tid, 50);
        durationCombo = new ComboBox<>(
                FXCollections.observableArrayList("45", "50", "60", CUSTOM_DURATION_OPTION)
        );
        durationCombo.setEditable(true);
        durationCombo.setValue(String.valueOf(cachedDuration));
        durationCombo.setPrefWidth(115);
        durationCombo.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (CUSTOM_DURATION_OPTION.equalsIgnoreCase(newVal)) {
                durationCombo.getEditor().clear();
                durationCombo.getEditor().setPromptText("Mins");
                durationCombo.getEditor().requestFocus();
            }
        });
        HBox durationRow = new HBox(8, new Label("Lecture Duration (mins):"), durationCombo);
        durationRow.setAlignment(Pos.CENTER_LEFT);

        // Subject with local teacher cache suggestions (never caches secret code word)
        subjectCombo = new ComboBox<>(
                FXCollections.observableArrayList(TeacherPreferenceCache.getSavedSubjects(tid))
        );
        subjectCombo.setEditable(true);
        subjectCombo.setPromptText("Subject Code (optional, e.g., JAVA_101)");
        String cachedSubject = TeacherPreferenceCache.getLastSubject(tid, "");
        if (!cachedSubject.isBlank()) {
            subjectCombo.setValue(cachedSubject);
        }
        HBox.setHgrow(subjectCombo, Priority.ALWAYS);

        HBox secretRow = buildSecretRow();

        startButton.getStyleClass().add("btn-primary");
        endButton.getStyleClass().add("btn-secondary");
        endButton.setDisable(true);
        voidActiveBtn.getStyleClass().add("btn-secondary");
        voidActiveBtn.setDisable(true);

        HBox actionRow = new HBox(10, startButton, endButton, voidActiveBtn);
        actionRow.setAlignment(Pos.CENTER_LEFT);

        qrImageView.setFitWidth(210);
        qrImageView.setFitHeight(210);
        qrImageView.setPreserveRatio(true);

        VBox qrFrame = new VBox(qrImageView);
        qrFrame.setAlignment(Pos.CENTER);
        qrFrame.getStyleClass().add("qr-frame");
        VBox.setVgrow(qrFrame, Priority.ALWAYS);

        root = new VBox(
                10,
                deptBadge,
                sectionCombo,
                periodSelector.getRow(),
                durationRow,
                subjectCombo,
                secretRow,
                actionRow,
                statusLabel,
                qrFrame
        );
        root.getStyleClass().add("card");
        VBox.setVgrow(root, Priority.ALWAYS);

        startButton.setOnAction(e -> startSession());
        endButton.setOnAction(e -> endSession());
        voidActiveBtn.setOnAction(e -> voidActiveSession());
    }

    private HBox buildSecretRow() {
        secretPasswordField.setPromptText("Secret Code Word");
        secretPasswordField.getStyleClass().add("password-field");

        TextField secretPlainField = new TextField();
        secretPlainField.setPromptText("Secret Code Word");
        secretPlainField.getStyleClass().add("text-field");
        secretPlainField.setManaged(false);
        secretPlainField.setVisible(false);

        secretPasswordField.textProperty().bindBidirectional(secretPlainField.textProperty());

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
        return secretRow;
    }

    // --- Start Live Session & 15s QR Rotation ---
    private void startSession() {
        String rawSubject = subjectCombo.getEditor().getText() != null
                ? subjectCombo.getEditor().getText().trim()
                : "";
        if (rawSubject.isEmpty() && subjectCombo.getValue() != null) {
            rawSubject = subjectCombo.getValue().trim();
        }
        String secretWord = secretPasswordField.getText().trim();

        if (secretWord.isEmpty()) {
            UiStatus.error(statusLabel, "Please enter a Secret Code Word to start the session.");
            return;
        }
        if (secretWord.length() < MIN_SECRET_LENGTH) {
            UiStatus.error(statusLabel, "Secret Code Word must be at least " + MIN_SECRET_LENGTH + " characters.");
            return;
        }

        final String finalSubject = rawSubject.isEmpty() ? "GENERAL" : rawSubject.toUpperCase(Locale.ROOT);

        String rawSec = sectionCombo.getEditor().getText() != null
                ? sectionCombo.getEditor().getText().trim()
                : "";
        if (rawSec.isEmpty() && sectionCombo.getValue() != null) {
            rawSec = sectionCombo.getValue().trim();
        }
        final String chosenSection = rawSec.isEmpty()
                ? lockedDepartment + "-2026-A"
                : rawSec.toUpperCase(Locale.ROOT);

        final String chosenPeriod = periodSelector.getSelected();

        int parsedDuration = 50;
        String durText = durationCombo.getEditor() != null && !durationCombo.getEditor().getText().isBlank()
                ? durationCombo.getEditor().getText().trim()
                : (durationCombo.getValue() != null ? durationCombo.getValue().toString().trim() : "50");
        if (!CUSTOM_DURATION_OPTION.equalsIgnoreCase(durText)) {
            try {
                int v = Integer.parseInt(durText);
                if (v > 0 && v <= 240) {
                    parsedDuration = v;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        final int chosenDuration = parsedDuration;

        // Save non-sensitive preferences locally per teacher (never secret word/password)
        TeacherPreferenceCache.setLastSection(tid, chosenSection);
        if (!rawSubject.isEmpty()) {
            TeacherPreferenceCache.setLastSubject(tid, finalSubject);
        }
        TeacherPreferenceCache.setLastPeriod(tid, chosenPeriod);
        TeacherPreferenceCache.setLastDurationMins(tid, chosenDuration);
        subjectCombo.setItems(FXCollections.observableArrayList(TeacherPreferenceCache.getSavedSubjects(tid)));

        if (eyeToggle.isSelected()) {
            eyeToggle.fire();
        }

        final int sessionId = DatabaseManager.createClassSession(
                finalSubject,
                teacher.name,
                lockedDepartment,
                chosenSection,
                chosenPeriod,
                chosenDuration,
                DatabaseManager.nowTimestamp()
        );
        activeSessionId = sessionId;
        WebServer.setSessionCredentials(sessionId, finalSubject, secretWord);

        endButton.setDisable(false);
        voidActiveBtn.setDisable(false);

        if (qrTimeline != null) {
            qrTimeline.stop();
        }

        DateTimeFormatter labelFmt = DateTimeFormatter.ofPattern("MMM dd • EEE", Locale.ENGLISH);
        DateTimeFormatter stampFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        Runnable generateAndDisplayQR = () -> {
            LocalDateTime now = LocalDateTime.now();
            String stamp = now.format(stampFmt);
            String humanSessionTag = now.format(labelFmt)
                    + " • " + chosenPeriod + " (" + chosenDuration + "m)"
                    + " • " + lockedDepartment + "/" + chosenSection
                    + " • " + finalSubject;

            String payload = finalSubject + "_" + secretWord + "_" + stamp.replace(' ', '_').replace(':', '-');
            String outputPath = AppConfig.getQrTempFilePath().toString();

            QRCodeGenerator.generateQRCode(payload, 300, 300, outputPath);

            try (FileInputStream fis = new FileInputStream(outputPath)) {
                qrImageView.setImage(new Image(fis));
                UiStatus.success(statusLabel, humanSessionTag + " • Updated " + stamp);
            } catch (IOException ex) {
                UiStatus.error(statusLabel, "Error loading QR image: " + ex.getMessage());
            }
        };

        generateAndDisplayQR.run();
        qrTimeline = new Timeline(new KeyFrame(Duration.seconds(15), event -> generateAndDisplayQR.run()));
        qrTimeline.setCycleCount(Timeline.INDEFINITE);
        qrTimeline.play();

        onSessionStarted.run(); // clears report + reloads history
    }

    // --- End Session & Sweep Absent ---
    private void endSession() {
        if (activeSessionId <= 0) {
            return;
        }
        stopQrAndServerSession();
        endButton.setDisable(true);
        voidActiveBtn.setDisable(true);

        int closingId = activeSessionId;
        activeSessionId = -1;

        DatabaseManager.SessionReport report = DatabaseManager.endClassSessionAndSweepAbsent(closingId);
        UiStatus.neutral(statusLabel, "Class ended • Marked " + report.newlyMarkedAbsent + " absent.");
        onSessionEnded.accept(report); // shows report, reloads history, switches tab
    }

    // --- Void / Cancel (-) Active Session ---
    private void voidActiveSession() {
        if (activeSessionId <= 0) {
            return;
        }
        int voidId = activeSessionId;
        stopQrAndServerSession();
        endButton.setDisable(true);
        voidActiveBtn.setDisable(true);
        activeSessionId = -1;

        DatabaseManager.cancelClassSession(voidId, tid, "Cancelled from active session screen");
        onSessionVoided.run();
        UiStatus.error(statusLabel, "Class cancelled/voided (excluded from attendance totals).");
    }

    private void stopQrAndServerSession() {
        if (qrTimeline != null) {
            qrTimeline.stop();
        }
        WebServer.endSession();
        qrImageView.setImage(null);
        AppConfig.cleanupTempQrFiles();
    }

    // --- Public hooks for the window ---
    VBox getRoot() {
        return root;
    }

    int getActiveSessionId() {
        return activeSessionId;
    }

    void fireVoidActive() {
        voidActiveBtn.fire();
    }

    /** Used by "← Home": stop QR rotation and close any live server session. */
    void detachForHome() {
        if (qrTimeline != null) {
            qrTimeline.stop();
        }
        if (activeSessionId > 0) {
            WebServer.endSession();
            activeSessionId = -1;
        }
    }

    /** Used by Application.stop(). */
    void stopTimeline() {
        if (qrTimeline != null) {
            qrTimeline.stop();
        }
    }
}
