package com.qrattendance.gui;

import com.qrattendance.db.DatabaseManager;
import com.qrattendance.server.WebServer;
import javafx.beans.property.SimpleIntegerProperty;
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
        private final SimpleStringProperty department;
        private final SimpleStringProperty classSection;
        private final SimpleStringProperty attendanceSummary;
        private final SimpleIntegerProperty attendedCount;
        private final SimpleIntegerProperty totalCount;
        private final SimpleStringProperty standing;

        public DirectoryTableRow(DatabaseManager.StudentDirectoryRow r) {
            this.rollNo = new SimpleStringProperty(r.rollNo);
            this.name = new SimpleStringProperty(r.name);
            this.department = new SimpleStringProperty(r.department);
            this.classSection = new SimpleStringProperty(r.classSection);
            this.attendedCount = new SimpleIntegerProperty(r.attendedClasses);
            this.totalCount = new SimpleIntegerProperty(r.totalClasses);
            this.attendanceSummary = new SimpleStringProperty(
                    String.format(Locale.ROOT, "%d/%d (%.1f%%)", r.attendedClasses, r.totalClasses, r.attendancePercentage)
            );
            this.standing = new SimpleStringProperty(r.standing);
        }

        public String getRollNo() { return rollNo.get(); }
        public String getName() { return name.get(); }
        public String getDepartment() { return department.get(); }
        public String getClassSection() { return classSection.get(); }
        public String getAttendanceSummary() { return attendanceSummary.get(); }
        public int getAttendedCount() { return attendedCount.get(); }
        public int getTotalCount() { return totalCount.get(); }
        public String getStanding() { return standing.get(); }
    }

    public static void openForTeacher(Stage stage, DatabaseManager.TeacherInfo teacher) {
        DatabaseManager.initializeDatabase();
        WebServer.startServer();

        DatabaseManager.TeacherInfo activeTeacher = (teacher != null)
                ? teacher
                : new DatabaseManager.TeacherInfo("TCH001", "Faculty Instructor", "BCA");

        stage.setTitle("QRAttendance — Faculty Home Portal");

        // --- Top Bar ---
        Label title = new Label("Faculty Home Portal");
        title.getStyleClass().add("app-title");

        Label subtitle = new Label(
                activeTeacher.name + " (" + activeTeacher.teacherId + ") • Dept: " + activeTeacher.department
        );
        subtitle.getStyleClass().add("app-subtitle");

        VBox titleBox = new VBox(2, title, subtitle);

        Button launchQrBtn = new Button("Start Live QR Session");
        launchQrBtn.getStyleClass().add("btn-primary");

        Button hodBtn = new Button("HOD / Admin");
        hodBtn.getStyleClass().add("btn-secondary");
        hodBtn.setOnAction(e -> HodAdminWindow.openLoginWindow());

        Button signOutBtn = new Button("Sign Out");
        signOutBtn.getStyleClass().add("btn-secondary");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox topBar = new HBox(10, titleBox, spacer, launchQrBtn, hodBtn, signOutBtn);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.getStyleClass().add("topbar");

        // --- Scope Filter Bar (Department / Class-Section / Individual) ---
        List<String> allDepts = DatabaseManager.getAllDepartments();
        List<String> deptOptions = new ArrayList<>();
        deptOptions.add("ALL");
        deptOptions.addAll(allDepts);

        ComboBox<String> deptFilter = new ComboBox<>(FXCollections.observableArrayList(deptOptions));
        String teacherDept = (activeTeacher.department != null && !activeTeacher.department.isBlank())
                ? activeTeacher.department.trim().toUpperCase(Locale.ROOT)
                : "ALL";
        deptFilter.setValue(deptFilter.getItems().contains(teacherDept) ? teacherDept : "ALL");

        ComboBox<String> sectionFilter = new ComboBox<>();
        sectionFilter.setPrefWidth(165);

        TextField searchField = new TextField();
        searchField.setPromptText("Individual search: Roll No or Name...");
        searchField.getStyleClass().add("text-field");
        HBox.setHgrow(searchField, Priority.ALWAYS);

        Button refreshBtn = new Button("Refresh");
        refreshBtn.getStyleClass().add("btn-secondary");

        Button exportCsvBtn = new Button("Export CSV");
        exportCsvBtn.getStyleClass().add("btn-secondary");

        Button clearBtn = new Button("All College");
        clearBtn.getStyleClass().add("btn-chip");

        HBox filterBar = new HBox(8, deptFilter, sectionFilter, searchField, refreshBtn, exportCsvBtn, clearBtn);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        // --- Scope Summary Strip ---
        Label scopeSummaryLabel = new Label("Showing students...");
        scopeSummaryLabel.getStyleClass().add("muted-label");
        scopeSummaryLabel.setStyle("-fx-font-weight: bold;");

        // --- Student Directory Table ---
        ObservableList<DirectoryTableRow> rows = FXCollections.observableArrayList();
        TableView<DirectoryTableRow> directoryTable = new TableView<>(rows);
        directoryTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(directoryTable, Priority.ALWAYS);

        TableColumn<DirectoryTableRow, String> colRoll = new TableColumn<>("Roll No");
        colRoll.setCellValueFactory(c -> c.getValue().rollNo);

        TableColumn<DirectoryTableRow, String> colName = new TableColumn<>("Student Name");
        colName.setCellValueFactory(c -> c.getValue().name);

        TableColumn<DirectoryTableRow, String> colDept = new TableColumn<>("Department");
        colDept.setCellValueFactory(c -> c.getValue().department);

        TableColumn<DirectoryTableRow, String> colSec = new TableColumn<>("Class / Section");
        colSec.setCellValueFactory(c -> c.getValue().classSection);

        TableColumn<DirectoryTableRow, String> colAtt = new TableColumn<>("Attendance");
        colAtt.setCellValueFactory(c -> c.getValue().attendanceSummary);

        TableColumn<DirectoryTableRow, String> colStand = new TableColumn<>("75% Standing");
        colStand.setCellValueFactory(c -> c.getValue().standing);

        directoryTable.getColumns().addAll(colRoll, colName, colDept, colSec, colAtt, colStand);

        // --- Individual Student Detail & Session Lifecycle History ---
        Label detailTitle = new Label("Individual Student Record");
        detailTitle.getStyleClass().add("section-title");

        TextArea detailArea = new TextArea();
        detailArea.setEditable(false);
        detailArea.setWrapText(true);
        detailArea.setPrefRowCount(4);
        detailArea.getStyleClass().add("output-area");
        detailArea.setText("Click any student row above to view individual attendance percentage and subject breakdown.");

        Label historyTitle = new Label("Session Lifecycle History (ACTIVE / ENDED)");
        historyTitle.getStyleClass().add("section-title");

        TextArea historyArea = new TextArea();
        historyArea.setEditable(false);
        historyArea.setWrapText(true);
        historyArea.setPrefRowCount(4);
        historyArea.getStyleClass().add("output-area");

        directoryTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (newSel != null) {
                detailArea.setText(DatabaseManager.getStudentDetailReport(newSel.getRollNo()));
            }
        });

        Runnable reloadSectionsForDept = () -> {
            String selectedDept = deptFilter.getValue();
            List<String> secs = new ArrayList<>();
            secs.add("ALL");
            secs.addAll(DatabaseManager.getClassSectionsForDepartment(selectedDept));
            String currentSec = sectionFilter.getValue();
            sectionFilter.setItems(FXCollections.observableArrayList(secs));
            if (currentSec != null && secs.contains(currentSec)) {
                sectionFilter.setValue(currentSec);
            } else {
                sectionFilter.setValue("ALL");
            }
        };

        Runnable reloadDirectory = () -> {
            String d = deptFilter.getValue();
            String s = sectionFilter.getValue();
            String q = searchField.getText();
            List<DatabaseManager.StudentDirectoryRow> data = DatabaseManager.getStudentDirectory(d, s, q);

            ObservableList<DirectoryTableRow> mapped = FXCollections.observableArrayList();
            int eligibleCount = 0;
            double pctSum = 0.0;
            int loggedStudents = 0;

            for (DatabaseManager.StudentDirectoryRow item : data) {
                mapped.add(new DirectoryTableRow(item));
                if (item.totalClasses > 0) {
                    loggedStudents++;
                    pctSum += item.attendancePercentage;
                    if (item.attendancePercentage >= 75.0) {
                        eligibleCount++;
                    }
                }
            }
            rows.setAll(mapped);

            double avgPct = loggedStudents > 0 ? (pctSum / loggedStudents) : 0.0;
            scopeSummaryLabel.setText(String.format(
                    Locale.ROOT,
                    "Scope [Dept: %s • Section: %s]  |  Students: %d  |  Eligible (>=75%%): %d  |  Avg Attendance: %.1f%%",
                    d == null ? "ALL" : d,
                    s == null ? "ALL" : s,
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
                detailArea.setText("No students match the current Department / Class / Search filter.");
            }

            historyArea.setText(DatabaseManager.getSessionHistorySummary());
        };

        reloadSectionsForDept.run();
        reloadDirectory.run();

        exportCsvBtn.setOnAction(e -> {
            String csvContent = DatabaseManager.exportStudentDirectoryCsv(
                    deptFilter.getValue(),
                    sectionFilter.getValue(),
                    searchField.getText()
            );

            FileChooser chooser = new FileChooser();
            chooser.setTitle("Export Attendance Directory CSV");
            chooser.setInitialFileName("attendance_directory.csv");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files (*.csv)", "*.csv"));

            File chosen = chooser.showSaveDialog(stage);
            File target = (chosen != null) ? chosen : new File("attendance_directory.csv");

            try {
                Files.writeString(target.toPath(), csvContent, StandardCharsets.UTF_8);
                scopeSummaryLabel.setText("Exported CSV to: " + target.getAbsolutePath());
            } catch (IOException ex) {
                scopeSummaryLabel.setText("CSV export failed: " + ex.getMessage());
            }
        });

        deptFilter.setOnAction(e -> {
            reloadSectionsForDept.run();
            reloadDirectory.run();
        });
        sectionFilter.setOnAction(e -> reloadDirectory.run());
        searchField.textProperty().addListener((obs, oldVal, newVal) -> reloadDirectory.run());
        refreshBtn.setOnAction(e -> reloadDirectory.run());
        clearBtn.setOnAction(e -> {
            deptFilter.setValue("ALL");
            reloadSectionsForDept.run();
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
                scopeSummaryLabel.setText("Could not launch QR session window: " + ex.getMessage());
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

        VBox directoryCard = new VBox(
                10,
                filterBar,
                scopeSummaryLabel,
                directoryTable,
                detailTitle,
                detailArea,
                historyTitle,
                historyArea
        );
        directoryCard.getStyleClass().add("card");
        VBox.setVgrow(directoryCard, Priority.ALWAYS);

        VBox body = new VBox(14, directoryCard);
        body.setPadding(new Insets(18, 22, 22, 22));
        VBox.setVgrow(body, Priority.ALWAYS);

        VBox shell = new VBox(topBar, body);
        shell.getStyleClass().add("root-bg");

        Scene scene = new Scene(shell, 960, 760);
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
