package com.meetech.hrms.employee.service;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

import com.meetech.hrms.organization.service.OrganizationLookupService.MasterKind;

/**
 * The columns of the employee import template, in template order. The heading is what HR sees (a
 * required column ends with " *"); headings are matched ignoring case, spaces and the star, so the
 * columns may be in any order.
 */
public enum ImportColumn {

    EMPLOYEE_CODE("Employee code", false, Kind.TEXT, "Leave empty to generate EMP0001…"),
    FIRST_NAME("First name", true, Kind.TEXT, null),
    MIDDLE_NAME("Middle name", false, Kind.TEXT, null),
    LAST_NAME("Last name", true, Kind.TEXT, null),
    PREFERRED_NAME("Preferred name", false, Kind.TEXT, null),
    GENDER("Gender", true, Kind.CHOICE, "Male, Female or Other"),
    DATE_OF_BIRTH("Date of birth", true, Kind.DATE, null),
    BLOOD_GROUP("Blood group", false, Kind.CHOICE, "A+, A-, B+, B-, AB+, AB-, O+ or O-"),
    MARITAL_STATUS("Marital status", false, Kind.CHOICE, "Single, Married, Divorced, Widowed or Separated"),
    PERSONAL_EMAIL("Personal email", false, Kind.TEXT, null),
    OFFICIAL_EMAIL("Official email", false, Kind.TEXT, "Unique per employee"),
    MOBILE("Mobile", false, Kind.TEXT, "10-digit Indian mobile number"),
    ALTERNATE_PHONE("Alternate phone", false, Kind.TEXT, null),
    JOINING_DATE("Joining date", true, Kind.DATE, null),
    CONFIRMATION_DATE("Confirmation date", false, Kind.DATE, null),
    STATUS("Status", true, Kind.CHOICE, "Active or Probation"),
    BRANCH("Branch", true, Kind.MASTER, null, MasterKind.BRANCH),
    DEPARTMENT("Department", true, Kind.MASTER, null, MasterKind.DEPARTMENT),
    DESIGNATION("Designation", true, Kind.MASTER, null, MasterKind.DESIGNATION),
    GRADE("Grade", false, Kind.MASTER, null, MasterKind.GRADE),
    SHIFT("Shift", false, Kind.MASTER, null, MasterKind.SHIFT),
    EMPLOYMENT_TYPE("Employment type", true, Kind.MASTER, null, MasterKind.EMPLOYMENT_TYPE),
    REPORTING_MANAGER("Reporting manager code", false, Kind.TEXT,
            "Employee code of an existing employee or of another row in this file"),
    HR_MANAGER("HR manager code", false, Kind.TEXT, "Employee code (existing employee or a row in this file)"),
    WORK_MODE("Work mode", false, Kind.CHOICE, "Office, Remote or Hybrid"),
    PROBATION_MONTHS("Probation (months)", false, Kind.NUMBER, "0 to 24"),
    NOTICE_PERIOD_DAYS("Notice period (days)", false, Kind.NUMBER, "0 to 365"),
    ADDRESS_LINE1("Address line 1", false, Kind.TEXT, "Current address"),
    ADDRESS_LINE2("Address line 2", false, Kind.TEXT, null),
    ADDRESS_LINE3("Address line 3", false, Kind.TEXT, null),
    CITY("City", false, Kind.TEXT, null),
    STATE("State", false, Kind.CHOICE, "A state of India from the list (free text outside India)"),
    POSTAL_CODE("PIN code", false, Kind.TEXT, "6 digits in India"),
    COUNTRY("Country", false, Kind.TEXT, "Empty = India"),
    EMERGENCY_NAME("Emergency contact name", false, Kind.TEXT, null),
    EMERGENCY_RELATION("Emergency contact relation", false, Kind.TEXT, null),
    EMERGENCY_PHONE("Emergency contact phone", false, Kind.TEXT, null),
    QUALIFICATION("Qualification", false, Kind.TEXT, null),
    EXPERIENCE_YEARS("Experience (years)", false, Kind.NUMBER, "Before joining, e.g. 3.5"),
    SKILLS("Skills", false, Kind.TEXT, "Comma-separated, e.g. Java, SQL"),
    LANGUAGES("Languages", false, Kind.TEXT, "Comma-separated, e.g. English, Hindi"),
    USERNAME("User account (username)", false, Kind.TEXT, "An account created in Setup → Users, not yet assigned");

    /** How a cell is read. */
    public enum Kind { TEXT, DATE, NUMBER, CHOICE, MASTER }

    private final String heading;
    private final boolean required;
    private final Kind kind;
    private final String hint;
    private final MasterKind master;

    ImportColumn(String heading, boolean required, Kind kind, String hint) {
        this(heading, required, kind, hint, null);
    }

    ImportColumn(String heading, boolean required, Kind kind, String hint, MasterKind master) {
        this.heading = heading;
        this.required = required;
        this.kind = kind;
        this.hint = hint;
        this.master = master;
    }

    /** The heading as written in the template, e.g. "First name *". */
    public String templateHeading() {
        return required ? heading + " *" : heading;
    }

    public String heading() {
        return heading;
    }

    public boolean required() {
        return required;
    }

    public Kind kind() {
        return kind;
    }

    public String hint() {
        return hint;
    }

    public MasterKind master() {
        return master;
    }

    /** The column a heading cell names, if any ("first name*", "First Name" → FIRST_NAME). */
    public static Optional<ImportColumn> fromHeading(String text) {
        String key = normalize(text);
        return Arrays.stream(values()).filter(column -> normalize(column.heading).equals(key)).findFirst();
    }

    private static String normalize(String text) {
        return text == null ? "" : text.replace("*", "").replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
    }
}
