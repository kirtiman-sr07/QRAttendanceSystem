package com.qrattendance.gui;

import javafx.scene.control.Label;

/** Shared coloured status-label styles (same colours as before). */
final class UiStatus {
    private UiStatus() {
    }

    static void success(Label label, String text) {
        label.setStyle("-fx-text-fill: #059669; -fx-font-weight: bold;");
        label.setText(text);
    }

    static void error(Label label, String text) {
        label.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
        label.setText(text);
    }

    static void neutral(Label label, String text) {
        label.setStyle("-fx-text-fill: #0f172a; -fx-font-weight: bold;");
        label.setText(text);
    }
}
