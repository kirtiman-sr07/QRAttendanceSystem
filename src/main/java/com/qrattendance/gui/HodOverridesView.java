package com.qrattendance.gui;

import com.qrattendance.db.DatabaseManager;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Locale;

/** HOD view 2: manual attendance override + password-reset approval queue. */
final class HodOverridesView {
    private final VBox root;
    private final TextArea resetListArea = new TextArea();

    HodOverridesView(String hodActor, Label globalStatus, Runnable onOverrideApplied) {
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
                    onOverrideApplied.run();
                    UiStatus.success(globalStatus, "Override logged: Session #" + cid + " • " + roll + " → " + st);
                } else {
                    UiStatus.error(globalStatus, "Override failed: ensure Roll No and Reason are filled.");
                }
            } catch (NumberFormatException ex) {
                UiStatus.error(globalStatus, "Enter a valid numeric Session ID.");
            }
        });

        Label resetTitle = new Label("Password Reset Requests");
        resetTitle.getStyleClass().add("section-title");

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

        reload();

        approveResetBtn.setOnAction(e -> {
            try {
                int rid = Integer.parseInt(reqIdField.getText().trim());
                String temp = tempPassField.getText().trim();
                if (DatabaseManager.approvePasswordReset(rid, temp)) {
                    reqIdField.clear();
                    reload();
                    UiStatus.success(globalStatus, "Approved password reset #" + rid + " with salted SHA-256 hash.");
                } else {
                    UiStatus.error(globalStatus, "Could not approve request #" + rid + " (check ID/account).");
                }
            } catch (NumberFormatException ex) {
                globalStatus.setText("Enter a valid numeric Request ID.");
            }
        });
        refreshResetsBtn.setOnAction(e -> reload());

        HBox resetActions = new HBox(8, reqIdField, tempPassField, approveResetBtn, refreshResetsBtn);
        resetActions.setAlignment(Pos.CENTER_LEFT);

        root = new VBox(12, overrideTitle, overrideRow, resetTitle, resetListArea, resetActions);
        root.getStyleClass().add("card");
        VBox.setVgrow(root, Priority.ALWAYS);
    }

    VBox getRoot() {
        return root;
    }

    /** Reloads the password reset queue. */
    void reload() {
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
    }
}
