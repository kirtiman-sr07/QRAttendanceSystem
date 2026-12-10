package com.qrattendance.gui;

import com.qrattendance.db.DatabaseManager;
import com.qrattendance.server.WebServer;
import com.qrattendance.util.AppConfig;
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
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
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
        Button backToAppsBtn = new Button("← Apps");
        backToAppsBtn.getStyleClass().add("btn-secondary");
        backToAppsBtn.setVisible(false);
        backToAppsBtn.setManaged(false);

        Label title = new Label(lockedDept + " Faculty Portal");
        title.getStyleClass().add("app-title");

        Label subtitle = new Label(activeTeacher.name + " (" + activeTeacher.teacherId + ")");
        subtitle.getStyleClass().add("app-subtitle");

        VBox titleBox = new VBox(2, title, subtitle);

        Button signOutBtn = new Button("Sign Out");
        signOutBtn.getStyleClass().add("btn-secondary");

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);

        HBox topBar = new HBox(10, backToAppsBtn, titleBox, topSpacer, signOutBtn);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.getStyleClass().add("topbar");

        // --- Student Directory View (Opened on Tile Click) ---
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

        VBox directoryView = new VBox(10, filterBar, scopeSummaryLabel, directoryTable, detailTitle, detailArea);
        directoryView.getStyleClass().add("card");
        directoryView.setVisible(false);
        directoryView.setManaged(false);
        VBox.setVgrow(directoryView, Priority.ALWAYS);

        // --- App Launcher Grid View (Default Entry Screen) ---
        Label launcherHeading = new Label("Workspace Apps");
        launcherHeading.getStyleClass().add("section-title");

        Label launcherSub = new Label("Select a tool to manage classes, view student attendance, or share the student portal.");
        launcherSub.getStyleClass().add("muted-label");

        Label statusBanner = new Label();
        statusBanner.getStyleClass().add("muted-label");

        GridPane appGrid = new GridPane();
        appGrid.setHgap(16);
        appGrid.setVgap(16);

        ColumnConstraints col1 = new ColumnConstraints();
        col1.setPercentWidth(50);
        ColumnConstraints col2 = new ColumnConstraints();
        col2.setPercentWidth(50);
        appGrid.getColumnConstraints().addAll(col1, col2);

        VBox tileLiveQr = buildAppTile(
                "Live QR Classroom",
                "Start a class session, generate an auto-refreshing QR code, and track live check-ins.",
                "Open Classroom",
                true,
                () -> {
                    try {
                        Stage sessionStage = new Stage();
                        new ClassSessionWindow(activeTeacher).start(sessionStage);
                        stage.close();
                    } catch (Exception ex) {
                        statusBanner.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
                        statusBanner.setText("Could not open Live QR Session: " + ex.getMessage());
                    }
                }
        );

        VBox launcherView = new VBox(16, launcherHeading, launcherSub, appGrid, statusBanner);
        launcherView.setPadding(new Insets(8, 0, 0, 0));

        VBox tileStudentOverview = buildAppTile(
                "Student Attendance Overview",
                "Browse " + lockedDept + " student records, 75% eligibility standing, and CSV reports.",
                "Open Overview",
                false,
                () -> {
                    reloadDirectory.run();
                    launcherView.setVisible(false);
                    launcherView.setManaged(false);
                    directoryView.setVisible(true);
                    directoryView.setManaged(true);
                    backToAppsBtn.setVisible(true);
                    backToAppsBtn.setManaged(true);
                }
        );

        VBox tileStudentPortal = buildAppTile(
                "Student Web Portal",
                "Copy the student check-in link so students can log in and scan the session QR code.",
                "Copy Student Link",
                false,
                () -> {
                    String url = "http://localhost:" + AppConfig.getServerPort() + "/login";
                    ClipboardContent content = new ClipboardContent();
                    content.putString(url);
                    Clipboard.getSystemClipboard().setContent(content);
                    statusBanner.setStyle("-fx-text-fill: #059669; -fx-font-weight: bold;");
                    statusBanner.setText("Student portal link copied to clipboard.");
                }
        );

        VBox tileHodAdmin = buildAppTile(
                "HOD / Admin Console",
                "Manage college periods, audit overrides, approve password resets, and review sessions.",
                "Open Console",
                false,
                HodAdminWindow::openLoginWindow
        );

        appGrid.add(tileLiveQr, 0, 0);
        appGrid.add(tileStudentOverview, 1, 0);
        appGrid.add(tileStudentPortal, 0, 1);
        appGrid.add(tileHodAdmin, 1, 1);

        backToAppsBtn.setOnAction(e -> {
            directoryView.setVisible(false);
            directoryView.setManaged(false);
            launcherView.setVisible(true);
            launcherView.setManaged(true);
            backToAppsBtn.setVisible(false);
            backToAppsBtn.setManaged(false);
        });

        signOutBtn.setOnAction(e -> {
            try {
                Stage launcherStage = new Stage();
                new RoleLauncherWindow().start(launcherStage);
                stage.close();
            } catch (Exception ex) {
                statusBanner.setStyle("-fx-text-fill: #dc2626;");
                statusBanner.setText("Could not return to launcher: " + ex.getMessage());
            }
        });

        StackPane centerStack = new StackPane(launcherView, directoryView);
        StackPane.setAlignment(launcherView, Pos.TOP_CENTER);
        VBox.setVgrow(centerStack, Priority.ALWAYS);

        VBox body = new VBox(14, centerStack);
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

    private static VBox buildAppTile(String heading, String description, String actionText, boolean primary, Runnable onClick) {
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
