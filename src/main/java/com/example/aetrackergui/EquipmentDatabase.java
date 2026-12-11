/* =============================================================================================
EQUIPMENT DATABASE:
    - The only class that talks to SQLite
    - Runs the SQL on the Equipment table (count, read, insert, update, delete)
    - The file path comes from the user, nothing is hardcoded
    - Uses PreparedStatement (? placeholders) for every query
    - Dates are saved as yyyy-MM-dd text since SQLite has no date type
============================================================================================= */
package com.example.aetrackergui;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;

public class EquipmentDatabase {

    // Private
    // =========================================================================================
    private final String connectionUrl;

    // Rows skipped by the last getAllRecords() (bad date)
    private final ArrayList<String> readErrors = new ArrayList<>();

    // Column order used by every SELECT and INSERT
    private final String columns = "equipment_id, equipment_name, equipment_type, "
            + "last_inspection, next_inspection, status, criticality_level";

    // A new connection is opened for each query and closed right after,
    // so changes are saved to the file immediately
    private Connection openConnection() throws SQLException {
        return DriverManager.getConnection(connectionUrl);
    }

    // Convert yyyy-MM-dd text to a LocalDate (null if it isn't a real date)
    private LocalDate parseStoredDate(String text) {
        if (text == null) { return null; }
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    // Convert one row into a record (null if a date can't be read)
    private EquipmentRecord readRow(ResultSet row) throws SQLException {
        LocalDate last = parseStoredDate(row.getString("last_inspection"));
        LocalDate next = parseStoredDate(row.getString("next_inspection"));
        if (last == null || next == null) { return null; }

        return new EquipmentRecord(
                row.getInt("equipment_id"),
                row.getString("equipment_name"),
                row.getString("equipment_type"),
                last,
                next,
                row.getString("status"),
                row.getInt("criticality_level"));
    }

    // Fill in the 7 ? placeholders for INSERT and UPDATE
    private PreparedStatement setRecordValues(PreparedStatement statement, EquipmentRecord record) throws SQLException {
        statement.setInt(1, record.getEquipmentId());
        statement.setString(2, record.getEquipmentName());
        statement.setString(3, record.getEquipmentType());
        statement.setString(4, record.getLastInspection().toString());
        statement.setString(5, record.getNextInspection().toString());
        statement.setString(6, record.getStatus());
        statement.setInt(7, record.getCriticalityLevel());
        return statement;
    }

    // Public
    // =========================================================================================

    // Build the connection string from the user's file path (doesn't open the file yet)
    public EquipmentDatabase(String filePath) {
        connectionUrl = "jdbc:sqlite:" + filePath;
    }

    // Create the Equipment table if it's missing (only used to set up test databases)
    public boolean createEquipmentTable() throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS Equipment ("
                + "equipment_id INTEGER PRIMARY KEY, "
                + "equipment_name TEXT NOT NULL, "
                + "equipment_type TEXT NOT NULL, "
                + "last_inspection TEXT NOT NULL, "
                + "next_inspection TEXT NOT NULL, "
                + "status TEXT NOT NULL, "
                + "criticality_level INTEGER NOT NULL CHECK (criticality_level BETWEEN 1 AND 3))";
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.executeUpdate();
            return true;
        }
    }

    // Count the rows
    // Also used to check the file is a real database with an Equipment table
    public int countRecords() throws SQLException {
        String sql = "SELECT COUNT(*) FROM Equipment";
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            return result.next() ? result.getInt(1) : 0;
        }
    }

    // Read
    // =========================================================================================

    // Every row sorted by ID (rows with bad dates are skipped)
    public ArrayList<EquipmentRecord> getAllRecords() throws SQLException {
        readErrors.clear();
        ArrayList<EquipmentRecord> records = new ArrayList<>();
        String sql = "SELECT " + columns + " FROM Equipment ORDER BY equipment_id";

        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                EquipmentRecord record = readRow(result);
                if (record == null) {
                    readErrors.add("ID " + result.getInt("equipment_id")
                            + ": skipped because a date isn't in yyyy-MM-dd format");
                } else {
                    records.add(record);
                }
            }
        }
        return records;
    }

    public ArrayList<String> getReadErrors() { return new ArrayList<>(readErrors); }

    // One row by ID (null if not found)
    public EquipmentRecord findById(int id) throws SQLException {
        String sql = "SELECT " + columns + " FROM Equipment WHERE equipment_id = ?";
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? readRow(result) : null;
            }
        }
    }

    // Create
    // =========================================================================================

    // True if 1 row was added
    public boolean insertRecord(EquipmentRecord record) throws SQLException {
        String sql = "INSERT INTO Equipment (" + columns + ") VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = openConnection();
             PreparedStatement statement = setRecordValues(connection.prepareStatement(sql), record)) {
            return statement.executeUpdate() == 1;
        }
    }

    // Update
    // =========================================================================================

    // Replace every column of the row (the ID can change too)
    // True if 1 row was changed
    public boolean updateRecord(int originalId, EquipmentRecord record) throws SQLException {
        String sql = "UPDATE Equipment SET equipment_id = ?, equipment_name = ?, equipment_type = ?, "
                + "last_inspection = ?, next_inspection = ?, status = ?, criticality_level = ? "
                + "WHERE equipment_id = ?";
        try (Connection connection = openConnection();
             PreparedStatement statement = setRecordValues(connection.prepareStatement(sql), record)) {
            statement.setInt(8, originalId);
            return statement.executeUpdate() == 1;
        }
    }

    // Delete
    // =========================================================================================

    // True if 1 row was removed
    public boolean deleteRecord(int id) throws SQLException {
        String sql = "DELETE FROM Equipment WHERE equipment_id = ?";
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            return statement.executeUpdate() == 1;
        }
    }
}
