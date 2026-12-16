package com.qrattendance.gui;

import com.qrattendance.db.DatabaseManager;
import com.qrattendance.util.TeacherPreferenceCache;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.HBox;

import java.util.List;
import java.util.Optional;

/** Period dropdown with shared college "+ Period" / "- Period" buttons. */
final class PeriodSelectorRow {
    private final ComboBox<String> periodCombo;
    private final HBox row;

    PeriodSelectorRow(String teacherId, Label statusLabel) {
        periodCombo = new ComboBox<>(
                FXCollections.observableArrayList(DatabaseManager.getCollegePeriods())
        );
        String cachedPeriod = TeacherPreferenceCache.getLastPeriod(teacherId, "Period 1");
        periodCombo.setValue(periodCombo.getItems().contains(cachedPeriod) ? cachedPeriod : periodCombo.getItems().get(0));

        Button addPeriodBtn = new Button("+ Period");
        addPeriodBtn.getStyleClass().add("btn-chip");

        Button removePeriodBtn = new Button("- Period");
        removePeriodBtn.getStyleClass().add("btn-chip");

        row = new HBox(8, new Label("Period:"), periodCombo, addPeriodBtn, removePeriodBtn);
        row.setAlignment(Pos.CENTER_LEFT);

        // Always appends at end
        addPeriodBtn.setOnAction(e -> {
            List<String> currentPeriods = DatabaseManager.getCollegePeriods();
            String suggestedNext = "Period " + (currentPeriods.size() + 1);
            TextInputDialog dialog = new TextInputDialog(suggestedNext);
            dialog.setTitle("Add College Period");
            dialog.setHeaderText("Add a shared period at the end of the schedule (e.g., " + suggestedNext + ")");
            dialog.setContentText("Period label:");
            Optional<String> res = dialog.showAndWait();
            if (res.isPresent() && !res.get().trim().isEmpty()) {
                String addedLabel = res.get().trim();
                if (DatabaseManager.addCollegePeriod(addedLabel)) {
                    String previousSelection = periodCombo.getValue();
                    List<String> updated = DatabaseManager.getCollegePeriods();
                    periodCombo.setItems(FXCollections.observableArrayList(updated));
                    if (previousSelection != null && updated.contains(previousSelection)) {
                        periodCombo.setValue(previousSelection);
                    } else if (!updated.isEmpty()) {
                        periodCombo.setValue(updated.get(updated.size() - 1));
                    }
                    UiStatus.success(statusLabel, "Added period: " + addedLabel);
                }
            }
        });

        // Always removes the last period
        removePeriodBtn.setOnAction(e -> {
            List<String> currentPeriods = DatabaseManager.getCollegePeriods();
            if (currentPeriods.size() <= 1) {
                UiStatus.error(statusLabel, "Cannot remove period (at least one period must remain).");
                return;
            }
            String lastPeriod = currentPeriods.get(currentPeriods.size() - 1);
            if (DatabaseManager.removeCollegePeriod(lastPeriod)) {
                List<String> updated = DatabaseManager.getCollegePeriods();
                String currentSelected = periodCombo.getValue();
                periodCombo.setItems(FXCollections.observableArrayList(updated));
                if (currentSelected != null && updated.contains(currentSelected)) {
                    periodCombo.setValue(currentSelected);
                } else {
                    periodCombo.setValue(updated.get(updated.size() - 1));
                }
                UiStatus.neutral(statusLabel, "Removed last period: " + lastPeriod);
            } else {
                UiStatus.error(statusLabel, "Could not remove period: " + lastPeriod);
            }
        });
    }

    HBox getRow() {
        return row;
    }

    String getSelected() {
        return periodCombo.getValue() != null ? periodCombo.getValue() : "Period 1";
    }
}
