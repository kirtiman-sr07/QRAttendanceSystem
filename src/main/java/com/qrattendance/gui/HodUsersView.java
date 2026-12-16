package com.qrattendance.gui;

import com.qrattendance.db.DatabaseManager;
import javafx.collections.FXCollections;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.Locale;

/** HOD view 4: add / update Teacher, HOD and Student accounts. */
final class HodUsersView {
    private final VBox root;

    HodUsersView(Label globalStatus) {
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
                UiStatus.success(globalStatus, "Saved " + role + " account (" + id.toUpperCase(Locale.ROOT) + ").");
            } else {
                UiStatus.error(globalStatus, "Check all required fields (password must be at least 4 characters).");
            }
        });

        root = new VBox(
                10,
                addUserTitle,
                new HBox(8, new Label("Role:"), roleTypeCombo, new Label("Dept:"), userDeptCombo),
                userIdField,
                fullNameField,
                sectionField,
                initPassField,
                createUserBtn
        );
        root.getStyleClass().add("card");
    }

    VBox getRoot() {
        return root;
    }
}
