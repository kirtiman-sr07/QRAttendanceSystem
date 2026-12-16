package com.qrattendance.gui;

import com.qrattendance.db.DatabaseManager;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.IntSupplier;

/** VIEW 2: End-of-session report, session history, and Void (-) of past sessions. */
final class ReportHistoryView {
    private final VBox root;
    private final TextArea sessionReportArea = new TextArea();
    private final TextArea sessionHistoryArea = new TextArea();
    private final ComboBox<DatabaseManager.SessionRecord> sessionSelector = new ComboBox<>();
    private final String lockedDepartment;

    ReportHistoryView(
            String lockedDepartment,
            String teacherId,
            Label statusLabel,
            IntSupplier activeSessionId,
            Runnable fireVoidActive
    ) {
        this.lockedDepartment = lockedDepartment;

        Label reportTitle = new Label("End-of-Session Attendance Report");
        reportTitle.getStyleClass().add("section-title");

        Button copyReportBtn = new Button("Copy Report");
        copyReportBtn.getStyleClass().add("btn-secondary");

        Region reportSpacer = new Region();
        HBox.setHgrow(reportSpacer, Priority.ALWAYS);
        HBox reportHeader = new HBox(8, reportTitle, reportSpacer, copyReportBtn);
        reportHeader.setAlignment(Pos.CENTER_LEFT);

        sessionReportArea.setEditable(false);
        sessionReportArea.setWrapText(true);
        sessionReportArea.setPrefRowCount(7);
        sessionReportArea.getStyleClass().add("output-area");

        Label historyTitle = new Label(lockedDepartment + " Session History & Cancel/Void (-)");
        historyTitle.getStyleClass().add("section-title");

        HBox.setHgrow(sessionSelector, Priority.ALWAYS);

        Button voidSelectedBtn = new Button("Void Selected (-)");
        voidSelectedBtn.getStyleClass().add("btn-secondary");

        Button refreshHistoryBtn = new Button("Refresh History");
        refreshHistoryBtn.getStyleClass().add("btn-chip");

        HBox voidControls = new HBox(8, sessionSelector, voidSelectedBtn, refreshHistoryBtn);
        voidControls.setAlignment(Pos.CENTER_LEFT);

        sessionHistoryArea.setEditable(false);
        sessionHistoryArea.setWrapText(true);
        sessionHistoryArea.getStyleClass().add("output-area");
        VBox.setVgrow(sessionHistoryArea, Priority.ALWAYS);

        reload();

        root = new VBox(10, reportHeader, sessionReportArea, historyTitle, voidControls, sessionHistoryArea);
        root.getStyleClass().add("card");
        VBox.setVgrow(root, Priority.ALWAYS);

        // Void / Cancel (-) selected session from history
        voidSelectedBtn.setOnAction(e -> {
            DatabaseManager.SessionRecord sel = sessionSelector.getValue();
            if (sel == null) {
                return;
            }
            if ("CANCELLED".equalsIgnoreCase(sel.status)) {
                statusLabel.setText("Selected session is already CANCELLED.");
                return;
            }
            if (sel.classId == activeSessionId.getAsInt()) {
                fireVoidActive.run();
                return;
            }
            if (DatabaseManager.cancelClassSession(sel.classId, teacherId, "Voided from session history")) {
                reload();
                UiStatus.error(statusLabel, "Voided selected session — excluded from attendance calculations.");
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
    }

    VBox getRoot() {
        return root;
    }

    void reload() {
        sessionHistoryArea.setText(DatabaseManager.getSessionHistorySummaryForDepartment(lockedDepartment));
        List<DatabaseManager.SessionRecord> recent = DatabaseManager.getRecentSessionsForDepartment(lockedDepartment, 20);
        sessionSelector.setItems(FXCollections.observableArrayList(recent));
        if (!recent.isEmpty()) {
            sessionSelector.setValue(recent.get(0));
        }
    }

    void showReport(String text) {
        sessionReportArea.setText(text);
    }

    void clearReport() {
        sessionReportArea.clear();
    }
}
