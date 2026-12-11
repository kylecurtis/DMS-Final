/* =============================================================================================
MAIN WINDOW:
    - Main screen: database connection and search on top, table in the middle,
      buttons and a status line on the bottom
    - The table reloads from the database after every change
    - Every button goes through runSafely() so an error shows a message instead of crashing
    - Button actions return true/false (only the JavaFX event lambdas are void)
============================================================================================= */
package com.example.aetrackergui;

import javafx.application.Platform;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Optional;

public class MainWindow {

    // Private
    // =========================================================================================

    // A button action: true if it finished, can throw (ex: database error)
    private interface Action {
        boolean run() throws Exception;
    }

    private final EquipmentManager manager;
    private final Stage stage;
    private final String windowTitle = "Aerospace Equipment Maintenance Tracker";

    // The table shows whatever is in tableData
    private final ObservableList<EquipmentRecord> tableData = FXCollections.observableArrayList();
    private final TableView<EquipmentRecord> table = new TableView<>(tableData);

    private final TextField databasePathField = new TextField();
    private final TextField searchField = new TextField();
    private final Label statusLabel = new Label("Connect to a database to get started.");
    private final DateTimeFormatter displayFormat = DateTimeFormatter.ofPattern("MM/dd/yyyy");

    // Helpers
    // -----------------------------------------------------------------------------------------

    // Run a button's action and turn any error into a message
    private boolean runSafely(Action action) {
        try {
            return action.run();
        } catch (SQLException e) {
            return showError("Database error", "The database could not complete the request.\n" + e.getMessage());
        } catch (Exception e) {
            return showError("Something went wrong", "The action could not be completed.\n" + e.getMessage());
        }
    }

    // Make a button that runs its action through runSafely()
    private Button makeButton(String text, Action action) {
        Button button = new Button(text);
        button.setOnAction(event -> runSafely(action));
        return button;
    }

