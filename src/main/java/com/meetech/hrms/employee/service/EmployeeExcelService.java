package com.meetech.hrms.employee.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;

import com.meetech.hrms.auth.service.UserAccountService;
import com.meetech.hrms.employee.dto.EmployeeFilter;
import com.meetech.hrms.employee.entity.Address;
import com.meetech.hrms.employee.entity.Employee;
import com.meetech.hrms.organization.entity.IndianState;
import com.meetech.hrms.organization.entity.MasterData;
import com.meetech.hrms.organization.service.OrganizationLookupService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataValidation;
import org.apache.poi.ss.usermodel.DataValidationConstraint;
import org.apache.poi.ss.usermodel.DataValidationHelper;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Excel files of the employee master: the export of the list and the import template.
 * Bank account, PAN, Aadhaar and passport are never written to a file.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EmployeeExcelService {

    static final String DATE_FORMAT = "dd-mmm-yyyy";
    static final String EMPLOYEES_SHEET = "Employees";
    private static final String LISTS_SHEET = "Lists";
    private static final int TEMPLATE_ROWS = 1000;         // rows that get the drop-downs
    private static final int MAX_COLUMN_WIDTH = 50 * 256;

    private final EmployeeService employeeService;
    private final UserAccountService userAccountService;
    private final OrganizationLookupService lookup;

    // ------------------------------------------------------------------ export

    /** Every employee matching the list filter in the viewer's data scope, one row each. */
    public byte[] export(EmployeeFilter filter) {
        List<Employee> employees = employeeService.listAll(filter);
        Map<Long, String> usernames =
                userAccountService.usernamesByEmployee(employees.stream().map(Employee::getId).toList());
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            Styles styles = new Styles(workbook);
            Sheet sheet = workbook.createSheet(EMPLOYEES_SHEET);
            List<ExportColumn> columns = exportColumns(usernames);
            Row header = sheet.createRow(0);
            for (int i = 0; i < columns.size(); i++) {
                cell(header, i, columns.get(i).heading(), styles.header);
            }
            int rowIndex = 1;
            for (Employee employee : employees) {
                Row row = sheet.createRow(rowIndex++);
                for (int i = 0; i < columns.size(); i++) {
                    value(row, i, columns.get(i).value().apply(employee), styles);
                }
            }
            finish(sheet, columns.size(), rowIndex - 1);
            log.info("Employee list exported: rows={}", employees.size());
            return bytes(workbook);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private record ExportColumn(String heading, Function<Employee, Object> value) {
    }

    private static List<ExportColumn> exportColumns(Map<Long, String> usernames) {
        return List.of(
                new ExportColumn("Employee code", Employee::getEmployeeCode),
                new ExportColumn("First name", Employee::getFirstName),
                new ExportColumn("Middle name", Employee::getMiddleName),
                new ExportColumn("Last name", Employee::getLastName),
                new ExportColumn("Preferred name", Employee::getPseudoName),
                new ExportColumn("Gender", e -> label(e.getGender())),
                new ExportColumn("Date of birth", Employee::getDateOfBirth),
                new ExportColumn("Blood group", Employee::getBloodGroup),
                new ExportColumn("Marital status", e -> label(e.getMaritalStatus())),
                new ExportColumn("Personal email", Employee::getPersonalEmail),
                new ExportColumn("Official email", Employee::getOfficialEmail),
                new ExportColumn("Mobile", Employee::getMobile),
                new ExportColumn("Alternate phone", Employee::getAlternatePhone),
                new ExportColumn("Joining date", Employee::getJoiningDate),
                new ExportColumn("Confirmation date", Employee::getConfirmationDate),
                new ExportColumn("Status", e -> label(e.getStatus())),
                new ExportColumn("Exit date", Employee::getExitDate),
                new ExportColumn("Exit reason", Employee::getExitReason),
                new ExportColumn("Branch", e -> name(e.getBranch())),
                new ExportColumn("Department", e -> name(e.getDepartment())),
                new ExportColumn("Designation", e -> name(e.getDesignation())),
                new ExportColumn("Grade", e -> name(e.getGrade())),
                new ExportColumn("Shift", e -> name(e.getShift())),
                new ExportColumn("Employment type", e -> name(e.getEmploymentType())),
                new ExportColumn("Reporting manager code", e -> code(e.getReportingManager())),
                new ExportColumn("Reporting manager", e -> fullName(e.getReportingManager())),
                new ExportColumn("HR manager", e -> fullName(e.getHrManager())),
                new ExportColumn("Work mode", e -> label(e.getWorkMode())),
                new ExportColumn("Probation (months)", Employee::getProbationMonths),
                new ExportColumn("Notice period (days)", Employee::getNoticePeriodDays),
                new ExportColumn("Address", e -> joinAddress(e.getCurrentAddress())),
                new ExportColumn("City", e -> e.getCurrentAddress().getCity()),
                new ExportColumn("State", e -> stateLabel(e.getCurrentAddress().getState())),
                new ExportColumn("PIN code", e -> e.getCurrentAddress().getPostalCode()),
                new ExportColumn("Country", e -> e.getCurrentAddress().getCountry()),
                new ExportColumn("Emergency contact", Employee::getEmergencyContactName),
                new ExportColumn("Emergency relation", Employee::getEmergencyContactRelation),
                new ExportColumn("Emergency phone", Employee::getEmergencyContactPhone),
                new ExportColumn("Qualification", Employee::getQualification),
                new ExportColumn("Experience (years)", Employee::getExperienceYears),
                new ExportColumn("Skills", Employee::getSkills),
                new ExportColumn("Languages", Employee::getLanguagesSpoken),
                new ExportColumn("User account", e -> usernames.get(e.getId())));
    }

    // ------------------------------------------------------------------ template

    /**
     * The import template: an "Employees" sheet with the headings (required ones marked *), drop-down
     * lists for choices and masters, an "Instructions" sheet, and a hidden "Lists" sheet behind the
     * drop-downs. Masters are offered as "CODE – Name"; the import reads the code.
     */
    public byte[] template() {
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            Styles styles = new Styles(workbook);
            Sheet sheet = workbook.createSheet(EMPLOYEES_SHEET);
            Sheet instructions = workbook.createSheet("Instructions");
            Sheet lists = workbook.createSheet(LISTS_SHEET);

            ImportColumn[] columns = ImportColumn.values();
            Row header = sheet.createRow(0);
            for (int i = 0; i < columns.length; i++) {
                cell(header, i, columns[i].templateHeading(),
                        columns[i].required() ? styles.requiredHeader : styles.header);
                if (columns[i].kind() == ImportColumn.Kind.DATE) {
                    sheet.setDefaultColumnStyle(i, styles.date);
                } else {
                    sheet.setDefaultColumnStyle(i, styles.text);       // keeps codes / phones as typed
                }
            }
            int listColumn = 0;
            for (int i = 0; i < columns.length; i++) {
                List<String> choices = choicesOf(columns[i]);
                if (!choices.isEmpty()) {
                    addDropDown(sheet, lists, listColumn++, i, columns[i].heading(), choices);
                }
            }
            workbook.setSheetHidden(workbook.getSheetIndex(lists), true);
            finish(sheet, columns.length, 0);
            writeInstructions(instructions, styles);
            return bytes(workbook);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private List<String> choicesOf(ImportColumn column) {
        if (column.kind() == ImportColumn.Kind.MASTER) {
            return lookup.activeList(column.master()).stream().map(EmployeeExcelService::masterChoice).toList();
        }
        return switch (column) {
            case GENDER -> List.of("Male", "Female", "Other");
            case BLOOD_GROUP -> List.of("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-");
            case MARITAL_STATUS -> List.of("Single", "Married", "Divorced", "Widowed", "Separated");
            case STATUS -> List.of("Active", "Probation");
            case WORK_MODE -> List.of("Office", "Remote", "Hybrid");
            case STATE -> Arrays.stream(IndianState.values()).map(IndianState::label).toList();
            default -> List.of();
        };
    }

    /** "ENG – Engineering": the code first, so the import can read it back. */
    static String masterChoice(MasterData master) {
        return master.getCode() + " – " + master.getName();
    }

    private static void addDropDown(Sheet sheet, Sheet lists, int listColumn, int targetColumn, String title,
                                    List<String> choices) {
        Row titleRow = row(lists, 0);
        titleRow.createCell(listColumn).setCellValue(title);
        for (int i = 0; i < choices.size(); i++) {
            row(lists, i + 1).createCell(listColumn).setCellValue(choices.get(i));
        }
        String letter = CellReference.convertNumToColString(listColumn);
        String range = LISTS_SHEET + "!$" + letter + "$2:$" + letter + "$" + (choices.size() + 1);
        DataValidationHelper helper = sheet.getDataValidationHelper();
        DataValidationConstraint constraint = helper.createFormulaListConstraint(range);
        DataValidation validation = helper.createValidation(constraint,
                new CellRangeAddressList(1, TEMPLATE_ROWS, targetColumn, targetColumn));
        validation.setShowErrorBox(false);                // a typed code is fine too
        sheet.addValidationData(validation);
    }

    private static void writeInstructions(Sheet sheet, Styles styles) {
        String[] lines = {
            "How to import employees",
            "1. Fill one row per employee on the 'Employees' sheet. Columns marked * are required.",
            "2. Pick values from the drop-downs where offered. Branch, Department, Designation, Grade, Shift and "
                    + "Employment type are read by their code (the part before ' – ').",
            "3. Dates: enter them as Excel dates (e.g. 15-Apr-2026) or as text like 15-04-2026 or 2026-04-15.",
            "4. Reporting manager / HR manager: the employee code of an existing employee or of another row in this file.",
            "5. User account: the username of an account created in Setup → Users that no employee has yet.",
            "6. Upload the file on the Import page and press Check. Nothing is saved until every row is correct; "
                    + "fix the listed rows and check again, then Import.",
            "",
            "Columns",
        };
        int rowIndex = 0;
        for (String line : lines) {
            cell(sheet.createRow(rowIndex++), 0, line, rowIndex == 1 ? styles.header : null);
        }
        for (ImportColumn column : ImportColumn.values()) {
            Row row = sheet.createRow(rowIndex++);
            cell(row, 0, column.templateHeading(), null);
            cell(row, 1, column.required() ? "Required" : "Optional", null);
            cell(row, 2, column.hint() == null ? "" : column.hint(), null);
        }
        sheet.setColumnWidth(0, 40 * 256);
        sheet.setColumnWidth(1, 12 * 256);
        sheet.setColumnWidth(2, 80 * 256);
    }

    // ------------------------------------------------------------------ helpers

    private static final class Styles {
        final CellStyle header;
        final CellStyle requiredHeader;
        final CellStyle date;
        final CellStyle text;

        Styles(Workbook workbook) {
            Font bold = workbook.createFont();
            bold.setBold(true);
            header = workbook.createCellStyle();
            header.setFont(bold);
            header.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            requiredHeader = workbook.createCellStyle();
            requiredHeader.cloneStyleFrom(header);
            requiredHeader.setFillForegroundColor(IndexedColors.LIGHT_YELLOW.getIndex());
            date = workbook.createCellStyle();
            date.setDataFormat(workbook.getCreationHelper().createDataFormat().getFormat(DATE_FORMAT));
            text = workbook.createCellStyle();
            text.setDataFormat(workbook.getCreationHelper().createDataFormat().getFormat("@"));
        }
    }

    private static void finish(Sheet sheet, int columns, int lastDataRow) {
        sheet.createFreezePane(0, 1);
        if (lastDataRow > 0) {
            sheet.setAutoFilter(new CellRangeAddress(0, lastDataRow, 0, columns - 1));
        }
        for (int i = 0; i < columns; i++) {
            sheet.autoSizeColumn(i);
            sheet.setColumnWidth(i, Math.min(Math.max(sheet.getColumnWidth(i) + 512, 12 * 256), MAX_COLUMN_WIDTH));
        }
    }

    private static void value(Row row, int column, Object value, Styles styles) {
        if (value == null) {
            return;
        }
        Cell cell = row.createCell(column);
        if (value instanceof LocalDate date) {
            cell.setCellValue(date);
            cell.setCellStyle(styles.date);
        } else if (value instanceof Number number) {
            cell.setCellValue(number.doubleValue());
        } else {
            cell.setCellValue(value.toString());
        }
    }

    private static void cell(Row row, int column, String text, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(text);
        if (style != null) {
            cell.setCellStyle(style);
        }
    }

    private static Row row(Sheet sheet, int index) {
        Row row = sheet.getRow(index);
        return row == null ? sheet.createRow(index) : row;
    }

    private static byte[] bytes(Workbook workbook) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        workbook.write(out);
        return out.toByteArray();
    }

    private static String code(Employee employee) {
        return employee == null ? null : employee.getEmployeeCode();
    }

    private static String fullName(Employee employee) {
        return employee == null ? null : employee.fullName();
    }

    private static String name(MasterData master) {
        return master == null ? null : master.getName();
    }

    /** ACTIVE → "Active", NOTICE_PERIOD → "Notice period". */
    static String label(Enum<?> value) {
        if (value == null) {
            return null;
        }
        String text = value.name().replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private static String stateLabel(String state) {
        if (state == null) {
            return null;
        }
        try {
            return IndianState.valueOf(state).label();
        } catch (IllegalArgumentException ex) {
            return state;                                   // abroad: free text
        }
    }

    private static String joinAddress(Address address) {
        return String.join(", ", Stream.of(address.getLine1(), address.getLine2(), address.getLine3())
                .filter(part -> part != null && !part.isBlank()).toList());
    }
}
