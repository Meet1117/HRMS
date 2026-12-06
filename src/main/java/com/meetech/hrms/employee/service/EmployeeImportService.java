package com.meetech.hrms.employee.service;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

import com.meetech.hrms.auth.service.UserAccountService;
import com.meetech.hrms.common.exception.HrmsException;
import com.meetech.hrms.common.exception.ValidationException;
import com.meetech.hrms.employee.dto.AddressDetails;
import com.meetech.hrms.employee.dto.AddressDto;
import com.meetech.hrms.employee.dto.Background;
import com.meetech.hrms.employee.dto.EmergencyContact;
import com.meetech.hrms.employee.dto.EmployeeCreateRequest;
import com.meetech.hrms.employee.dto.EmployeeResponse;
import com.meetech.hrms.employee.dto.EmploymentTerms;
import com.meetech.hrms.employee.dto.ImportReport;
import com.meetech.hrms.employee.dto.ImportReport.RowError;
import com.meetech.hrms.employee.dto.JobDetails;
import com.meetech.hrms.employee.dto.PersonalDetails;
import com.meetech.hrms.employee.entity.Employee;
import com.meetech.hrms.employee.entity.EmployeeStatus;
import com.meetech.hrms.employee.entity.Gender;
import com.meetech.hrms.employee.entity.MaritalStatus;
import com.meetech.hrms.employee.entity.WorkMode;
import com.meetech.hrms.employee.repository.EmployeeRepository;
import com.meetech.hrms.organization.entity.IndianState;
import com.meetech.hrms.organization.entity.MasterData;
import com.meetech.hrms.organization.service.OrganizationLookupService;

import lombok.extern.slf4j.Slf4j;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

/**
 * Bulk import of new employees from the Excel template (Step 4).
 *
 * <p>Rules (agreed 06-Dec-2026): every row is checked first; <b>nothing is saved unless the whole file
 * is valid</b>; rows add <b>new</b> employees only (an existing employee code is an error); reporting /
 * HR managers are given by employee code – an existing employee or another row of the same file
 * (managers are created before their reports).
 */
@Slf4j
@Service
public class EmployeeImportService {

