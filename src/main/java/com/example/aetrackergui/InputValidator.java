/* =============================================================================================
INPUT VALIDATOR:
    - Checks equipment data before it gets saved
    - Methods return true/false (or null for a bad value) instead of printing,
      so the GUI decides which error message to show
============================================================================================= */
package com.example.aetrackergui;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

public class InputValidator {

    // Private
    // =========================================================================================
    private final String[] validStatuses = {"Operational", "Due Soon", "Service Required", "Out of Service"};
    private final int maxTextLength = 50;

    // Catches year typos like 0026
    private final int minYear = 2000;
    private final int maxYear = 2100;

    // STRICT rejects fake dates like 02/30/2026 (STRICT needs "uuuu" instead of "yyyy")
    // M/d accepts both 1/5/2026 and 01/05/2026
    // Ref: https://howtodoinjava.com/java/date-time/resolverstyle-strict-date-parsing/
    // Ref: https://www.baeldung.com/java-datetimeformatter#dateFormatter
    private final DateTimeFormatter dateFormat =
            DateTimeFormatter.ofPattern("M/d/uuuu").withResolverStyle(ResolverStyle.STRICT);

    // Public
    // =========================================================================================
    public InputValidator() {}

    // ID must be a positive whole number
    public boolean isValidId(int id) { return id > 0; }

    // Name and type can't be blank or longer than 50 characters
    public boolean isValidText(String text) {
        return text != null && !text.trim().isEmpty() && text.trim().length() <= maxTextLength;
    }

    // Convert MM/dd/yyyy text to a LocalDate
    // Returns null if it isn't a real date or the year is out of range
    public LocalDate parseDate(String text) {
        if (text == null) { return null; }
        try {
            LocalDate date = LocalDate.parse(text.trim(), dateFormat);
            if (date.getYear() < minYear || date.getYear() > maxYear) { return null; }
            return date;
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    // Next inspection must come after the last one
    // (also stops a divide by zero in the priority calculation)
    public boolean isNextAfterLast(LocalDate last, LocalDate next) {
        return last != null && next != null && next.isAfter(last);
    }

    // Return the status with correct capitalization (or null if invalid)
    public String formatStatus(String status) {
        if (status == null) { return null; }

        for (String valid : validStatuses) {
            if (valid.equalsIgnoreCase(status.trim())) {
                return valid;
            }
        }
        return null;
    }

    // Status must be one of the 4 options
    public boolean isValidStatus(String status) {
        return formatStatus(status) != null;
    }

    // Copy of the status list for the drop-down
    public String[] getValidStatuses() { return validStatuses.clone(); }

    // Criticality must be 1, 2, or 3
    public boolean isValidCriticality(int level) { return level >= 1 && level <= 3; }
}
