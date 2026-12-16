package com.qrattendance.gui;

import com.qrattendance.db.DatabaseManager;
import com.qrattendance.server.WebServer;
import com.qrattendance.util.AppConfig;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.net.URL;
import java.util.List;
import java.util.Locale;

/** Window shell: top bar, tab switcher, and wiring between the three views. */
public class ClassSessionWindow extends Application {

    // Shared by all ClassSessionWindow instances so the JVM shutdown hook is only added once.
    private static boolean shutdownHookRegistered = false;

    private final DatabaseManager.TeacherInfo authenticatedTeacher;
    private final String lockedDepartment;
    private LiveQrView liveView;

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

        Label brandSub = new Label(authenticatedTeacher.name + " (" + tid + ")");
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

        Label statusLabel = new Label("Select period, duration, section, and secret code word to start a session.");
        statusLabel.getStyleClass().add("muted-label");

        StackPane activeViewContainer = new StackPane();
        VBox.setVgrow(activeViewContainer, Priority.ALWAYS);

        // --- Views ---
        ReportHistoryView reportView = new ReportHistoryView(
                lockedDepartment,
                tid,
                statusLabel,
                () -> liveView.getActiveSessionId(),
                () -> liveView.fireVoidActive()
        );

        liveView = new LiveQrView(
                authenticatedTeacher,
                lockedDepartment,
                statusLabel,
                () -> {
                    reportView.clearReport();
                    reportView.reload();
                },
                report -> {
                    reportView.showReport(report.formatSummary());
                    reportView.reload();
                    tabReportHistory.setSelected(true);
                    activeViewContainer.getChildren().setAll(reportView.getRoot());
                },
                reportView::reload
        );

        AnalyticsView analyticsView = new AnalyticsView(lockedDepartment);

        activeViewContainer.getChildren().setAll(liveView.getRoot());

        // --- View Switching ---
        tabLiveQr.setOnAction(e -> {
            tabLiveQr.setSelected(true);
            activeViewContainer.getChildren().setAll(liveView.getRoot());
        });
        tabReportHistory.setOnAction(e -> {
            tabReportHistory.setSelected(true);
            reportView.reload();
            activeViewContainer.getChildren().setAll(reportView.getRoot());
        });
        tabAnalytics.setOnAction(e -> {
            tabAnalytics.setSelected(true);
            activeViewContainer.getChildren().setAll(analyticsView.getRoot());
        });

        copyUrlBtn.setOnAction(e -> {
            String studentUrl = "http://localhost:" + AppConfig.getServerPort() + "/login";
            ClipboardContent content = new ClipboardContent();
            content.putString(studentUrl);
            Clipboard.getSystemClipboard().setContent(content);
            statusLabel.setText("Copied " + studentUrl);
        });

        backHomeBtn.setOnAction(e -> {
            liveView.detachForHome();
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
        if (liveView != null) {
            liveView.stopTimeline();
        }
        WebServer.stopServer();
        AppConfig.cleanupTempQrFiles();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
