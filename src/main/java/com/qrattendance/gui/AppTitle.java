package com.qrattendance.gui;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** Launcher tile used by the Faculty and HOD home screens. */
final class AppTile {
    private AppTile() {
    }

    static VBox build(String heading, String description, String actionText, boolean primary, Runnable onClick) {
        Label titleLbl = new Label(heading);
        titleLbl.getStyleClass().add("section-title");

        Label descLbl = new Label(description);
        descLbl.getStyleClass().add("muted-label");
        descLbl.setWrapText(true);
        descLbl.setMinHeight(42);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Button actionBtn = new Button(actionText);
        actionBtn.getStyleClass().add(primary ? "btn-primary" : "btn-secondary");
        actionBtn.setMaxWidth(Double.MAX_VALUE);
        actionBtn.setOnAction(e -> onClick.run());

        VBox tile = new VBox(10, titleLbl, descLbl, spacer, actionBtn);
        tile.getStyleClass().add("card");
        tile.setPadding(new Insets(18));
        tile.setPrefHeight(165);
        tile.setMaxWidth(Double.MAX_VALUE);
        tile.setOnMouseClicked(e -> onClick.run());
        return tile;
    }
}
