package com.qrattendance.gui;

import com.qrattendance.db.DatabaseManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

/** HOD view 1: cross-department sessions, force-end, void (-), and shared periods. */
final class HodSessionsView {

    public static class SessionTableRow {
        private final DatabaseManager.SessionRecord raw;
        private final SimpleStringProperty sessionId;
        private final SimpleStringProperty status;
        private final SimpleStringProperty deptSection;
        private final SimpleStringProperty subject;
        private final SimpleStringProperty periodDuration;
        private final SimpleStringProperty faculty;
        private final SimpleStringProperty attendance;
        private final SimpleStringProperty startedAt;

        public SessionTableRow(DatabaseManager.SessionRecord r) {
            this.raw = r;
            this.sessionId = new SimpleStringProperty("#" + r.classId);
            this.status = new SimpleStringProperty(r.status);
            this.deptSection = new SimpleStringProperty(r.department + " / " + r.classSection);
            this.subject = new SimpleStringProperty(r.subjectName);
            this.periodDuration = new SimpleStringProperty(r.periodName + " (" + r.durationMins + "m)");
            this.faculty = new SimpleStringProperty(r.teacherName);
            this.attendance = new SimpleStringProperty(r.attendedCount + " / " + r.loggedCount);
            this.startedAt = new SimpleStringProperty(r.startedAt);
        }
    }

    private final VBox root;
    private final ComboBox<String> deptFilter;
    private final ObservableList<SessionTableRow> sessionRows = FXCollections.observableArrayList();

