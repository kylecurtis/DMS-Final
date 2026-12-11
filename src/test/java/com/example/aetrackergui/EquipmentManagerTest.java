/* =============================================================================================
EQUIPMENT MANAGER TEST:
    - JUnit 5 tests for connecting to a database, add, remove, update,
      the priority calculation, and date validation
    - Each test gets a new temporary database with the same 5 records,
      so the real equipment.db is never touched
    - "Saved in the database" is checked by reading the record back through
      a second connection
    - Test methods are void because JUnit requires it
============================================================================================= */
package com.example.aetrackergui;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.FileNotFoundException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

public class EquipmentManagerTest {

    // Private
    // =========================================================================================
    private EquipmentManager manager;
    private String databasePath;

    // Fixed "today" so the expected scores never change
    // (the 5 test records cover every priority level on this date)
    private final LocalDate testDate = LocalDate.of(2026, 10, 17);

    // Temporary folder made and deleted by JUnit
    @TempDir
    Path tempDir;

    // Shortcut for making a test record (dates are month, day, year)
    private EquipmentRecord makeRecord(int id, String name, String type,
                                       int lastM, int lastD, int lastY,
                                       int nextM, int nextD, int nextY,
                                       String status, int criticality) {
        return new EquipmentRecord(id, name, type,
                LocalDate.of(lastY, lastM, lastD), LocalDate.of(nextY, nextM, nextD),
                status, criticality);
    }

    // Second manager on the same file
    // If it sees a change, the change was really saved
    private EquipmentManager reconnect() throws Exception {
        EquipmentManager other = new EquipmentManager();
        other.connect(databasePath);
        return other;
    }

    // Runs before every test: new database with 5 records
    @BeforeEach
    public void setUp() throws Exception {
        databasePath = tempDir.resolve("test_equipment.db").toString();
        new EquipmentDatabase(databasePath).createEquipmentTable();

        manager = new EquipmentManager();
        manager.connect(databasePath);
        manager.addRecord(makeRecord(1, "Portable Generator", "Power", 10, 1, 2026, 10, 31, 2026, "Operational", 2));
        manager.addRecord(makeRecord(2, "Digital Multimeter", "Electric", 10, 10, 2026, 10, 24, 2026, "Due Soon", 3));
        manager.addRecord(makeRecord(3, "Air Compressor", "Facility", 9, 17, 2026, 12, 16, 2026, "Operational", 1));
        manager.addRecord(makeRecord(4, "Hydraulic Lift Table", "Material", 9, 22, 2026, 10, 22, 2026, "Service Required", 3));
        manager.addRecord(makeRecord(5, "Emergency Power Supply", "Power", 9, 3, 2026, 10, 10, 2026, "Out of Service", 3));
    }

    // Connect to database
    // =========================================================================================

    // A valid database connects and its rows can be read
    @Test
    public void testConnectToDatabase() throws Exception {
        EquipmentManager other = new EquipmentManager();
        assertFalse(other.isConnected());

        assertEquals(5, other.connect(databasePath));
        assertTrue(other.isConnected());
        assertEquals(5, other.getRecordCount());
        assertEquals("Digital Multimeter", other.findById(2).getEquipmentName());
    }

    // A missing file throws an exception and isn't created by accident
    @Test
    public void testMissingDatabaseThrowsException() {
        Path missing = tempDir.resolve("does_not_exist.db");
        assertThrows(FileNotFoundException.class, () -> new EquipmentManager().connect(missing.toString()));
        assertFalse(Files.exists(missing));
    }

    // A blank path throws an exception
    @Test
    public void testBlankPathThrowsException() {
        assertThrows(FileNotFoundException.class, () -> new EquipmentManager().connect("   "));
    }

    // A text file is rejected
    @Test
    public void testNotADatabaseThrowsException() throws Exception {
        Path textFile = tempDir.resolve("equipment.txt");
        Files.writeString(textFile, "1,Portable Generator,Power,10/01/2026,10/31/2026,Operational,2\n");

        assertThrows(SQLException.class, () -> new EquipmentManager().connect(textFile.toString()));
    }

