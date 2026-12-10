package com.qrattendance.gui;

import com.qrattendance.db.DatabaseManager;
import com.qrattendance.server.WebServer;
import com.qrattendance.util.AppConfig;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.net.URL;
import java.util.Optional;

public class RoleLauncherWindow extends Application {

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("QRAttendance — Select Portal");

        DatabaseManager.initializeDatabase();
        WebServer.startServer();

        Label title = new Label("QRAttendance Workspace");
        title.getStyleClass().add("app-title");

        Label subtitle = new Label("Choose your portal to continue");
        subtitle.getStyleClass().add("muted-label");

        Button teacherBtn = new Button("Teacher Session Portal");
        teacherBtn.getStyleClass().add("btn-primary");
        teacherBtn.setMaxWidth(Double.MAX_VALUE);

        Button hodBtn = new Button("HOD / Admin Portal");
        hodBtn.getStyleClass().add("btn-secondary");
        hodBtn.setMaxWidth(Double.MAX_VALUE);

        Button studentBtn = new Button("Student Web Portal (Copy Link)");
        studentBtn.getStyleClass().add("btn-secondary");
        studentBtn.setMaxWidth(Double.MAX_VALUE);

        Label infoLabel = new Label();
        infoLabel.getStyleClass().add("muted-label");

        teacherBtn.setOnAction(e -> openTeacherLoginGate(primaryStage, infoLabel));

        hodBtn.setOnAction(e -> HodAdminWindow.openLoginWindow());

        studentBtn.setOnAction(e -> {
            String url = "http://localhost:" + AppConfig.getServerPort() + "/login";
            ClipboardContent content = new ClipboardContent();
            content.putString(url);
            Clipboard.getSystemClipboard().setContent(content);
            infoLabel.setStyle("-fx-text-fill: #059669; -fx-font-weight: bold;");
            infoLabel.setText("Copied " + url + " (open in browser / cloudflared)");
        });

        VBox card = new VBox(
                12,
                title,
                subtitle,
                teacherBtn,
                hodBtn,
                studentBtn,
                infoLabel
        );
        card.getStyleClass().add("card");
        card.setMaxWidth(420);

        VBox root = new VBox(card);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(24));
        root.getStyleClass().add("root-bg");

        Scene scene = new Scene(root, 480, 380);
        URL cssUrl = getClass().getResource("/styles/app.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }

        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private void openTeacherLoginGate(Stage primaryStage, Label infoLabel) {
        Dialog<DatabaseManager.TeacherInfo> dialog = new Dialog<>();
        dialog.setTitle("Faculty Sign-In Required");
        dialog.setHeaderText("Authenticate with your Teacher ID to access the faculty portal.");

        ButtonType signInType = new ButtonType("Sign In", ButtonBar.ButtonData.OK_DONE);
        ButtonType forgotType = new ButtonType("Forgot Password?", ButtonBar.ButtonData.OTHER);
        dialog.getDialogPane().getButtonTypes().addAll(signInType, forgotType, ButtonType.CANCEL);

        TextField teacherIdField = new TextField();
        teacherIdField.setPromptText("Teacher ID (e.g., TCH001)");

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Enter password");

        Label feedbackLabel = new Label();
        feedbackLabel.setStyle("-fx-text-fill: #dc2626;");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));
        grid.add(new Label("Teacher ID:"), 0, 0);
        grid.add(teacherIdField, 1, 0);
        grid.add(new Label("Password:"), 0, 1);
        grid.add(passwordField, 1, 1);
        grid.add(feedbackLabel, 0, 2, 2, 1);

        dialog.getDialogPane().setContent(grid);

        final DatabaseManager.TeacherInfo[] verifiedTeacher = new DatabaseManager.TeacherInfo[1];

        Button signInBtn = (Button) dialog.getDialogPane().lookupButton(signInType);
        Button forgotBtn = (Button) dialog.getDialogPane().lookupButton(forgotType);

        forgotBtn.addEventFilter(javafx.event.ActionEvent.ACTION, evt -> {
            evt.consume();
            String id = teacherIdField.getText().trim();
            if (id.isEmpty()) {
                feedbackLabel.setStyle("-fx-text-fill: #dc2626;");
                feedbackLabel.setText("Enter your Teacher ID first to request a password reset.");
                return;
            }
            boolean queued = DatabaseManager.submitPasswordResetRequest(
                    "TEACHER", id, "Requested via Faculty Sign-In portal"
            );
            if (queued) {
                feedbackLabel.setStyle("-fx-text-fill: #059669; -fx-font-weight: bold;");
                feedbackLabel.setText("Reset request sent to HOD / Admin for " + id.toUpperCase() + ".");
            } else {
                feedbackLabel.setStyle("-fx-text-fill: #dc2626;");
                feedbackLabel.setText("Could not submit reset request.");
            }
        });

        signInBtn.addEventFilter(javafx.event.ActionEvent.ACTION, evt -> {
            String id = teacherIdField.getText().trim();
            String pass = passwordField.getText();
            DatabaseManager.TeacherInfo teacher = DatabaseManager.authenticateTeacherProfile(id, pass);
            if (teacher == null) {
                evt.consume();
                feedbackLabel.setStyle("-fx-text-fill: #dc2626;");
                feedbackLabel.setText("Invalid Teacher ID or password.");
            } else {
                verifiedTeacher[0] = teacher;
            }
        });

        dialog.setResultConverter(btn -> btn == signInType ? verifiedTeacher[0] : null);

        Optional<DatabaseManager.TeacherInfo> result = dialog.showAndWait();
        result.ifPresent(teacher -> {
            try {
                Stage teacherStage = new Stage();
                FacultyHomeWindow.openForTeacher(teacherStage, teacher);
                primaryStage.close();
            } catch (Exception ex) {
                ex.printStackTrace();
                infoLabel.setStyle("-fx-text-fill: #dc2626;");
                infoLabel.setText("Failed to open Faculty Home Portal: " + ex.getMessage());
            }
        });
    }

    @Override
    public void stop() {
        WebServer.stopServer();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