    HodSessionsView(String hodActor, Label globalStatus, List<String> depts) {
        deptFilter = new ComboBox<>(FXCollections.observableArrayList(depts));
        deptFilter.setValue("ALL");

        TextField voidReasonField = new TextField();
        voidReasonField.setPromptText("Reason for voiding / force-ending selected session...");
        voidReasonField.getStyleClass().add("text-field");
        HBox.setHgrow(voidReasonField, Priority.ALWAYS);

        Button forceEndBtn = new Button("Force End Active");
        forceEndBtn.getStyleClass().add("btn-secondary");

        Button voidSessionBtn = new Button("Void / Cancel (-)");
        voidSessionBtn.getStyleClass().add("btn-secondary");

        Button refreshSessionsBtn = new Button("Refresh");
        refreshSessionsBtn.getStyleClass().add("btn-chip");

        HBox sessionControlBar = new HBox(8, new Label("Dept:"), deptFilter, voidReasonField, forceEndBtn, voidSessionBtn, refreshSessionsBtn);
        sessionControlBar.setAlignment(Pos.CENTER_LEFT);

        TableView<SessionTableRow> sessionTable = new TableView<>(sessionRows);
        sessionTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(sessionTable, Priority.ALWAYS);

        TableColumn<SessionTableRow, String> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(c -> c.getValue().sessionId);
        colId.setMaxWidth(70);

        TableColumn<SessionTableRow, String> colSt = new TableColumn<>("Status");
        colSt.setCellValueFactory(c -> c.getValue().status);
        colSt.setMaxWidth(95);

        TableColumn<SessionTableRow, String> colScope = new TableColumn<>("Dept / Section");
        colScope.setCellValueFactory(c -> c.getValue().deptSection);

        TableColumn<SessionTableRow, String> colSubj = new TableColumn<>("Subject");
        colSubj.setCellValueFactory(c -> c.getValue().subject);

        TableColumn<SessionTableRow, String> colPer = new TableColumn<>("Period & Duration");
        colPer.setCellValueFactory(c -> c.getValue().periodDuration);

        TableColumn<SessionTableRow, String> colFac = new TableColumn<>("Faculty");
        colFac.setCellValueFactory(c -> c.getValue().faculty);

        TableColumn<SessionTableRow, String> colAtt = new TableColumn<>("Present/Logged");
        colAtt.setCellValueFactory(c -> c.getValue().attendance);

        TableColumn<SessionTableRow, String> colStart = new TableColumn<>("Started At");
        colStart.setCellValueFactory(c -> c.getValue().startedAt);

        sessionTable.getColumns().addAll(colId, colSt, colScope, colSubj, colPer, colFac, colAtt, colStart);

        Label periodMgmtTitle = new Label("College-Wide Shared Periods (+ / -)");
        periodMgmtTitle.getStyleClass().add("section-title");

        ListView<String> periodListView = new ListView<>(
                FXCollections.observableArrayList(DatabaseManager.getCollegePeriods())
        );
        periodListView.setPrefHeight(95);
        HBox.setHgrow(periodListView, Priority.ALWAYS);

        TextField newPeriodField = new TextField();
        newPeriodField.setPromptText("New period label (e.g., Period 6)");
        newPeriodField.getStyleClass().add("text-field");

        Button addPeriodBtn = new Button("+ Add Period");
        addPeriodBtn.getStyleClass().add("btn-primary");

        Button removePeriodBtn = new Button("- Remove Selected");
        removePeriodBtn.getStyleClass().add("btn-secondary");

        VBox periodButtonsCol = new VBox(8, newPeriodField, new HBox(8, addPeriodBtn, removePeriodBtn));
        HBox periodMgmtBox = new HBox(12, periodListView, periodButtonsCol);
        periodMgmtBox.setAlignment(Pos.CENTER_LEFT);

        reload();

        deptFilter.setOnAction(e -> reload());
        refreshSessionsBtn.setOnAction(e -> reload());

        forceEndBtn.setOnAction(e -> {
            SessionTableRow sel = sessionTable.getSelectionModel().getSelectedItem();
            if (sel == null) {
                globalStatus.setText("Select a session row first.");
                return;
            }
            if (!"ACTIVE".equalsIgnoreCase(sel.raw.status)) {
                globalStatus.setText("Session #" + sel.raw.classId + " is already " + sel.raw.status + ".");
                return;
            }
            DatabaseManager.SessionReport rep = DatabaseManager.endClassSessionAndSweepAbsent(sel.raw.classId);
            reload();
            UiStatus.success(globalStatus, "Force-ended Session #" + sel.raw.classId + " • Swept " + rep.newlyMarkedAbsent + " absent.");
        });

        voidSessionBtn.setOnAction(e -> {
            SessionTableRow sel = sessionTable.getSelectionModel().getSelectedItem();
            if (sel == null) {
                globalStatus.setText("Select a session row to void/cancel.");
                return;
            }
            if ("CANCELLED".equalsIgnoreCase(sel.raw.status)) {
                globalStatus.setText("Session #" + sel.raw.classId + " is already CANCELLED.");
                return;
            }
            String reason = voidReasonField.getText() == null || voidReasonField.getText().isBlank()
                    ? "Voided by HOD (" + hodActor + ")"
                    : voidReasonField.getText().trim();
            if (DatabaseManager.cancelClassSession(sel.raw.classId, hodActor, reason)) {
                voidReasonField.clear();
                reload();
                UiStatus.error(globalStatus, "Voided Session #" + sel.raw.classId + " across college totals.");
            }
        });

        addPeriodBtn.setOnAction(e -> {
            String label = newPeriodField.getText() == null ? "" : newPeriodField.getText().trim();
            if (label.isEmpty()) {
                globalStatus.setText("Enter a period name first.");
                return;
            }
            if (DatabaseManager.addCollegePeriod(label)) {
                periodListView.setItems(FXCollections.observableArrayList(DatabaseManager.getCollegePeriods()));
                newPeriodField.clear();
                UiStatus.success(globalStatus, "Added shared period: " + label);
            } else {
                globalStatus.setText("Period already exists or invalid.");
            }
        });

        removePeriodBtn.setOnAction(e -> {
            String selPeriod = periodListView.getSelectionModel().getSelectedItem();
            if (selPeriod == null) {
                globalStatus.setText("Select a period from the list to remove.");
                return;
            }
            if (DatabaseManager.removeCollegePeriod(selPeriod)) {
                periodListView.setItems(FXCollections.observableArrayList(DatabaseManager.getCollegePeriods()));
                UiStatus.neutral(globalStatus, "Removed shared period: " + selPeriod);
            } else {
                globalStatus.setText("Cannot remove period (at least one period must remain).");
            }
        });

        root = new VBox(10, sessionControlBar, sessionTable, periodMgmtTitle, periodMgmtBox);
        root.getStyleClass().add("card");
        VBox.setVgrow(root, Priority.ALWAYS);
    }

    VBox getRoot() {
        return root;
    }

    void reload() {
        List<DatabaseManager.SessionRecord> list =
                DatabaseManager.getRecentSessionsForDepartment(deptFilter.getValue(), 40);
        ObservableList<SessionTableRow> mapped = FXCollections.observableArrayList();
        for (DatabaseManager.SessionRecord r : list) {
            mapped.add(new SessionTableRow(r));
        }
        sessionRows.setAll(mapped);
    }
}