    // A database without an Equipment table is rejected
    @Test
    public void testDatabaseWithoutTableThrowsException() throws Exception {
        Path emptyDatabase = Files.createFile(tempDir.resolve("empty.db"));
        assertThrows(SQLException.class, () -> new EquipmentManager().connect(emptyDatabase.toString()));
    }

    // Nothing works before connecting
    @Test
    public void testActionsFailWhenNotConnected() throws Exception {
        EquipmentManager notConnected = new EquipmentManager();
        EquipmentRecord record = makeRecord(6, "Fuel Pump Cart", "Power", 10, 1, 2026, 10, 31, 2026, "Operational", 2);

        assertFalse(notConnected.addRecord(record));
        assertTrue(notConnected.getAllRecords().isEmpty());
        assertNull(notConnected.findById(1));
    }

    // Add
    // =========================================================================================

    // A valid record is added and saved with the same values
    @Test
    public void testAddRecord() throws Exception {
        EquipmentRecord newRecord = makeRecord(6, "Fuel Pump Cart", "Power", 10, 1, 2026, 10, 31, 2026, "Operational", 2);

        assertTrue(manager.addRecord(newRecord));
        assertEquals(6, manager.getRecordCount());

        EquipmentRecord saved = reconnect().findById(6);   // read back from the file
        assertNotNull(saved);
        assertEquals("Fuel Pump Cart", saved.getEquipmentName());
        assertEquals(LocalDate.of(2026, 10, 31), saved.getNextInspection());
        assertEquals(2, saved.getCriticalityLevel());
    }

    // A duplicate ID is rejected
    @Test
    public void testAddDuplicateIdFails() throws Exception {
        EquipmentRecord duplicate = makeRecord(1, "Another Generator", "Power", 10, 1, 2026, 10, 31, 2026, "Operational", 2);

        assertFalse(manager.addRecord(duplicate));
        assertEquals(5, manager.getRecordCount());
        assertEquals("Portable Generator", manager.findById(1).getEquipmentName());   // original kept
    }

    // Bad data (criticality 5, blank name) is rejected
    @Test
    public void testAddInvalidRecordFails() throws Exception {
        EquipmentRecord badCriticality = makeRecord(7, "Tool Cart", "Material", 10, 1, 2026, 10, 31, 2026, "Operational", 5);
        EquipmentRecord blankName = makeRecord(8, " ", "Material", 10, 1, 2026, 10, 31, 2026, "Operational", 2);

        assertFalse(manager.addRecord(badCriticality));
        assertFalse(manager.addRecord(blankName));
        assertEquals(5, manager.getRecordCount());
    }

    // Remove
    // =========================================================================================

    // Deleting a record removes it from the database
    @Test
    public void testDeleteRecord() throws Exception {
        assertTrue(manager.deleteRecord(3));
        assertNull(manager.findById(3));
        assertEquals(4, manager.getRecordCount());
        assertNull(reconnect().findById(3));   // gone from the database file too
    }

    // Deleting an ID that doesn't exist changes nothing
    @Test
    public void testDeleteMissingRecordFails() throws Exception {
        assertFalse(manager.deleteRecord(99));
        assertEquals(5, manager.getRecordCount());
    }

    // Update
    // =========================================================================================

    // Changing the status changes only the status
    @Test
    public void testUpdateStatus() throws Exception {
        EquipmentRecord current = manager.findById(2);
        EquipmentRecord updated = new EquipmentRecord(2, current.getEquipmentName(), current.getEquipmentType(),
                current.getLastInspection(), current.getNextInspection(), "Service Required",
                current.getCriticalityLevel());

        assertTrue(manager.updateRecord(2, updated));

        EquipmentRecord saved = reconnect().findById(2);   // read back from the database file
        assertEquals("Service Required", saved.getStatus());
        assertEquals("Digital Multimeter", saved.getEquipmentName());   // other fields unchanged
        assertEquals(3, saved.getCriticalityLevel());
        assertEquals(5, manager.getRecordCount());                      // no record added or lost
    }

