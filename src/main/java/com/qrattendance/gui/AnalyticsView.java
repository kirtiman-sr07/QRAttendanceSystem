package com.qrattendance.gui;

import com.qrattendance.analytics.ClassAnalyticsAssistant;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** VIEW 3: Smart Class Analytics. */
final class AnalyticsView {
    private final VBox root;

    AnalyticsView(String lockedDepartment) {
        Label aiTitle = new Label("Smart Class Analytics (" + lockedDepartment + ")");
        aiTitle.getStyleClass().add("section-title");

        TextField queryField = new TextField();
        queryField.setPromptText("Ask e.g. 'Eligibility compliance summary' or 'Summarize today's turnout'");
        queryField.getStyleClass().add("text-field");
        HBox.setHgrow(queryField, Priority.ALWAYS);

        Button askButton = new Button("Ask");
        askButton.getStyleClass().add("btn-primary");

        HBox queryRow = new HBox(8, queryField, askButton);
        queryRow.setAlignment(Pos.CENTER_LEFT);

        Button turnoutBtn = new Button("Today's Turnout");
        turnoutBtn.getStyleClass().add("btn-chip");
        Button eligibilityBtn = new Button("Eligibility Summary");
        eligibilityBtn.getStyleClass().add("btn-chip");
        Button defaultersBtn = new Button("Below 75%");
        defaultersBtn.getStyleClass().add("btn-chip");
        Button subjectBtn = new Button("Subject Breakdown");
        subjectBtn.getStyleClass().add("btn-chip");

        HBox quickRow = new HBox(8, turnoutBtn, eligibilityBtn, defaultersBtn, subjectBtn);
        quickRow.setAlignment(Pos.CENTER_LEFT);

        TextArea aiOutputArea = new TextArea();
        aiOutputArea.setEditable(false);
        aiOutputArea.setWrapText(true);
        aiOutputArea.getStyleClass().add("output-area");
        VBox.setVgrow(aiOutputArea, Priority.ALWAYS);

        Runnable runAnalytics = () -> aiOutputArea.setText(ClassAnalyticsAssistant.answerQuery(queryField.getText()));
        askButton.setOnAction(e -> runAnalytics.run());
        queryField.setOnAction(e -> runAnalytics.run());
        turnoutBtn.setOnAction(e -> { queryField.setText("Summarize today's attendance turnout"); runAnalytics.run(); });
        eligibilityBtn.setOnAction(e -> { queryField.setText("Eligibility compliance summary"); runAnalytics.run(); });
        defaultersBtn.setOnAction(e -> { queryField.setText("Which students have below 75% attendance?"); runAnalytics.run(); });
        subjectBtn.setOnAction(e -> { queryField.setText("Subject breakdown"); runAnalytics.run(); });

        root = new VBox(12, aiTitle, queryRow, quickRow, aiOutputArea);
        root.getStyleClass().add("card");
        VBox.setVgrow(root, Priority.ALWAYS);
    }

    VBox getRoot() {
        return root;
    }
}