    static final int MAX_ROWS = 2000;
    private static final int FILE_ROW = 0;
    private static final String FILE = "File";
    private static final DataFormatter FORMATTER = new DataFormatter(Locale.ENGLISH);
    private static final List<DateTimeFormatter> DATE_FORMATS = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE,                                    // 2026-04-15
            DateTimeFormatter.ofPattern("d-M-uuuu"),                             // 15-04-2026
            DateTimeFormatter.ofPattern("d/M/uuuu"),                             // 15/04/2026
            DateTimeFormatter.ofPattern("d.M.uuuu"),
            new DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("d-MMM-uuuu").toFormatter(Locale.ENGLISH),
            new DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("d MMM uuuu").toFormatter(Locale.ENGLISH));

    private final EmployeeService employeeService;
    private final EmployeeRepository employeeRepository;
    private final OrganizationLookupService lookup;
    private final UserAccountService userAccountService;
    private final Validator validator;
    private final TransactionTemplate transaction;

    public EmployeeImportService(EmployeeService employeeService, EmployeeRepository employeeRepository,
                                 OrganizationLookupService lookup, UserAccountService userAccountService,
                                 Validator validator, PlatformTransactionManager transactionManager) {
        this.employeeService = employeeService;
        this.employeeRepository = employeeRepository;
        this.lookup = lookup;
        this.userAccountService = userAccountService;
        this.validator = validator;
        this.transaction = new TransactionTemplate(transactionManager);
    }

    // ------------------------------------------------------------------ entry points

    /** Checks the file and reports every problem. Saves nothing. */
    public ImportReport check(MultipartFile file) {
        Parsed parsed = parseAndValidate(file);
        return report(parsed, false, 0);
    }

    /**
     * Checks the file and, only if every row is valid, adds all its employees in one transaction (if any
     * of them fails while saving, none is kept).
     */
    public ImportReport importFile(MultipartFile file) {
        Parsed parsed = parseAndValidate(file);
        if (!parsed.errors.isEmpty() || parsed.rows.isEmpty()) {
            return report(parsed, false, 0);
        }
        try {
            Integer created = transaction.execute(status -> createAll(parsed.rows));
            log.info("Employees imported: rows={}", created);
            return report(parsed, true, created == null ? 0 : created);
        } catch (RowFailure failure) {
            parsed.errors.add(new RowError(failure.row, failure.column, failure.getMessage()));
            return report(parsed, false, 0);
        }
    }

    // ------------------------------------------------------------------ parsing

    /** One data row: its Excel row number, raw cell values, and the request built from them. */
    static final class ImportRow {
        final int rowNumber;
        final Map<ImportColumn, Object> values;
        EmployeeCreateRequest request;
        String code;                      // explicit employee code (upper case) or null
        String managerCode;               // reporting manager code in this file, resolved after creation
        String hrManagerCode;
        boolean valid = true;

        ImportRow(int rowNumber, Map<ImportColumn, Object> values) {
            this.rowNumber = rowNumber;
            this.values = values;
        }
    }

    private static final class Parsed {
        final List<ImportRow> rows = new ArrayList<>();
        final List<RowError> errors = new ArrayList<>();
    }

    private Parsed parseAndValidate(MultipartFile file) {
        Parsed parsed = new Parsed();
        if (file == null || file.isEmpty()) {
            parsed.errors.add(new RowError(FILE_ROW, FILE, "Choose the Excel file to import."));
            return parsed;
        }
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!name.endsWith(".xlsx")) {
            parsed.errors.add(new RowError(FILE_ROW, FILE, "Upload an Excel file (.xlsx) – download the template first."));
            return parsed;
        }
        try (InputStream in = file.getInputStream(); Workbook workbook = WorkbookFactory.create(in)) {
            Sheet sheet = workbook.getSheet(EmployeeExcelService.EMPLOYEES_SHEET);
            if (sheet == null) {
                sheet = workbook.getSheetAt(0);
            }
            readRows(sheet, parsed);
        } catch (IOException | RuntimeException ex) {
            log.info("Employee import: unreadable file ({})", ex.getClass().getSimpleName());
            parsed.errors.add(new RowError(FILE_ROW, FILE, "The file couldn't be read. Save it as .xlsx and try again."));
            return parsed;
        }
        if (parsed.errors.isEmpty()) {
            validateRows(parsed);
        }
        return parsed;
    }

    private void readRows(Sheet sheet, Parsed parsed) {
        Row header = sheet.getRow(sheet.getFirstRowNum());
        if (header == null) {
            parsed.errors.add(new RowError(FILE_ROW, FILE, "The sheet is empty."));
            return;
        }
        Map<Integer, ImportColumn> columnAt = new HashMap<>();
        for (Cell cell : header) {
            ImportColumn.fromHeading(FORMATTER.formatCellValue(cell)).ifPresent(column -> columnAt.put(cell.getColumnIndex(), column));
        }
        for (ImportColumn column : ImportColumn.values()) {
            if (column.required() && !columnAt.containsValue(column)) {
                parsed.errors.add(new RowError(FILE_ROW, column.heading(), "Column missing – use the template's headings."));
            }
        }
        if (!parsed.errors.isEmpty()) {
            return;
        }
        for (int r = header.getRowNum() + 1; r <= sheet.getLastRowNum(); r++) {
            Row row = sheet.getRow(r);
            if (row == null) {
                continue;
            }
            Map<ImportColumn, Object> values = new EnumMap<>(ImportColumn.class);
            for (Map.Entry<Integer, ImportColumn> entry : columnAt.entrySet()) {
                Object value = read(row.getCell(entry.getKey()), entry.getValue());
                if (value != null) {
                    values.put(entry.getValue(), value);
                }
            }
            if (values.isEmpty()) {
                continue;                                     // blank row
            }
            if (parsed.rows.size() >= MAX_ROWS) {
                parsed.errors.add(new RowError(FILE_ROW, FILE, "Import at most " + MAX_ROWS + " employees per file."));
                return;
            }
            parsed.rows.add(new ImportRow(r + 1, values));
        }
        if (parsed.rows.isEmpty()) {
            parsed.errors.add(new RowError(FILE_ROW, FILE, "No employees found below the headings."));
        }
    }

    /** A cell as text (trimmed, null when empty) – or a LocalDate for date cells in date columns. */
    private static Object read(Cell cell, ImportColumn column) {
        if (cell == null) {
            return null;
        }
        if (column.kind() == ImportColumn.Kind.DATE && cell.getCellType() == CellType.NUMERIC
                && DateUtil.isCellDateFormatted(cell)) {
            return cell.getLocalDateTimeCellValue().toLocalDate();
        }
        if (column.kind() == ImportColumn.Kind.DATE && cell.getCellType() == CellType.NUMERIC) {
            return DateUtil.getLocalDateTime(cell.getNumericCellValue()).toLocalDate();   // date typed as a number
        }
        String text = FORMATTER.formatCellValue(cell).trim();
        return text.isEmpty() ? null : text;
    }

    // ------------------------------------------------------------------ validation

    private void validateRows(Parsed parsed) {
        Map<String, ImportRow> byCode = new HashMap<>();
        Set<String> emails = new HashSet<>();
        Set<String> usernames = new HashSet<>();
        for (ImportRow row : parsed.rows) {
            Errors errors = new Errors(row, parsed.errors);
            buildRequest(row, errors);
            checkUnique(row, errors, byCode, emails, usernames);
        }
        for (ImportRow row : parsed.rows) {
            Errors errors = new Errors(row, parsed.errors);
            checkManagers(row, errors, byCode);
            if (row.request != null && row.valid) {
                validateRequest(row, errors);
            }
        }
        checkManagerLoops(parsed, byCode);
    }

    /** Builds the create request from the row; problems with single cells are reported here. */
    private void buildRequest(ImportRow row, Errors errors) {
        String firstName = text(row, ImportColumn.FIRST_NAME);
        String lastName = text(row, ImportColumn.LAST_NAME);
        Gender gender = choice(row, ImportColumn.GENDER, Gender.class, errors);
        LocalDate dob = date(row, ImportColumn.DATE_OF_BIRTH, errors);
        LocalDate joining = date(row, ImportColumn.JOINING_DATE, errors);
        LocalDate confirmation = date(row, ImportColumn.CONFIRMATION_DATE, errors);
        EmployeeStatus status = choice(row, ImportColumn.STATUS, EmployeeStatus.class, errors);
        MaritalStatus marital = choice(row, ImportColumn.MARITAL_STATUS, MaritalStatus.class, errors);
        WorkMode workMode = choice(row, ImportColumn.WORK_MODE, WorkMode.class, errors);
        Long branch = master(row, ImportColumn.BRANCH, errors);
        Long department = master(row, ImportColumn.DEPARTMENT, errors);
        Long designation = master(row, ImportColumn.DESIGNATION, errors);
        Long grade = master(row, ImportColumn.GRADE, errors);
        Long shift = master(row, ImportColumn.SHIFT, errors);
        Long employmentType = master(row, ImportColumn.EMPLOYMENT_TYPE, errors);
        Integer probation = whole(row, ImportColumn.PROBATION_MONTHS, errors);
        Integer notice = whole(row, ImportColumn.NOTICE_PERIOD_DAYS, errors);
        BigDecimal experience = decimal(row, ImportColumn.EXPERIENCE_YEARS, errors);
        for (ImportColumn column : ImportColumn.values()) {
            if (column.required() && !row.values.containsKey(column)) {
                errors.add(column, "Required.");
            }
        }
        if (status != null && status != EmployeeStatus.ACTIVE && status != EmployeeStatus.PROBATION) {
            errors.add(ImportColumn.STATUS, "A new employee starts as Active or Probation.");
        }
        if (dob != null && joining != null && !dob.isBefore(joining)) {
            errors.add(ImportColumn.DATE_OF_BIRTH, "Must be before the joining date.");
        }
        if (confirmation != null && joining != null && confirmation.isBefore(joining)) {
            errors.add(ImportColumn.CONFIRMATION_DATE, "Can't be before joining.");
        }
        String bloodGroup = text(row, ImportColumn.BLOOD_GROUP);

        row.code = upper(text(row, ImportColumn.EMPLOYEE_CODE));
        row.managerCode = upper(text(row, ImportColumn.REPORTING_MANAGER));
        row.hrManagerCode = upper(text(row, ImportColumn.HR_MANAGER));

        AddressDto address = new AddressDto(text(row, ImportColumn.ADDRESS_LINE1), text(row, ImportColumn.ADDRESS_LINE2),
                text(row, ImportColumn.ADDRESS_LINE3), text(row, ImportColumn.CITY), state(row, errors),
                text(row, ImportColumn.COUNTRY), text(row, ImportColumn.POSTAL_CODE));
        try {
            EmployeeService.toAddress(address, "address.current");
        } catch (ValidationException ex) {
            ex.getFieldErrors().forEach((field, message) -> errors.add(
                    field.endsWith("postalCode") ? ImportColumn.POSTAL_CODE : ImportColumn.STATE, message));
        }
        if (!row.valid) {
            return;
        }
        row.request = new EmployeeCreateRequest(row.code,
                new PersonalDetails(firstName, text(row, ImportColumn.MIDDLE_NAME), lastName, gender, dob,
                        bloodGroup == null ? null : bloodGroup.toUpperCase(Locale.ROOT), marital,
                        text(row, ImportColumn.PERSONAL_EMAIL), text(row, ImportColumn.OFFICIAL_EMAIL),
                        mobile(text(row, ImportColumn.MOBILE)), text(row, ImportColumn.PREFERRED_NAME),
                        text(row, ImportColumn.ALTERNATE_PHONE)),
                joining, confirmation,
                new JobDetails(branch, department, designation, grade, shift, employmentType, null, status),
                text(row, ImportColumn.USERNAME),
                new AddressDetails(address, true, null),
                new EmploymentTerms(workMode, probation, notice, null),
                new EmergencyContact(text(row, ImportColumn.EMERGENCY_NAME), text(row, ImportColumn.EMERGENCY_RELATION),
                        text(row, ImportColumn.EMERGENCY_PHONE)),
                new Background(text(row, ImportColumn.QUALIFICATION), experience, null,
                        tags(text(row, ImportColumn.SKILLS)), tags(text(row, ImportColumn.LANGUAGES)), null, null, null));
    }

    /** Codes, official emails and usernames must be new – in the database and within the file. */
    private void checkUnique(ImportRow row, Errors errors, Map<String, ImportRow> byCode, Set<String> emails,
                             Set<String> usernames) {
        if (row.code != null) {
            if (employeeRepository.existsByEmployeeCode(row.code)) {
                errors.add(ImportColumn.EMPLOYEE_CODE, "Employee " + row.code + " already exists – this import adds new employees only.");
            } else if (byCode.putIfAbsent(row.code, row) != null) {
                errors.add(ImportColumn.EMPLOYEE_CODE, row.code + " appears twice in this file (row " + byCode.get(row.code).rowNumber + ").");
            }
        }
        String email = lower(text(row, ImportColumn.OFFICIAL_EMAIL));
        if (email != null) {
            if (employeeRepository.existsOfficialEmail(email, null)) {
                errors.add(ImportColumn.OFFICIAL_EMAIL, "Another employee already has this official email.");
            } else if (!emails.add(email)) {
                errors.add(ImportColumn.OFFICIAL_EMAIL, "This official email appears twice in the file.");
            }
        }
        String username = lower(text(row, ImportColumn.USERNAME));
        if (username != null) {
            String problem = userAccountService.assignProblem(username);
            if (problem != null) {
                errors.add(ImportColumn.USERNAME, problem);
            } else if (!usernames.add(username)) {
                errors.add(ImportColumn.USERNAME, "This account is given to two rows of the file.");
            }
        }
    }

    /** Manager codes: a current employee, or another row of this file (resolved when it is created). */
    private void checkManagers(ImportRow row, Errors errors, Map<String, ImportRow> byCode) {
        checkManager(row, row.managerCode, ImportColumn.REPORTING_MANAGER, errors, byCode);
        checkManager(row, row.hrManagerCode, ImportColumn.HR_MANAGER, errors, byCode);
    }

    private void checkManager(ImportRow row, String code, ImportColumn column, Errors errors,
                              Map<String, ImportRow> byCode) {
        if (code == null) {
            return;
        }
        if (code.equals(row.code)) {
            errors.add(column, "An employee can't be their own manager.");
            return;
        }
        if (byCode.containsKey(code)) {
            return;                                                   // created in this import
        }
        Optional<Employee> existing = employeeRepository.findByEmployeeCode(code);
        if (existing.isEmpty()) {
            errors.add(column, "No employee " + code + " – neither existing nor in this file.");
        } else if (existing.get().getStatus() == EmployeeStatus.EXITED) {
            errors.add(column, existing.get().fullName() + " (" + code + ") has left the company.");
        }
    }

    /** A → B → A inside the file can't be created in any order. */
    private static void checkManagerLoops(Parsed parsed, Map<String, ImportRow> byCode) {
        for (ImportRow row : parsed.rows) {
            Set<String> seen = new HashSet<>();
            String next = row.managerCode;
            while (next != null && byCode.containsKey(next)) {
                if (!seen.add(next)) {
                    parsed.errors.add(new RowError(row.rowNumber, ImportColumn.REPORTING_MANAGER.heading(),
                            "Reporting managers in this file form a loop (" + String.join(" → ", seen) + ")."));
                    row.valid = false;
                    break;
                }
                next = byCode.get(next).managerCode;
            }
        }
    }

    /** Bean Validation of the request (formats, lengths), reported against the template columns. */
    private void validateRequest(ImportRow row, Errors errors) {
        for (ConstraintViolation<EmployeeCreateRequest> violation : validator.validate(row.request)) {
            errors.add(columnOf(violation.getPropertyPath().toString()), violation.getMessage());
        }
    }

    private static final Map<String, ImportColumn> PROPERTY_COLUMNS = Map.ofEntries(
            Map.entry("employeeCode", ImportColumn.EMPLOYEE_CODE),
            Map.entry("personal.firstName", ImportColumn.FIRST_NAME),
            Map.entry("personal.middleName", ImportColumn.MIDDLE_NAME),
            Map.entry("personal.lastName", ImportColumn.LAST_NAME),
            Map.entry("personal.pseudoName", ImportColumn.PREFERRED_NAME),
            Map.entry("personal.gender", ImportColumn.GENDER),
            Map.entry("personal.dateOfBirth", ImportColumn.DATE_OF_BIRTH),
            Map.entry("personal.bloodGroup", ImportColumn.BLOOD_GROUP),
            Map.entry("personal.personalEmail", ImportColumn.PERSONAL_EMAIL),
            Map.entry("personal.officialEmail", ImportColumn.OFFICIAL_EMAIL),
            Map.entry("personal.mobile", ImportColumn.MOBILE),
            Map.entry("personal.alternatePhone", ImportColumn.ALTERNATE_PHONE),
            Map.entry("joiningDate", ImportColumn.JOINING_DATE),
            Map.entry("assignedUsername", ImportColumn.USERNAME),
            Map.entry("terms.probationMonths", ImportColumn.PROBATION_MONTHS),
            Map.entry("terms.noticePeriodDays", ImportColumn.NOTICE_PERIOD_DAYS),
            Map.entry("emergency.name", ImportColumn.EMERGENCY_NAME),
            Map.entry("emergency.relation", ImportColumn.EMERGENCY_RELATION),
            Map.entry("emergency.phone", ImportColumn.EMERGENCY_PHONE),
            Map.entry("background.qualification", ImportColumn.QUALIFICATION),
            Map.entry("background.experienceYears", ImportColumn.EXPERIENCE_YEARS),
            Map.entry("background.skills", ImportColumn.SKILLS),
            Map.entry("background.languages", ImportColumn.LANGUAGES),
            Map.entry("address.current.line1", ImportColumn.ADDRESS_LINE1),
            Map.entry("address.current.line2", ImportColumn.ADDRESS_LINE2),
            Map.entry("address.current.line3", ImportColumn.ADDRESS_LINE3),
            Map.entry("address.current.city", ImportColumn.CITY),
            Map.entry("address.current.country", ImportColumn.COUNTRY),
            Map.entry("address.current.postalCode", ImportColumn.POSTAL_CODE));

    static ImportColumn columnOf(String propertyPath) {
        String path = propertyPath.replaceAll("\\[\\d*]", "").replace(".<list element>", "");
        return PROPERTY_COLUMNS.getOrDefault(path, null);
    }

    // ------------------------------------------------------------------ creating

    /** Creates every row (managers first) inside the caller's transaction; any failure undoes all. */
    private int createAll(List<ImportRow> rows) {
        Map<String, Long> createdIds = new HashMap<>();
        List<ImportRow> pending = new ArrayList<>(rows);
        int created = 0;
        while (!pending.isEmpty()) {
            List<ImportRow> ready = pending.stream()
                    .filter(row -> isReady(row.managerCode, createdIds, pending) && isReady(row.hrManagerCode, createdIds, pending))
                    .toList();
            if (ready.isEmpty()) {
                ImportRow stuck = pending.get(0);
                throw new RowFailure(stuck.rowNumber, ImportColumn.REPORTING_MANAGER.heading(),
                        "Couldn't order the managers in this file.");
            }
            for (ImportRow row : ready) {
                EmployeeResponse saved = create(row, createdIds);
                if (row.code != null) {
                    createdIds.put(row.code, saved.id());
                }
                created++;
            }
            pending.removeAll(ready);
        }
        return created;
    }

    /** A manager code is ready when it isn't a row still waiting in this file. */
    private static boolean isReady(String managerCode, Map<String, Long> createdIds, List<ImportRow> pending) {
        return managerCode == null || createdIds.containsKey(managerCode)
                || pending.stream().noneMatch(row -> managerCode.equals(row.code));
    }

    private EmployeeResponse create(ImportRow row, Map<String, Long> createdIds) {
        EmployeeCreateRequest r = row.request;
        JobDetails job = new JobDetails(r.job().branchId(), r.job().departmentId(), r.job().designationId(),
                r.job().gradeId(), r.job().shiftId(), r.job().employmentTypeId(), managerId(row.managerCode, createdIds),
                r.job().status());
        EmploymentTerms terms = new EmploymentTerms(r.terms().workMode(), r.terms().probationMonths(),
                r.terms().noticePeriodDays(), managerId(row.hrManagerCode, createdIds));
        try {
            return employeeService.create(new EmployeeCreateRequest(r.employeeCode(), r.personal(), r.joiningDate(),
                    r.confirmationDate(), job, r.assignedUsername(), r.address(), terms, r.emergency(), r.background()));
        } catch (ValidationException ex) {
            Map.Entry<String, String> first = ex.getFieldErrors().entrySet().stream().findFirst().orElse(null);
            ImportColumn column = first == null ? null : columnOf(first.getKey());
            throw new RowFailure(row.rowNumber, column == null ? FILE : column.heading(),
                    first == null ? ex.getMessage() : first.getValue());
        } catch (HrmsException ex) {
            throw new RowFailure(row.rowNumber, FILE, ex.getMessage());
        }
    }

    private Long managerId(String code, Map<String, Long> createdIds) {
        if (code == null) {
            return null;
        }
        Long id = createdIds.get(code);
        return id != null ? id : employeeRepository.findByEmployeeCode(code).map(Employee::getId).orElse(null);
    }

    /** A row failed while saving – the transaction is rolled back and the report names the row. */
    static final class RowFailure extends RuntimeException {
        final int row;
        final String column;

        RowFailure(int row, String column, String message) {
            super(message);
            this.row = row;
            this.column = column;
        }
    }

    // ------------------------------------------------------------------ cell readers

    /** Collects the problems of one row. */
    private static final class Errors {
        final ImportRow row;
        final List<RowError> all;

        Errors(ImportRow row, List<RowError> all) {
            this.row = row;
            this.all = all;
        }

        void add(ImportColumn column, String message) {
            row.valid = false;
            all.add(new RowError(row.rowNumber, column == null ? FILE : column.heading(), message));
        }
    }

    private static String text(ImportRow row, ImportColumn column) {
        Object value = row.values.get(column);
        if (value instanceof LocalDate date) {
            return date.toString();
        }
        return value == null ? null : value.toString().trim();
    }

    private static LocalDate date(ImportRow row, ImportColumn column, Errors errors) {
        Object value = row.values.get(column);
        if (value == null || value instanceof LocalDate) {
            return (LocalDate) value;
        }
        String text = value.toString().trim();
        for (DateTimeFormatter format : DATE_FORMATS) {
            try {
                return LocalDate.parse(text, format);
            } catch (DateTimeParseException ignored) {
                // try the next format
            }
        }
        errors.add(column, "Not a date: \"" + text + "\" – use e.g. 15-04-2026.");
        return null;
    }

    /** "Male", "MALE", "notice period" → the enum constant; reports the allowed values otherwise. */
    private static <E extends Enum<E>> E choice(ImportRow row, ImportColumn column, Class<E> type, Errors errors) {
        String text = text(row, column);
        if (text == null) {
            return null;
        }
        String key = text.trim().replace(' ', '_').replace('-', '_').toUpperCase(Locale.ROOT);
        try {
            return Enum.valueOf(type, key);
        } catch (IllegalArgumentException ex) {
            errors.add(column, "\"" + text + "\" isn't allowed – use " + column.hint() + ".");
            return null;
        }
    }

    /** "ENG – Engineering" or "ENG" → the active master's id. */
    private Long master(ImportRow row, ImportColumn column, Errors errors) {
        String text = text(row, column);
        if (text == null) {
            return null;
        }
        String code = text.split("\\s+[–-]\\s+", 2)[0].trim();
        Optional<MasterData> master = lookup.activeByCode(column.master(), code);
        if (master.isEmpty()) {
            errors.add(column, "No active " + column.heading().toLowerCase(Locale.ROOT) + " with code \"" + code
                    + "\" – pick one from the drop-down.");
            return null;
        }
        return master.get().getId();
    }

    private static Integer whole(ImportRow row, ImportColumn column, Errors errors) {
        BigDecimal value = decimal(row, column, errors);
        if (value == null) {
            return null;
        }
        if (value.stripTrailingZeros().scale() > 0) {
            errors.add(column, "Use a whole number.");
            return null;
        }
        return value.intValue();
    }

    private static BigDecimal decimal(ImportRow row, ImportColumn column, Errors errors) {
        String text = text(row, column);
        if (text == null) {
            return null;
        }
        try {
            return new BigDecimal(text.replace(",", ""));
        } catch (NumberFormatException ex) {
            errors.add(column, "Not a number: \"" + text + "\".");
            return null;
        }
    }

    /** A state of India by name ("Maharashtra") or code ("MAHARASHTRA"); free text abroad. */
    private static String state(ImportRow row, Errors errors) {
        String text = text(row, ImportColumn.STATE);
        String country = text(row, ImportColumn.COUNTRY);
        if (text == null || (country != null && !country.equalsIgnoreCase("India"))) {
            return text;
        }
        return Arrays.stream(IndianState.values())
                .filter(state -> state.label().equalsIgnoreCase(text) || state.name().equalsIgnoreCase(text.replace(' ', '_')))
                .map(Enum::name)
                .findFirst()
                .orElseGet(() -> {
                    errors.add(ImportColumn.STATE, "\"" + text + "\" isn't a state of India – pick one from the drop-down.");
                    return null;
                });
    }

    /** Excel turns 9876543210 into a number; "+91 98765 43210" → "+919876543210". */
    private static String mobile(String text) {
        return text == null ? null : text.replace(" ", "").replace("-", "");
    }

    private static List<String> tags(String text) {
        if (text == null) {
            return List.of();
        }
        return Arrays.stream(text.split(",")).map(String::trim).filter(tag -> !tag.isEmpty()).toList();
    }

    private static String upper(String text) {
        return text == null ? null : text.trim().toUpperCase(Locale.ROOT);
    }

    private static String lower(String text) {
        return text == null ? null : text.trim().toLowerCase(Locale.ROOT);
    }

    private static ImportReport report(Parsed parsed, boolean imported, int created) {
        Map<Integer, Boolean> rowsWithErrors = new LinkedHashMap<>();
        parsed.errors.forEach(error -> rowsWithErrors.put(error.row(), true));
        int valid = (int) parsed.rows.stream().filter(row -> !rowsWithErrors.containsKey(row.rowNumber)).count();
        List<RowError> sorted = new ArrayList<>(parsed.errors);
        sorted.sort((a, b) -> Integer.compare(a.row(), b.row()));
        return new ImportReport(parsed.rows.size(), valid, imported, created, sorted);
    }
}
