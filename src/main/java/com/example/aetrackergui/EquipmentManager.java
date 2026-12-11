/* =============================================================================================
EQUIPMENT MANAGER:
    - Logic layer between the GUI and the database
    - Validates records, blocks duplicate IDs, and calculates maintenance priority
    - Every add, update, and delete goes straight to the SQLite database
    - Methods return values instead of printing so the GUI decides what to show
============================================================================================= */
package com.example.aetrackergui;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;

public class EquipmentManager {

    // Private
    // =========================================================================================
    private final InputValidator validator;

    // Messages for rows skipped by the last getAllRecords()
    private final ArrayList<String> loadErrors;

    // Stays null until connect() works
    private EquipmentDatabase database;
    private String databasePath = "";

    // Check every field (for add, update, and rows read from the database)
    private boolean isValidRecord(EquipmentRecord record) {
        return record != null &&
                validator.isValidId(record.getEquipmentId()) &&
                validator.isValidText(record.getEquipmentName()) &&
                validator.isValidText(record.getEquipmentType()) &&
                validator.isNextAfterLast(record.getLastInspection(), record.getNextInspection()) &&
                validator.isValidStatus(record.getStatus()) &&
                validator.isValidCriticality(record.getCriticalityLevel());
    }

    // Public
    // =========================================================================================
    public EquipmentManager() {
        validator = new InputValidator();
        loadErrors = new ArrayList<>();
    }

    // Connect
    // =========================================================================================

    // Connect to the SQLite file the user picked and return its row count
    // Throws FileNotFoundException for a blank path, missing file, or folder
    // Throws SQLException if it isn't a SQLite file or has no Equipment table
    public int connect(String filePath) throws IOException, SQLException {
        if (filePath == null || filePath.trim().isEmpty()) {
            throw new FileNotFoundException("Database file name cannot be blank.");
        }

        // Check the file exists first
        // (SQLite would create a new empty database for a mistyped path)
        File file = new File(filePath.trim());
        if (!file.isFile()) {
            throw new FileNotFoundException("Database file not found: " + file.getAbsolutePath());
        }

        EquipmentDatabase newDatabase = new EquipmentDatabase(file.getAbsolutePath());
        int count;
        try {
            count = newDatabase.countRecords();
        } catch (SQLException e) {
            throw new SQLException("\"" + file.getName() + "\" is not a valid equipment database. "
                    + "Choose a SQLite file that has an Equipment table.\n(Details: " + e.getMessage() + ")", e);
        }

        // Only switch databases once the new one is known to work
        database = newDatabase;
        databasePath = file.getAbsolutePath();
        return count;
    }

    public boolean isConnected() { return database != null; }

    public String getDatabasePath() { return databasePath; }

    // Read
    // =========================================================================================

    // Every valid record (invalid rows are skipped, reasons are in getLoadErrors())
    public ArrayList<EquipmentRecord> getAllRecords() throws SQLException {
        loadErrors.clear();
        ArrayList<EquipmentRecord> valid = new ArrayList<>();
        if (!isConnected()) { return valid; }

        for (EquipmentRecord record : database.getAllRecords()) {
            if (isValidRecord(record)) {
                valid.add(record);
            } else {
                loadErrors.add("ID " + record.getEquipmentId() + ": skipped because one or more fields are invalid");
            }
        }
        loadErrors.addAll(database.getReadErrors());
        return valid;
    }

    // Skipped row messages
    public ArrayList<String> getLoadErrors() { return new ArrayList<>(loadErrors); }

    public int getRecordCount() throws SQLException { return getAllRecords().size(); }

    // Find ID (null if not found)
    public EquipmentRecord findById(int id) throws SQLException {
        if (!isConnected()) { return null; }
        return database.findById(id);
    }

    // Check ID
    public boolean idExists(int id) throws SQLException { return findById(id) != null; }

    // Create
    // =========================================================================================

    // Add the record if it's valid and the ID isn't taken
    public boolean addRecord(EquipmentRecord record) throws SQLException {
        if (!isConnected() || !isValidRecord(record) || idExists(record.getEquipmentId())) {
            return false;
        }
        return database.insertRecord(record);
    }

    // Update
    // =========================================================================================

    // Replace the record with this ID (any field can change, including the ID)
    // False if the ID isn't found, the new ID is taken, or a field is invalid
    public boolean updateRecord(int id, EquipmentRecord updatedRecord) throws SQLException {
        if (!isConnected() || findById(id) == null || !isValidRecord(updatedRecord)) {
            return false;
        }

        int newId = updatedRecord.getEquipmentId();
        if (newId != id && idExists(newId)) { return false; }

        return database.updateRecord(id, updatedRecord);
    }

    // Delete
    // =========================================================================================

    // False if the ID wasn't found
    public boolean deleteRecord(int id) throws SQLException {
        if (!isConnected()) { return false; }
        return database.deleteRecord(id);
    }

    // Calc Priority (custom action)
    // =========================================================================================

    // Days in the inspection window (last -> next)
    public long getDaysBetween(EquipmentRecord record) {
        return ChronoUnit.DAYS.between(record.getLastInspection(), record.getNextInspection());
    }

    // Days until the next inspection (negative = overdue)
    public long getDaysLeft(EquipmentRecord record, LocalDate today) {
        return ChronoUnit.DAYS.between(today, record.getNextInspection());
    }

    // % left = days left / days between * 100
    // score  = % left / criticality
    // Lower score = more urgent, below 0 = overdue
    // Returns NaN if there's no record or the dates are bad
    public double calculateScore(EquipmentRecord record, LocalDate today) {
        if (record == null) { return Double.NaN; }

        long daysBetween = getDaysBetween(record);

        // Backup check to avoid dividing by zero
        if (daysBetween <= 0) { return Double.NaN; }

        double percentLeft = (double) getDaysLeft(record, today) / daysBetween * 100;
        return percentLeft / record.getCriticalityLevel();
    }

    // Score for this ID using today's date
    public double calculatePriority(int id) throws SQLException {
        return calculatePriority(id, LocalDate.now());
    }

    // Takes a date so tests can use a fixed date and always get the same answer
    public double calculatePriority(int id, LocalDate today) throws SQLException {
        return calculateScore(findById(id), today);
    }

    // Score to priority level
    public String getPriorityLevel(double score) {
        if (Double.isNaN(score)) {
            return "Unknown";
        } else if (score < 0) {
            return "Overdue";
        } else if (score < 10) {
            return "High";
        } else if (score < 25) {
            return "Medium";
        } else {
            return "Low";
        }
    }
}
