package com.qrattendance.gui;

import com.qrattendance.db.DatabaseManager;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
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
import java.util.function.Consumer;

/** HOD login gate + console shell (top bar, app-tile launcher, view switching). */
public class HodAdminWindow {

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
                UiStatus.error(feedback, "Invalid HOD PIN. Hint: HOD2026");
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

        // --- Views ---
        List<String> depts = new ArrayList<>();
        depts.add("ALL");
        depts.addAll(DatabaseManager.getAllDepartments());

        HodSessionsView sessionsView = new HodSessionsView(hodActor, globalStatus, depts);
        HodOverridesView overridesView = new HodOverridesView(hodActor, globalStatus, sessionsView::reload);
        HodAuditView auditView = new HodAuditView(depts);
        HodUsersView usersView = new HodUsersView(globalStatus);

        // --- App Launcher Grid (default entry screen) ---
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

        Consumer<VBox> openModule = targetView -> {
            backToAppsBtn.setVisible(true);
            backToAppsBtn.setManaged(true);
            viewContainer.getChildren().setAll(targetView);
        };

        VBox tileSessions = AppTile.build(
                "Sessions & Periods",
                "Monitor cross-department sessions, force-end or void classes, and manage shared periods.",
                "Open Sessions",
                true,
                () -> {
                    sessionsView.reload();
                    openModule.accept(sessionsView.getRoot());
                }
        );

        VBox tileOverrides = AppTile.build(
                "Overrides & Resets",
                "Apply manual attendance status overrides with audit reasons and approve reset requests.",
                "Open Overrides",
                false,
                () -> {
                    overridesView.reload();
                    openModule.accept(overridesView.getRoot());
                }
        );

        VBox tileAudit = AppTile.build(
                "Audit Trail",
                "Inspect immutable records of attendance overrides and voided class sessions.",
                "View Audit Log",
                false,
                () -> {
                    auditView.reload();
                    openModule.accept(auditView.getRoot());
                }
        );

        VBox tileFacultyHome = AppTile.build(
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

        VBox tileAccounts = AppTile.build(
                "Add Accounts",
                "Create or update teacher, HOD, and student accounts.",
                "Open Accounts",
                false,
                () -> openModule.accept(usersView.getRoot())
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
}