    // Every field can be changed, including the ID
    @Test
    public void testUpdateEveryField() throws Exception {
        EquipmentRecord updated = makeRecord(20, "Digital Multimeter Pro", "Electronics",
                10, 12, 2026, 11, 12, 2026, "Operational", 1);

        assertTrue(manager.updateRecord(2, updated));
        assertNull(manager.findById(2));                                // old ID is gone

        EquipmentRecord saved = reconnect().findById(20);
        assertNotNull(saved);
        assertEquals("Digital Multimeter Pro", saved.getEquipmentName());
        assertEquals("Electronics", saved.getEquipmentType());
        assertEquals(LocalDate.of(2026, 10, 12), saved.getLastInspection());
        assertEquals(LocalDate.of(2026, 11, 12), saved.getNextInspection());
        assertEquals("Operational", saved.getStatus());
        assertEquals(1, saved.getCriticalityLevel());
    }

    // Changing the ID to one that's taken is rejected
    @Test
    public void testUpdateToTakenIdFails() throws Exception {
        EquipmentRecord current = manager.findById(2);
        EquipmentRecord updated = new EquipmentRecord(3, current.getEquipmentName(), current.getEquipmentType(),
                current.getLastInspection(), current.getNextInspection(), current.getStatus(),
                current.getCriticalityLevel());

        assertFalse(manager.updateRecord(2, updated));
        assertEquals("Digital Multimeter", manager.findById(2).getEquipmentName());   // unchanged
        assertEquals("Air Compressor", manager.findById(3).getEquipmentName());       // unchanged
    }

    // Updating an ID that doesn't exist fails
    @Test
    public void testUpdateMissingRecordFails() throws Exception {
        EquipmentRecord updated = makeRecord(99, "Ghost", "None", 10, 1, 2026, 10, 31, 2026, "Operational", 1);
        assertFalse(manager.updateRecord(99, updated));
    }

    // Custom action: maintenance priority
    // =========================================================================================
    // score = (days left / days between * 100) / criticality
    // Expected values worked out by hand using 10/17/2026

    // ID 4: 5 of 30 days left, criticality 3 -> 16.7 / 3 = 5.6 -> High
    @Test
    public void testPriorityHigh() throws Exception {
        double score = manager.calculatePriority(4, testDate);
        assertEquals(5.6, score, 0.05);
        assertEquals("High", manager.getPriorityLevel(score));
    }

    // ID 1: 14 of 30 days left, criticality 2 -> 46.7 / 2 = 23.3 -> Medium
    @Test
    public void testPriorityMedium() throws Exception {
        double score = manager.calculatePriority(1, testDate);
        assertEquals(23.3, score, 0.05);
        assertEquals("Medium", manager.getPriorityLevel(score));
    }

    // ID 3: 60 of 90 days left, criticality 1 -> 66.7 / 1 = 66.7 -> Low
    @Test
    public void testPriorityLow() throws Exception {
        double score = manager.calculatePriority(3, testDate);
        assertEquals(66.7, score, 0.05);
        assertEquals("Low", manager.getPriorityLevel(score));
    }

    // ID 5: next inspection (10/10) already passed -> negative score -> Overdue
    @Test
    public void testPriorityOverdue() throws Exception {
        double score = manager.calculatePriority(5, testDate);
        assertTrue(score < 0);
        assertEquals("Overdue", manager.getPriorityLevel(score));
    }

    // A missing ID returns NaN instead of crashing
    @Test
    public void testPriorityMissingRecord() throws Exception {
        double score = manager.calculatePriority(99, testDate);
        assertTrue(Double.isNaN(score));
        assertEquals("Unknown", manager.getPriorityLevel(score));
    }

    // Validation
    // =========================================================================================

    // Fake dates and year typos are rejected, real dates are accepted
    @Test
    public void testDateValidation() {
        InputValidator validator = new InputValidator();

        assertEquals(LocalDate.of(2026, 10, 31), validator.parseDate("10/31/2026"));
        assertEquals(LocalDate.of(2026, 1, 5), validator.parseDate("1/5/2026"));
        assertNull(validator.parseDate("02/30/2026"));   // February 30th doesn't exist
        assertNull(validator.parseDate("10/31/0026"));   // year typo
        assertNull(validator.parseDate("abc"));
        assertNull(validator.parseDate(""));
    }
}