    // Error pop-up (returns false so actions can "return showError(...)")
    private boolean showError(String header, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(stage);
        alert.setTitle("Error");
        alert.setHeaderText(header);
        alert.setContentText(message);
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);   // don't cut off long messages
        alert.showAndWait();
        return false;
    }

    // Info pop-up (returns true)
    private boolean showInfo(String header, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.initOwner(stage);
        alert.setTitle("Information");
        alert.setHeaderText(header);
        alert.setContentText(message);
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        alert.showAndWait();
        return true;
    }

    // OK/Cancel pop-up (true only if the user clicks OK)
    private boolean confirm(String header, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.initOwner(stage);
        alert.setTitle("Please Confirm");
        alert.setHeaderText(header);
        alert.setContentText(message);
        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == ButtonType.OK;
    }

    // True if connected, otherwise shows a message
    private boolean requireConnection() {
        if (manager.isConnected()) {
            return true;
        }
        return showError("No database connected",
                "Connect to a database first: type the path to the .db file (or click Browse...), then click Connect.");
    }

    // Selected row (shows an error and returns null if nothing is selected)
    private EquipmentRecord getSelectedRecord(String action) {
        EquipmentRecord selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("No record selected", "Click a record in the table first, then " + action + ".");
        }
        return selected;
    }

    // Select the row with this ID (rows are new objects after a reload, so match by ID)
    private boolean selectById(int id) {
        for (EquipmentRecord record : tableData) {
            if (record.getEquipmentId() == id) {
                table.getSelectionModel().select(record);
                table.scrollTo(record);
                return true;
            }
        }
        return false;
    }

    // Match on exact ID, or part of the name, type, or status
    private boolean matchesSearch(EquipmentRecord record, String text) {
        if (text.isEmpty()) {
            return true;
        }
        String lower = text.toLowerCase();
        return String.valueOf(record.getEquipmentId()).equals(text)
                || record.getEquipmentName().toLowerCase().contains(lower)
                || record.getEquipmentType().toLowerCase().contains(lower)
                || record.getStatus().toLowerCase().contains(lower);
    }

    // Reload the table from the database (keeps the search) and return the row count
    private int refreshTable() throws SQLException {
        String search = searchField.getText().trim();
        ArrayList<EquipmentRecord> shown = new ArrayList<>();
        for (EquipmentRecord record : manager.getAllRecords()) {
            if (matchesSearch(record, search)) {
                shown.add(record);
            }
        }
        tableData.setAll(shown);
        return shown.size();
    }

    // Priority score rounded to 1 decimal for the table
    private double roundedPriority(EquipmentRecord record) {
        return Math.round(manager.calculateScore(record, LocalDate.now()) * 10) / 10.0;
    }

    // Layout
    // -----------------------------------------------------------------------------------------

    // Build the table (each column pulls one value from the record)
    private TableView<EquipmentRecord> buildTable() {
        TableColumn<EquipmentRecord, Number> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(row -> new SimpleIntegerProperty(row.getValue().getEquipmentId()));

        TableColumn<EquipmentRecord, String> nameCol = new TableColumn<>("Name");
        nameCol.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getEquipmentName()));

        TableColumn<EquipmentRecord, String> typeCol = new TableColumn<>("Type");
        typeCol.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getEquipmentType()));

        TableColumn<EquipmentRecord, String> lastCol = new TableColumn<>("Last Inspection");
        lastCol.setCellValueFactory(row -> new SimpleStringProperty(
                row.getValue().getLastInspection().format(displayFormat)));

        TableColumn<EquipmentRecord, String> nextCol = new TableColumn<>("Next Inspection");
        nextCol.setCellValueFactory(row -> new SimpleStringProperty(
                row.getValue().getNextInspection().format(displayFormat)));

        TableColumn<EquipmentRecord, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getStatus()));

        TableColumn<EquipmentRecord, Number> critCol = new TableColumn<>("Criticality");
        critCol.setCellValueFactory(row -> new SimpleIntegerProperty(row.getValue().getCriticalityLevel()));

        // Custom action shown for every record
        TableColumn<EquipmentRecord, Number> scoreCol = new TableColumn<>("Priority Score");
        scoreCol.setCellValueFactory(row -> new SimpleDoubleProperty(roundedPriority(row.getValue())));

        TableColumn<EquipmentRecord, String> levelCol = new TableColumn<>("Priority Level");
        levelCol.setCellValueFactory(row -> new SimpleStringProperty(
                manager.getPriorityLevel(manager.calculateScore(row.getValue(), LocalDate.now()))));

        table.getColumns().add(idCol);
        table.getColumns().add(nameCol);
        table.getColumns().add(typeCol);
        table.getColumns().add(lastCol);
        table.getColumns().add(nextCol);
        table.getColumns().add(statusCol);
        table.getColumns().add(critCol);
        table.getColumns().add(scoreCol);
        table.getColumns().add(levelCol);

        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPlaceholder(new Label("No records to display. Connect to a database (type the path or click Browse...)."));
        return table;
    }

    // Button actions (true if finished)
    // -----------------------------------------------------------------------------------------

    // READ: connect to the database in the text box and show its records
    private boolean connectToDatabase() throws SQLException {
        // Remove quotes from Windows "Copy as path"
        String path = databasePathField.getText().replace("\"", "").trim();

        try {
            manager.connect(path);
        } catch (IOException | SQLException e) {
            // Blank path, missing file, folder, not a SQLite file, or no Equipment table
            return showError("Could not connect to database", e.getMessage());
        }

        searchField.clear();
        int shown = refreshTable();
        String fileName = new File(manager.getDatabasePath()).getName();
        stage.setTitle(windowTitle + " - " + fileName);

        String message = "Connected to " + manager.getDatabasePath() + ". Showing " + shown + " record(s).";
        statusLabel.setText(message);

        ArrayList<String> errors = manager.getLoadErrors();
        if (errors.isEmpty()) {
            return showInfo("Connected to " + fileName, message);
        }
        return showInfo("Connected (some rows skipped)",
                message + "\n\nSkipped " + errors.size() + " row(s):\n" + String.join("\n", errors));
    }

    // READ: pick the database with a file browser, then connect
    private boolean browseForDatabase() throws SQLException {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose an equipment database");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("SQLite databases (*.db, *.sqlite, *.sqlite3)", "*.db", "*.sqlite", "*.sqlite3"));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("All files", "*.*"));

        File startFolder = new File(System.getProperty("user.dir"));
        if (startFolder.isDirectory()) {
            chooser.setInitialDirectory(startFolder);
        }

        File chosen = chooser.showOpenDialog(stage);
        if (chosen == null) {
            return false;   // nothing was picked
        }
        databasePathField.setText(chosen.getAbsolutePath());
        return connectToDatabase();
    }

    // Show only the records that match the search box
    private boolean search() throws SQLException {
        if (!requireConnection()) {
            return false;
        }
        int shown = refreshTable();
        statusLabel.setText(shown + " record(s) match \"" + searchField.getText().trim() + "\".");
        return true;
    }

    // Clear the search and show everything
    private boolean showAll() throws SQLException {
        if (!requireConnection()) {
            return false;
        }
        searchField.clear();
        int shown = refreshTable();
        statusLabel.setText("Showing all " + shown + " record(s) from the database.");
        return true;
    }

    // CREATE: open a blank form and save the new record
    private boolean addEquipment() throws SQLException {
        if (!requireConnection()) {
            return false;
        }

        EquipmentForm form = new EquipmentForm(manager, null, stage);
        Optional<EquipmentRecord> result = form.showAndWait();
        if (result.isEmpty()) {
            statusLabel.setText("Add cancelled.");
            return false;
        }

        EquipmentRecord record = result.get();
        if (!manager.addRecord(record)) {
            return showError("Could not add record", "Check that the ID isn't already used and every field is valid.");
        }

        searchField.clear();
        refreshTable();
        selectById(record.getEquipmentId());
        statusLabel.setText("Added to database: " + record);
        return true;
    }

    // UPDATE: open the form with the selected record (any field can change)
    private boolean editEquipment() throws SQLException {
        if (!requireConnection()) {
            return false;
        }
        EquipmentRecord selected = getSelectedRecord("click Edit Selected");
        if (selected == null) {
            return false;
        }

        EquipmentForm form = new EquipmentForm(manager, selected, stage);
        Optional<EquipmentRecord> result = form.showAndWait();
        if (result.isEmpty()) {
            statusLabel.setText("Edit cancelled.");
            return false;
        }

        EquipmentRecord updated = result.get();
        if (!manager.updateRecord(selected.getEquipmentId(), updated)) {
            return showError("Could not update record", "Check that the ID isn't already used and every field is valid.");
        }

        refreshTable();
        selectById(updated.getEquipmentId());
        statusLabel.setText("Updated in database: " + updated);
        return true;
    }

    // DELETE: remove the selected record after the user confirms
    private boolean deleteEquipment() throws SQLException {
        if (!requireConnection()) {
            return false;
        }
        EquipmentRecord selected = getSelectedRecord("click Delete Selected");
        if (selected == null) {
            return false;
        }

        if (!confirm("Delete equipment?", "Delete " + selected.getEquipmentName()
                + " (ID " + selected.getEquipmentId() + ") from the database? This cannot be undone.")) {
            statusLabel.setText("Delete cancelled. Record was kept.");
            return false;
        }

        if (!manager.deleteRecord(selected.getEquipmentId())) {
            refreshTable();
            return showError("Could not delete record", "That record no longer exists in the database.");
        }

        refreshTable();
        statusLabel.setText("Deleted ID " + selected.getEquipmentId() + " from the database. "
                + manager.getRecordCount() + " record(s) remaining.");
        return true;
    }

    // CUSTOM ACTION: show how the priority score was calculated
    private boolean calculatePriority() throws SQLException {
        if (!requireConnection()) {
            return false;
        }
        EquipmentRecord selected = getSelectedRecord("click Calculate Priority");
        if (selected == null) {
            return false;
        }

        // Get the latest version from the database
        EquipmentRecord record = manager.findById(selected.getEquipmentId());
        if (record == null) {
            refreshTable();
            return showError("Record not found", "That record no longer exists in the database.");
        }

        double score = manager.calculatePriority(record.getEquipmentId());
        if (Double.isNaN(score)) {
            return showError("Could not calculate priority", "This record's inspection dates are invalid.");
        }
        String level = manager.getPriorityLevel(score);

        // Same numbers the manager uses, shown so the user can see the math
        long daysBetween = manager.getDaysBetween(record);
        long daysLeft = manager.getDaysLeft(record, LocalDate.now());
        double percentLeft = (double) daysLeft / daysBetween * 100;
        int criticality = record.getCriticalityLevel();

        String details = String.format(
                "Days between inspections: %d%n"
                        + "Days until next inspection: %d%n"
                        + "Percent of window left: %.1f%%%n"
                        + "Criticality: %d%n%n"
                        + "Score = %.1f / %d = %.1f%n"
                        + "Priority level: %s%n%n"
                        + "(Lower score = more urgent. Below 0 = overdue.)",
                daysBetween, daysLeft, percentLeft, criticality,
                percentLeft, criticality, score, level);

        statusLabel.setText(record.getEquipmentName() + " priority: "
                + String.format("%.1f", score) + " (" + level + ")");
        return showInfo("Priority for " + record.getEquipmentName()
                + " (ID " + record.getEquipmentId() + ")", details);
    }

    // Ask before closing (used by the Exit button and the window's X)
    private boolean confirmExit() {
        return confirm("Exit program?", "Are you sure you want to exit? "
                + "All changes are already saved to the database.");
    }

    private boolean exitApplication() {
        if (!confirmExit()) {
            return false;
        }
        Platform.exit();
        return true;
    }

    // Public
    // =========================================================================================
    public MainWindow(EquipmentManager manager, Stage stage) {
        this.manager = manager;
        this.stage = stage;
    }

    // Build the window: top (title, database, search), center (table), bottom (buttons, status)
    public Scene buildScene() {
        Label title = new Label(windowTitle);
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        // Database row (Enter also connects)
        databasePathField.setPromptText("Path to SQLite database (example: equipment.db)");
        databasePathField.setOnAction(event -> runSafely(this::connectToDatabase));
        HBox.setHgrow(databasePathField, Priority.ALWAYS);
        HBox databaseRow = new HBox(8, new Label("Database file:"), databasePathField,
                makeButton("Browse...", this::browseForDatabase),
                makeButton("Connect", this::connectToDatabase));
        databaseRow.setAlignment(Pos.CENTER_LEFT);

        // Search row (Enter also searches)
        searchField.setPromptText("Search by ID, name, type, or status");
        searchField.setOnAction(event -> runSafely(this::search));
        HBox.setHgrow(searchField, Priority.ALWAYS);
        HBox searchRow = new HBox(8, new Label("Search:"), searchField,
                makeButton("Search", this::search),
                makeButton("Show All", this::showAll));
        searchRow.setAlignment(Pos.CENTER_LEFT);

        VBox top = new VBox(10, title, databaseRow, searchRow);

        // Buttons (the spacer pushes Exit to the right)
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox actionRow = new HBox(8,
                makeButton("Add Equipment", this::addEquipment),
                makeButton("Edit Selected", this::editEquipment),
                makeButton("Delete Selected", this::deleteEquipment),
                makeButton("Calculate Priority", this::calculatePriority),
                spacer,
                makeButton("Exit", this::exitApplication));
        actionRow.setAlignment(Pos.CENTER_LEFT);

        VBox bottom = new VBox(8, actionRow, statusLabel);

        TableView<EquipmentRecord> tableView = buildTable();
        BorderPane.setMargin(tableView, new Insets(10, 0, 10, 0));

        BorderPane root = new BorderPane();
        root.setPadding(new Insets(15));
        root.setTop(top);
        root.setCenter(tableView);
        root.setBottom(bottom);

        // The X button asks for confirmation too
        stage.setOnCloseRequest(event -> {
            if (!confirmExit()) {
                event.consume();   // cancel the close
            }
        });

        return new Scene(root, 1100, 600);
    }
}
