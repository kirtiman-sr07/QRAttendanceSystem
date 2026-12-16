package com.qrattendance.gui;

import com.qrattendance.db.DatabaseManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

/** HOD view 3: audit trail inspector. */
final class HodAuditView {

    public static class AuditTableRow {
        private final SimpleStringProperty auditId;
        private final SimpleStringProperty sessionInfo;
        private final SimpleStringProperty target;
        private final SimpleStringProperty transition;
        private final SimpleStringProperty actor;
        private final SimpleStringProperty reason;
        private final SimpleStringProperty timestamp;

        public AuditTableRow(DatabaseManager.AuditRecord r) {
            this.auditId = new SimpleStringProperty("#" + r.auditId);
            this.sessionInfo = new SimpleStringProperty("#" + r.classId + " (" + r.department + " • " + r.subjectName + ")");
            this.target = new SimpleStringProperty(r.studentRollNo);
            this.transition = new SimpleStringProperty(r.oldStatus + " → " + r.newStatus);
            this.actor = new SimpleStringProperty(r.changedBy);
            this.reason = new SimpleStringProperty(r.reason);
            this.timestamp = new SimpleStringProperty(r.changedAt);
        }
    }

    private final VBox root;
    private final ComboBox<String> auditDeptFilter;
    private final ComboBox<String> auditTypeFilter;
    private final ObservableList<AuditTableRow> auditRows = FXCollections.observableArrayList();

    HodAuditView(List<String> depts) {
        auditDeptFilter = new ComboBox<>(FXCollections.observableArrayList(depts));
        auditDeptFilter.setValue("ALL");

        auditTypeFilter = new ComboBox<>(
                FXCollections.observableArrayList("ALL", "OVERRIDE", "SESSION_VOID")
        );
        auditTypeFilter.setValue("ALL");

        Button refreshAuditBtn = new Button("Refresh Audit Log");
        refreshAuditBtn.getStyleClass().add("btn-primary");

        HBox auditFilterBar = new HBox(8, new Label("Dept:"), auditDeptFilter, new Label("Event Type:"), auditTypeFilter, refreshAuditBtn);
        auditFilterBar.setAlignment(Pos.CENTER_LEFT);

        TableView<AuditTableRow> auditTable = new TableView<>(auditRows);
        auditTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(auditTable, Priority.ALWAYS);

        TableColumn<AuditTableRow, String> aId = new TableColumn<>("Audit");
        aId.setCellValueFactory(c -> c.getValue().auditId);
        aId.setMaxWidth(70);

        TableColumn<AuditTableRow, String> aSes = new TableColumn<>("Session");
        aSes.setCellValueFactory(c -> c.getValue().sessionInfo);

        TableColumn<AuditTableRow, String> aTar = new TableColumn<>("Target / Roll");
        aTar.setCellValueFactory(c -> c.getValue().target);

        TableColumn<AuditTableRow, String> aTrn = new TableColumn<>("Change");
        aTrn.setCellValueFactory(c -> c.getValue().transition);

        TableColumn<AuditTableRow, String> aAct = new TableColumn<>("Actor");
        aAct.setCellValueFactory(c -> c.getValue().actor);

        TableColumn<AuditTableRow, String> aRea = new TableColumn<>("Reason");
        aRea.setCellValueFactory(c -> c.getValue().reason);

        TableColumn<AuditTableRow, String> aTim = new TableColumn<>("Timestamp");
        aTim.setCellValueFactory(c -> c.getValue().timestamp);

        auditTable.getColumns().addAll(aId, aSes, aTar, aTrn, aAct, aRea, aTim);

        reload();

        auditDeptFilter.setOnAction(e -> reload());
        auditTypeFilter.setOnAction(e -> reload());
        refreshAuditBtn.setOnAction(e -> reload());

        root = new VBox(10, auditFilterBar, auditTable);
        root.getStyleClass().add("card");
        VBox.setVgrow(root, Priority.ALWAYS);
    }

    VBox getRoot() {
        return root;
    }

    void reload() {
        List<DatabaseManager.AuditRecord> logs = DatabaseManager.getAuditLogs(
                auditDeptFilter.getValue(),
                auditTypeFilter.getValue(),
                60
        );
        ObservableList<AuditTableRow> mapped = FXCollections.observableArrayList();
        for (DatabaseManager.AuditRecord r : logs) {
            mapped.add(new AuditTableRow(r));
        }
        auditRows.setAll(mapped);
    }
}
