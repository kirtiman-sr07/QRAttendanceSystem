package com.qrattendance.gui;

import com.qrattendance.db.DatabaseManager;
import com.qrattendance.server.WebServer;
import com.qrattendance.util.TeacherPreferenceCache;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class FacultyHomeWindow {

    public static class DirectoryTableRow {
        private final SimpleStringProperty rollNo;
        private final SimpleStringProperty name;
        private final SimpleStringProperty classSection;
        private final SimpleStringProperty periodSummary;
        private final SimpleStringProperty daySummary;
        private final SimpleStringProperty standing;

        public DirectoryTableRow(DatabaseManager.StudentDirectoryRow r) {
            this.rollNo = new SimpleStringProperty(r.rollNo);
            this.name = new SimpleStringProperty(r.name);
            this.classSection = new SimpleStringProperty(r.classSection);
            this.periodSummary = new SimpleStringProperty(
                    String.format(Locale.ROOT, "%d/%d (%.1f%%)", r.attendedPeriods, r.totalConductedPeriods, r.periodPercentage)
            );
            this.daySummary = new SimpleStringProperty(
                    String.format(Locale.ROOT, "%d/%d (%.1f%%)", r.attendedDays, r.totalWorkingDays, r.dayPercentage)
            );
            this.standing = new SimpleStringProperty(r.standing);
        }

        public String getRollNo() { return rollNo.get(); }
        public String getName() { return name.get(); }
        public String getClassSection() { return classSection.get(); }
        public String getPeriodSummary() { return periodSummary.get(); }
        public String getDaySummary() { return daySummary.get(); }
        public String getStanding() { return standing.get(); }
    }

    public static void openForTeacher(Stage stage, DatabaseManager.TeacherInfo teacher) {
        DatabaseManager.initializeDatabase();
        WebServer.startServer();

        DatabaseManager.TeacherInfo activeTeacher = (teacher != null)
                ? teacher
                : new DatabaseManager.TeacherInfo("TCH001", "Faculty Instructor", "BCA");

        final String lockedDept = (activeTeacher.department != null && !activeTeacher.department.isBlank())
                ? activeTeacher.department.trim().toUpperCase(Locale.ROOT)
                : "BCA";

        stage.setTitle("QRAttendance — " + lockedDept + " Faculty Home");

        // --- Top App Bar ---
        Label title = new Label(lockedDept + " Faculty Portal");
        title.getStyleClass().add("app-title");

        Label subtitle = new Label(activeTeacher.name + " (" + activeTeacher.teacherId + ") • Locked to " + lockedDept);
        subtitle.getStyleClass().add("app-subtitle");

        VBox titleBox = new VBox(2, title, subtitle);

        Button launchQrBtn = new Button("Live QR Session");
        launchQrBtn.getStyleClass().add("btn-primary");

        Button hodBtn = new Button("HOD / Admin");
        hodBtn.getStyleClass().add("btn-secondary");
        hodBtn.setOnAction(e -> HodAdminWindow.openLoginWindow());

        Button signOutBtn = new Button("Sign Out");
        signOutBtn.getStyleClass().add("btn-secondary");

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);

        HBox topBar = new HBox(10, titleBox, topSpacer, launchQrBtn, hodBtn, signOutBtn);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.getStyleClass().add("topbar");

        // --- Department-Scoped Filter Bar ---
        List<String> secs = new ArrayList<>();
        secs.add("ALL");
        secs.addAll(DatabaseManager.getClassSectionsForDepartment(lockedDept));
        String cachedSec = TeacherPreferenceCache.getLastSection(activeTeacher.teacherId, "ALL");

        ComboBox<String> sectionFilter = new ComboBox<>(FXCollections.observableArrayList(secs));
        sectionFilter.setPrefWidth(160);
        sectionFilter.setValue(secs.contains(cachedSec) ? cachedSec : "ALL");

        TextField searchField = new TextField();
        searchField.setPromptText("Search " + lockedDept + " student by Roll No or Name...");
        searchField.getStyleClass().add("text-field");
        HBox.setHgrow(searchField, Priority.ALWAYS);

        Button refreshBtn = new Button("Refresh");
        refreshBtn.getStyleClass().add("btn-secondary");

        Button exportCsvBtn = new Button("Export CSV");
        exportCsvBtn.getStyleClass().add("btn-secondary");

        Button resetFilterBtn = new Button("All " + lockedDept);
        resetFilterBtn.getStyleClass().add("btn-chip");

        HBox filterBar = new HBox(8, sectionFilter, searchField, refreshBtn, exportCsvBtn, resetFilterBtn);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        Label scopeSummaryLabel = new Label("Loading " + lockedDept + " directory...");
        scopeSummaryLabel.getStyleClass().add("muted-label");
        scopeSummaryLabel.setStyle("-fx-font-weight: bold;");

        // --- Student Directory Table (Period-Wise & Day-Wise Conducted Attendance) ---
        ObservableList<DirectoryTableRow> rows = FXCollections.observableArrayList();
        TableView<DirectoryTableRow> directoryTable = new TableView<>(rows);
        directoryTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(directoryTable, Priority.ALWAYS);

        TableColumn<DirectoryTableRow, String> colRoll = new TableColumn<>("Roll No");
        colRoll.setCellValueFactory(c -> c.getValue().rollNo);

        TableColumn<DirectoryTableRow, String> colName = new TableColumn<>("Student Name");
        colName.setCellValueFactory(c -> c.getValue().name);

        TableColumn<DirectoryTableRow, String> colSec = new TableColumn<>("Class / Section");
        colSec.setCellValueFactory(c -> c.getValue().classSection);

        TableColumn<DirectoryTableRow, String> colPeriod = new TableColumn<>("Period Attendance");
        colPeriod.setCellValueFactory(c -> c.getValue().periodSummary);

        TableColumn<DirectoryTableRow, String> colDay = new TableColumn<>("Day Attendance");
        colDay.setCellValueFactory(c -> c.getValue().daySummary);

        TableColumn<DirectoryTableRow, String> colStand = new TableColumn<>("75% Standing");
        colStand.setCellValueFactory(c -> c.getValue().standing);

        directoryTable.getColumns().addAll(colRoll, colName, colSec, colPeriod, colDay, colStand);

        Label detailTitle = new Label("Individual Student Breakdown (Conducted Sessions Only)");
        detailTitle.getStyleClass().add("section-title");

        TextArea detailArea = new TextArea();
        detailArea.setEditable(false);
        detailArea.setWrapText(true);
        detailArea.setPrefRowCount(4);
        detailArea.getStyleClass().add("output-area");

        directoryTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (newSel != null) {
                detailArea.setText(DatabaseManager.getStudentDetailReport(newSel.getRollNo()));
            }
        });

        Runnable reloadDirectory = () -> {
            String sec = sectionFilter.getValue();
            if (sec != null && !"ALL".equalsIgnoreCase(sec)) {
                TeacherPreferenceCache.setLastSection(activeTeacher.teacherId, sec);
            }
            String q = searchField.getText();
            List<DatabaseManager.StudentDirectoryRow> data = DatabaseManager.getStudentDirectory(lockedDept, sec, q);

            ObservableList<DirectoryTableRow> mapped = FXCollections.observableArrayList();
            int eligibleCount = 0;
            double pctSum = 0.0;
            int loggedStudents = 0;

            for (DatabaseManager.StudentDirectoryRow item : data) {
                mapped.add(new DirectoryTableRow(item));
                if (item.totalConductedPeriods > 0) {
                    loggedStudents++;
                    pctSum += item.periodPercentage;
                    if (item.periodPercentage >= 75.0) {
                        eligibleCount++;
                    }
                }
            }
            rows.setAll(mapped);

            double avgPct = loggedStudents > 0 ? (pctSum / loggedStudents) : 0.0;
            scopeSummaryLabel.setText(String.format(
                    Locale.ROOT,
                    "Dept: %s  |  Section: %s  |  Students: %d  |  Eligible (>=75%%): %d  |  Avg Period Attendance: %.1f%%",
                    lockedDept,
                    sec == null ? "ALL" : sec,
                    mapped.size(),
                    eligibleCount,
                    avgPct
            ));

            DirectoryTableRow selected = directoryTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                detailArea.setText(DatabaseManager.getStudentDetailReport(selected.getRollNo()));
            } else if (!mapped.isEmpty()) {
                detailArea.setText(DatabaseManager.getStudentDetailReport(mapped.get(0).getRollNo()));
            } else {
                detailArea.setText("No " + lockedDept + " students match the current filter.");
            }
        };

        reloadDirectory.run();

        exportCsvBtn.setOnAction(e -> {
            String csvContent = DatabaseManager.exportStudentDirectoryCsv(
                    lockedDept,
                    sectionFilter.getValue(),
                    searchField.getText()
            );
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Export " + lockedDept + " Attendance CSV");
            chooser.setInitialFileName(lockedDept.toLowerCase(Locale.ROOT) + "_attendance.csv");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files (*.csv)", "*.csv"));

            File chosen = chooser.showSaveDialog(stage);
            File target = (chosen != null) ? chosen : new File(lockedDept.toLowerCase(Locale.ROOT) + "_attendance.csv");

            try {
                Files.writeString(target.toPath(), csvContent, StandardCharsets.UTF_8);
                scopeSummaryLabel.setText("Exported CSV to: " + target.getAbsolutePath());
            } catch (IOException ex) {
                scopeSummaryLabel.setText("CSV export failed: " + ex.getMessage());
            }
        });

        sectionFilter.setOnAction(e -> reloadDirectory.run());
        searchField.textProperty().addListener((obs, oldVal, newVal) -> reloadDirectory.run());
        refreshBtn.setOnAction(e -> reloadDirectory.run());
        resetFilterBtn.setOnAction(e -> {
            sectionFilter.setValue("ALL");
            searchField.clear();
            reloadDirectory.run();
        });

        launchQrBtn.setOnAction(e -> {
            try {
                Stage sessionStage = new Stage();
                new ClassSessionWindow(activeTeacher).start(sessionStage);
                stage.close();
            } catch (Exception ex) {
                scopeSummaryLabel.setText("Could not open Live QR Session: " + ex.getMessage());
            }
        });

        signOutBtn.setOnAction(e -> {
            try {
                Stage launcherStage = new Stage();
                new RoleLauncherWindow().start(launcherStage);
                stage.close();
            } catch (Exception ex) {
                scopeSummaryLabel.setText("Could not return to launcher: " + ex.getMessage());
            }
        });

        VBox mainCard = new VBox(10, filterBar, scopeSummaryLabel, directoryTable, detailTitle, detailArea);
        mainCard.getStyleClass().add("card");
        VBox.setVgrow(mainCard, Priority.ALWAYS);

        VBox body = new VBox(14, mainCard);
        body.setPadding(new Insets(18, 22, 22, 22));
        VBox.setVgrow(body, Priority.ALWAYS);

        VBox shell = new VBox(topBar, body);
        shell.getStyleClass().add("root-bg");

        Scene scene = new Scene(shell, 940, 720);
        URL cssUrl = FacultyHomeWindow.class.getResource("/styles/app.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }

        stage.setScene(scene);
        stage.setMinWidth(740);
        stage.setMinHeight(560);
        stage.centerOnScreen();
        stage.show();
    }
}
