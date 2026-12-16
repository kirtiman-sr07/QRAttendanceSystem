package com.qrattendance.gui;

import com.qrattendance.db.DatabaseManager;
import com.qrattendance.server.WebServer;
import com.qrattendance.util.AppConfig;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.net.URL;
import java.util.Locale;

/** Faculty home: app-tile launcher + student directory screen. */
public class FacultyHomeWindow {

    public static void openForTeacher(Stage stage, DatabaseManager.TeacherInfo teacher) {
        DatabaseManager.initializeDatabase();
        WebServer.startServer();

        DatabaseManager.TeacherInfo activeTeacher = (teacher != null)
                ? teacher
                : new DatabaseManager.TeacherInfo("TCH001", "Faculty Instructor", "BCA");

        final String lockedDept = (activeTeacher.department != null && !activeTeacher.department.isBlank())
                ? activeTeacher.department.trim().toUpperCase(Locale.ROOT)
                : "BCA";

        stage.setTitle("QRAttendance — " + lockedDept + " Faculty Home");

        // --- Top App Bar ---
        Button backToAppsBtn = new Button("← Apps");
        backToAppsBtn.getStyleClass().add("btn-secondary");
        backToAppsBtn.setVisible(false);
        backToAppsBtn.setManaged(false);

        Label title = new Label(lockedDept + " Faculty Portal");
        title.getStyleClass().add("app-title");

        Label subtitle = new Label(activeTeacher.name + " (" + activeTeacher.teacherId + ")");
        subtitle.getStyleClass().add("app-subtitle");

        VBox titleBox = new VBox(2, title, subtitle);

        Button signOutBtn = new Button("Sign Out");
        signOutBtn.getStyleClass().add("btn-secondary");

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);

        HBox topBar = new HBox(10, backToAppsBtn, titleBox, topSpacer, signOutBtn);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.getStyleClass().add("topbar");

        // --- Student Directory View (opened on tile click) ---
        StudentDirectoryView directory = new StudentDirectoryView(stage, lockedDept, activeTeacher.teacherId);
        VBox directoryView = directory.getRoot();
        directoryView.setVisible(false);
        directoryView.setManaged(false);

        // --- App Launcher Grid View (default entry screen) ---
        Label launcherHeading = new Label("Workspace Apps");
        launcherHeading.getStyleClass().add("section-title");

        Label launcherSub = new Label("Select a tool to manage classes, view student attendance, or share the student portal.");
        launcherSub.getStyleClass().add("muted-label");

        Label statusBanner = new Label();
        statusBanner.getStyleClass().add("muted-label");

        GridPane appGrid = new GridPane();
        appGrid.setHgap(16);
        appGrid.setVgap(16);

        ColumnConstraints col1 = new ColumnConstraints();
        col1.setPercentWidth(50);
        ColumnConstraints col2 = new ColumnConstraints();
        col2.setPercentWidth(50);
        appGrid.getColumnConstraints().addAll(col1, col2);

        VBox tileLiveQr = AppTile.build(
                "Live QR Classroom",
                "Start a class session, generate an auto-refreshing QR code, and track live check-ins.",
                "Open Classroom",
                true,
                () -> {
                    try {
                        Stage sessionStage = new Stage();
                        new ClassSessionWindow(activeTeacher).start(sessionStage);
                        stage.close();
                    } catch (Exception ex) {
                        UiStatus.error(statusBanner, "Could not open Live QR Session: " + ex.getMessage());
                    }
                }
        );

        VBox launcherView = new VBox(16, launcherHeading, launcherSub, appGrid, statusBanner);
        launcherView.setPadding(new Insets(8, 0, 0, 0));

        VBox tileStudentOverview = AppTile.build(
                "Student Attendance Overview",
                "Browse " + lockedDept + " student records, 75% eligibility standing, and CSV reports.",
                "Open Overview",
                false,
                () -> {
                    directory.reload();
                    launcherView.setVisible(false);
                    launcherView.setManaged(false);
                    directoryView.setVisible(true);
                    directoryView.setManaged(true);
                    backToAppsBtn.setVisible(true);
                    backToAppsBtn.setManaged(true);
                }
        );

        VBox tileStudentPortal = AppTile.build(
                "Student Web Portal",
                "Copy the student check-in link so students can log in and scan the session QR code.",
                "Copy Student Link",
                false,
                () -> {
                    String url = "http://localhost:" + AppConfig.getServerPort() + "/login";
                    ClipboardContent content = new ClipboardContent();
                    content.putString(url);
                    Clipboard.getSystemClipboard().setContent(content);
                    UiStatus.success(statusBanner, "Student portal link copied to clipboard.");
                }
        );

        VBox tileHodAdmin = AppTile.build(
                "HOD / Admin Console",
                "Manage college periods, audit overrides, approve password resets, and review sessions.",
                "Open Console",
                false,
                HodAdminWindow::openLoginWindow
        );

        appGrid.add(tileLiveQr, 0, 0);
        appGrid.add(tileStudentOverview, 1, 0);
        appGrid.add(tileStudentPortal, 0, 1);
        appGrid.add(tileHodAdmin, 1, 1);

        backToAppsBtn.setOnAction(e -> {
            directoryView.setVisible(false);
            directoryView.setManaged(false);
            launcherView.setVisible(true);
            launcherView.setManaged(true);
            backToAppsBtn.setVisible(false);
            backToAppsBtn.setManaged(false);
        });

        signOutBtn.setOnAction(e -> {
            try {
                Stage launcherStage = new Stage();
                new RoleLauncherWindow().start(launcherStage);
                stage.close();
            } catch (Exception ex) {
                statusBanner.setStyle("-fx-text-fill: #dc2626;");
                statusBanner.setText("Could not return to launcher: " + ex.getMessage());
            }
        });

        StackPane centerStack = new StackPane(launcherView, directoryView);
        StackPane.setAlignment(launcherView, Pos.TOP_CENTER);
        VBox.setVgrow(centerStack, Priority.ALWAYS);

        VBox body = new VBox(14, centerStack);
        body.setPadding(new Insets(18, 22, 22, 22));
        VBox.setVgrow(body, Priority.ALWAYS);

        VBox shell = new VBox(topBar, body);
        shell.getStyleClass().add("root-bg");

        Scene scene = new Scene(shell, 940, 720);
        URL cssUrl = FacultyHomeWindow.class.getResource("/styles/app.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }

        stage.setScene(scene);
        stage.setMinWidth(740);
        stage.setMinHeight(560);
        stage.centerOnScreen();
        stage.show();
    }
}
