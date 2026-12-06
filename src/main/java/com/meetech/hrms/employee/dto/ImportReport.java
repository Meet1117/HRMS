package com.meetech.hrms.employee.dto;

import java.util.List;

/**
 * The result of checking (or importing) an employee Excel file. Nothing is saved unless every row is
 * valid – then {@code imported} is true and {@code created} employees were added.
 *
 * @param totalRows rows with data (blank rows are skipped)
 * @param validRows rows without any error
 * @param errors    every problem found, by row and column (row = the Excel row number, 0 = whole file)
 */
public record ImportReport(int totalRows, int validRows, boolean imported, int created, List<RowError> errors) {

    /** One problem: Excel row number (as shown in Excel), column heading, message. */
    public record RowError(int row, String column, String message) {
    }
}
