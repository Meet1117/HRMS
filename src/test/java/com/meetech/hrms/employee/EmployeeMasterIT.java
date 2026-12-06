package com.meetech.hrms.employee;

import static com.meetech.hrms.support.Xsrf.xsrf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.jayway.jsonpath.JsonPath;
import com.meetech.hrms.AbstractIntegrationTest;
import com.meetech.hrms.auth.entity.User;
import com.meetech.hrms.employee.service.ImportColumn;
import com.meetech.hrms.organization.entity.Branch;
import com.meetech.hrms.organization.entity.Department;
import com.meetech.hrms.organization.entity.Designation;
import com.meetech.hrms.organization.entity.EmploymentType;
import com.meetech.hrms.organization.entity.IndianState;
import com.meetech.hrms.organization.repository.BranchRepository;
import com.meetech.hrms.organization.repository.DepartmentRepository;
import com.meetech.hrms.organization.repository.DesignationRepository;
import com.meetech.hrms.organization.repository.EmploymentTypeRepository;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Step 4 – the full employee record, exit / re-join, the list filters and Excel import / export. */
class EmployeeMasterIT extends AbstractIntegrationTest {

    private static final String PASSWORD = "Correct#Pass1";
    private static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    @Autowired private BranchRepository branchRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private DesignationRepository designationRepository;
    @Autowired private EmploymentTypeRepository employmentTypeRepository;
    @Autowired private JdbcTemplate jdbc;

    private MockHttpSession hr;
    private long branchId;
    private long departmentId;
    private long designationId;
    private long employmentTypeId;
    private String branchCode;
    private String departmentCode;
    private String designationCode;

    @BeforeEach
    void setUp() throws Exception {
        hr = signIn(createUserWithRoles(PASSWORD, "EMPLOYEE", "HR"), PASSWORD);
        Branch branch = new Branch();
        branch.setCode(branchCode = code());
        branch.setName("Pune");
        branch.setState(IndianState.MAHARASHTRA);
        branchId = branchRepository.save(branch).getId();
        Department department = new Department();
        department.setCode(departmentCode = code());
        department.setName("Engineering");
        departmentId = departmentRepository.save(department).getId();
        Designation designation = new Designation();
        designation.setCode(designationCode = code());
        designation.setName("Engineer " + designationCode);
        designationId = designationRepository.save(designation).getId();
        employmentTypeId = employmentTypeRepository.findAll().stream()
                .filter(type -> "PERMANENT".equals(type.getCode())).findFirst().map(EmploymentType::getId).orElseThrow();
    }

    // ------------------------------------------------------------------ the full record

    @Test
    void shouldSaveTheFullRecord_andReturnEverySection() throws Exception {
        long hrManager = createdId(create(null, null, null));
        String json = send(hr, post("/api/v1/employees"), createJson(code(), email(), null, """
                ,"address":{"current":{"line1":"Flat 4, Sai Residency","city":"Pune","state":"maharashtra","postalCode":"411045"},
                            "permanentSameAsCurrent":true},
                 "terms":{"workMode":"HYBRID","probationMonths":6,"noticePeriodDays":60,"hrManagerId":%d},
                 "emergency":{"name":"Asha Patel","relation":"Mother","phone":"+91 98250 12345"},
                 "background":{"qualification":"B.Tech","experienceYears":3.5,"skills":["Java"," java ","SQL"],
                               "languages":["English","Gujarati"],"licenseNumber":"GJ01 2020","licenseIssueDate":"2020-01-01",
                               "licenseExpiryDate":"2030-01-01"}""".formatted(hrManager)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.pseudoName").value("Raj"))
                .andExpect(jsonPath("$.data.alternatePhone").value("02012345678"))
                .andExpect(jsonPath("$.data.address.current.state").value("MAHARASHTRA"))
                .andExpect(jsonPath("$.data.address.current.country").value("India"))
                .andExpect(jsonPath("$.data.address.permanentSameAsCurrent").value(true))
                .andExpect(jsonPath("$.data.address.permanent.line1").value("Flat 4, Sai Residency"))
                .andExpect(jsonPath("$.data.terms.workMode").value("HYBRID"))
                .andExpect(jsonPath("$.data.terms.hrManager.id").value(hrManager))
                .andExpect(jsonPath("$.data.terms.probationEndDate").value("2026-10-01"))     // joined 2026-04-01 + 6 months
                .andExpect(jsonPath("$.data.emergency.relation").value("Mother"))
                .andExpect(jsonPath("$.data.background.skills", contains("Java", "SQL")))     // duplicates dropped
                .andExpect(jsonPath("$.data.background.experienceYears").value(3.5))
                .andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(json, "$.data.id")).longValue();

        // A tab saves only its part: sections sent as null stay as they are
        Map<String, Object> current = JsonPath.read(json, "$.data");
        send(hr, put("/api/v1/employees/" + id), """
                {"personal":{"firstName":"Rajesh","lastName":"Patel","gender":"MALE","dateOfBirth":"1995-06-15",
                             "officialEmail":"%s","mobile":"9876543210"},
                 "joiningDate":"2026-04-01","hrRemarks":"Strong performer","version":%s}"""
                .formatted(current.get("officialEmail"), current.get("version")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pseudoName").doesNotExist())
                .andExpect(jsonPath("$.data.address.current.city").value("Pune"))
                .andExpect(jsonPath("$.data.terms.noticePeriodDays").value(60))
                .andExpect(jsonPath("$.data.background.languages", contains("English", "Gujarati")))
                .andExpect(jsonPath("$.data.hrRemarks").value("Strong performer"));
    }

    @Test
    void shouldCheckAddresses_strictInIndia_freeAbroad() throws Exception {
        send(hr, post("/api/v1/employees"), createJson(code(), email(), null,
                ",\"address\":{\"current\":{\"state\":\"Gujrat\",\"postalCode\":\"411\"},\"permanentSameAsCurrent\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors['address.current.state']").value("Choose a state from the list."));
        send(hr, post("/api/v1/employees"), createJson(code(), email(), null,
                ",\"address\":{\"current\":{\"state\":\"GUJARAT\",\"postalCode\":\"0123\"},\"permanentSameAsCurrent\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors['address.current.postalCode']").value("An Indian PIN code has 6 digits."));
        send(hr, post("/api/v1/employees"), createJson(code(), email(), null, """
                ,"address":{"current":{"city":"Pune","state":"MAHARASHTRA","postalCode":"411001"},
                            "permanentSameAsCurrent":false,
                            "permanent":{"city":"Dubai","state":"Dubai Emirate","country":"UAE","postalCode":"00000"}}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.address.permanent.country").value("UAE"))
                .andExpect(jsonPath("$.data.address.permanent.state").value("Dubai Emirate"));
    }

    @Test
    void shouldShowHrNotesOnlyToPeopleWhoCanEditEmployees() throws Exception {
        long manager = createdId(create(null, null, null));
        long report = createdId(create(manager, null, null));
        String version = versionOf(report);
        send(hr, put("/api/v1/employees/" + report), updateJson(report, version, ",\"hrRemarks\":\"Salary review due\""))
                .andExpect(jsonPath("$.data.hrRemarks").value("Salary review due"));

        MockHttpSession managerSession = signInAs(manager, "MANAGER");
        mockMvc.perform(get("/api/v1/employees/" + report).session(managerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.hrRemarks").doesNotExist());
    }

    // ------------------------------------------------------------------ exit / re-join

    @Test
    void shouldExitAndRejoin_switchingTheAccountOffAndOn() throws Exception {
        User account = createUserWithRoles(PASSWORD, "EMPLOYEE");
        long id = createdId(create(null, account.getUsername(), null));
        MockHttpSession accountSession = signIn(account, PASSWORD);
        String today = LocalDate.now(ZoneId.of("Asia/Kolkata")).toString();

        send(hr, post("/api/v1/employees/" + id + "/exit"), "{\"exitDate\":\"" + today + "\",\"exitReason\":\"\",\"version\":" + versionOf(id) + "}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.exitReason").value("Enter the reason for leaving."));
        send(hr, post("/api/v1/employees/" + id + "/exit"),
                "{\"exitDate\":\"" + today + "\",\"exitReason\":\"Higher studies\",\"version\":" + versionOf(id) + "}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("EXITED"))
                .andExpect(jsonPath("$.data.exitReason").value("Higher studies"))
                .andExpect(jsonPath("$.data.assignedUser.active").value(false));
        mockMvc.perform(get("/api/v1/auth/me").session(accountSession)).andExpect(status().isUnauthorized());
        send(hr, post("/api/v1/employees/" + id + "/exit"),
                "{\"exitDate\":\"" + today + "\",\"exitReason\":\"Again\",\"version\":" + versionOf(id) + "}")
                .andExpect(status().isUnprocessableContent());

        // Re-join must come after the last working day
        send(hr, post("/api/v1/employees/" + id + "/rejoin"),
                "{\"rejoinDate\":\"" + today + "\",\"status\":\"ACTIVE\",\"version\":" + versionOf(id) + "}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.rejoinDate").exists());
        jdbc.update("UPDATE employees SET exit_date = exit_date - 10 WHERE id = ?", id);   // left 10 days ago
        jdbc.update("UPDATE employee_job_history SET effective_from = effective_from - 10 WHERE employee_id = ? AND change_type = 'STATUS_CHANGE'", id);
        send(hr, post("/api/v1/employees/" + id + "/rejoin"),
                "{\"rejoinDate\":\"" + today + "\",\"status\":\"PROBATION\",\"reason\":\"Back after studies\",\"version\":" + versionOf(id) + "}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PROBATION"))
                .andExpect(jsonPath("$.data.exitDate").doesNotExist())
                .andExpect(jsonPath("$.data.assignedUser.active").value(true));
        signIn(account, PASSWORD);
        mockMvc.perform(get("/api/v1/employees/" + id + "/job-history").session(hr))
                .andExpect(jsonPath("$.data[0].reason").value("Re-joined: Back after studies"))
                .andExpect(jsonPath("$.data[1].reason").value("Exit: Higher studies"))
                .andExpect(jsonPath("$.data[1].status").value("EXITED"));
    }

    // ------------------------------------------------------------------ list, options

    @Test
    void shouldFilterTheList_andShowWhoHasAnAccount() throws Exception {
        String tag = UUID.randomUUID().toString().substring(0, 6);
        User account = createUserWithRoles(PASSWORD, "EMPLOYEE");
        long withAccount = createdId(send(hr, post("/api/v1/employees"), createJson(code(), email(), account.getUsername(), "")
                .replace("\"pseudoName\":\"Raj\"", "\"pseudoName\":\"Pk" + tag + "\"")));
        long exited = createdId(create(null, null, null));
        String today = LocalDate.now(ZoneId.of("Asia/Kolkata")).toString();
        send(hr, post("/api/v1/employees/" + exited + "/exit"),
                "{\"exitDate\":\"" + today + "\",\"exitReason\":\"Moved\",\"version\":" + versionOf(exited) + "}").andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/employees?search=pk" + tag).session(hr))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(withAccount))
                .andExpect(jsonPath("$.data[0].accountStatus").value("ACTIVE"))
                .andExpect(jsonPath("$.data[0].employmentTypeName").exists());
        mockMvc.perform(get("/api/v1/employees?status=CURRENT&designationId=" + designationId + "&size=100").session(hr))
                .andExpect(jsonPath("$.data[*].id", hasItem((int) withAccount)))
                .andExpect(jsonPath("$.data[*].id", not(hasItem((int) exited))));
        mockMvc.perform(get("/api/v1/employees?status=EXITED&designationId=" + designationId).session(hr))
                .andExpect(jsonPath("$.data[*].id", hasItem((int) exited)))
                .andExpect(jsonPath("$.data[0].accountStatus").value("NONE"));
        mockMvc.perform(get("/api/v1/employees?status=GONE").session(hr)).andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/employees/options").session(hr))
                .andExpect(jsonPath("$.data[*].id", hasItem((int) withAccount)))
                .andExpect(jsonPath("$.data[*].id", not(hasItem((int) exited))));
        MockHttpSession employee = signIn(createUserWithRoles(PASSWORD, "EMPLOYEE"), PASSWORD);
        mockMvc.perform(get("/api/v1/employees/options").session(employee)).andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------ Excel

    @Test
    void shouldExportTheList_withoutSensitiveIds() throws Exception {
        long id = createdId(create(null, null, null));
        String code = JsonPath.read(mockMvc.perform(get("/api/v1/employees/" + id).session(hr))
                .andReturn().getResponse().getContentAsString(), "$.data.employeeCode");

        byte[] file = mockMvc.perform(get("/api/v1/employees/export?designationId=" + designationId).session(hr))
                .andExpect(status().isOk())
                .andExpect(content().contentType(XLSX))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("employees-")))
                .andReturn().getResponse().getContentAsByteArray();

        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(file))) {
            Sheet sheet = workbook.getSheet("Employees");
            List<String> headings = new ArrayList<>();
            sheet.getRow(0).forEach(cell -> headings.add(cell.getStringCellValue()));
            assertThat(headings).contains("Employee code", "Designation", "Reporting manager code", "User account")
                    .doesNotContain("PAN", "Aadhaar", "Account number");
            assertThat(sheet.getRow(1).getCell(0).getStringCellValue()).isEqualTo(code);
        }
    }

    @Test
    void shouldGiveATemplate_withEveryColumnAndDropDowns() throws Exception {
        byte[] file = mockMvc.perform(get("/api/v1/employees/import/template").session(hr))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();

        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(file))) {
            Row header = workbook.getSheet("Employees").getRow(0);
            assertThat(header.getCell(1).getStringCellValue()).isEqualTo("First name *");
            assertThat(header.getLastCellNum()).isEqualTo((short) ImportColumn.values().length);
            assertThat(workbook.getSheet("Instructions")).isNotNull();
            assertThat(workbook.getSheet("Employees").getDataValidations()).isNotEmpty();
            assertThat(workbook.isSheetHidden(workbook.getSheetIndex("Lists"))).isTrue();
        }
        MockHttpSession manager = signIn(createUserWithRoles(PASSWORD, "EMPLOYEE", "MANAGER"), PASSWORD);
        mockMvc.perform(get("/api/v1/employees/import/template").session(manager)).andExpect(status().isForbidden());
    }

    @Test
    void shouldReportEveryProblem_andSaveNothing() throws Exception {
        long before = countEmployees();
        String existing = JsonPath.read(mockMvc.perform(get("/api/v1/employees/" + createdId(create(null, null, null))).session(hr))
                .andReturn().getResponse().getContentAsString(), "$.data.employeeCode");
        String dup = code();
        byte[] file = workbook(List.of(
                row(Map.of(ImportColumn.EMPLOYEE_CODE, existing)),                                         // row 2: exists
                row(Map.of(ImportColumn.EMPLOYEE_CODE, dup, ImportColumn.GENDER, "Robot")),                // row 3: bad gender
                row(Map.of(ImportColumn.EMPLOYEE_CODE, dup, ImportColumn.DEPARTMENT, "NOPE – Nothing")),   // row 4: dup + master
                row(Map.of(ImportColumn.FIRST_NAME, "", ImportColumn.REPORTING_MANAGER, "ZZ999999")),       // row 5: required + manager
                row(Map.of(ImportColumn.USERNAME, "no-such-account-" + code()))));                         // row 6: account

        importCall("/api/v1/employees/import/check", file)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.imported").value(false))
                .andExpect(jsonPath("$.data.totalRows").value(5))
                .andExpect(jsonPath("$.data.validRows").value(0))
                .andExpect(jsonPath("$.data.errors[?(@.row == 2)].column", hasItem("Employee code")))
                .andExpect(jsonPath("$.data.errors[?(@.row == 3)].column", hasItem("Gender")))
                .andExpect(jsonPath("$.data.errors[?(@.row == 4)].column", hasItem("Department")))
                .andExpect(jsonPath("$.data.errors[?(@.row == 4)].message", hasItem(org.hamcrest.Matchers.containsString("appears twice"))))
                .andExpect(jsonPath("$.data.errors[?(@.row == 5)].column", hasItem("First name")))
                .andExpect(jsonPath("$.data.errors[?(@.row == 5)].column", hasItem("Reporting manager code")))
                .andExpect(jsonPath("$.data.errors[?(@.row == 6)].column", hasItem("User account (username)")));
        importCall("/api/v1/employees/import", file).andExpect(jsonPath("$.data.imported").value(false));
        assertThat(countEmployees()).isEqualTo(before + 1);                   // only the one created above
    }

    /** A report can come before its manager in the file – managers are created first. */
    @Test
    void shouldImportAValidFile_withAManagerFromTheSameFile() throws Exception {
        long before = countEmployees();
        String managerCode = code();
        String reportCode = code();
        User account = createUserWithRoles(PASSWORD, "EMPLOYEE");
        byte[] file = workbook(List.of(
                row(Map.of(ImportColumn.EMPLOYEE_CODE, reportCode, ImportColumn.FIRST_NAME, "Riya",
                        ImportColumn.REPORTING_MANAGER, managerCode.toLowerCase(), ImportColumn.USERNAME, account.getUsername(),
                        ImportColumn.SKILLS, "Excel, Tally", ImportColumn.STATE, "Gujarat")),
                row(Map.of(ImportColumn.EMPLOYEE_CODE, managerCode, ImportColumn.FIRST_NAME, "Mohan",
                        ImportColumn.JOINING_DATE, "01-03-2024", ImportColumn.STATUS, "Active"))));

        importCall("/api/v1/employees/import/check", file)
                .andExpect(jsonPath("$.data.errors.length()").value(0))
                .andExpect(jsonPath("$.data.validRows").value(2));
        importCall("/api/v1/employees/import", file)
                .andExpect(jsonPath("$.data.imported").value(true))
                .andExpect(jsonPath("$.data.created").value(2))
                .andExpect(jsonPath("$.message").value("2 employees imported"));

        assertThat(countEmployees()).isEqualTo(before + 2);
        Long reportId = jdbc.queryForObject("SELECT id FROM employees WHERE employee_code = ?", Long.class, reportCode);
        mockMvc.perform(get("/api/v1/employees/" + reportId).session(hr))
                .andExpect(jsonPath("$.data.reportingManager.code").value(managerCode))
                .andExpect(jsonPath("$.data.assignedUser.username").value(account.getUsername()))
                .andExpect(jsonPath("$.data.background.skills", contains("Excel", "Tally")))
                .andExpect(jsonPath("$.data.address.current.state").value("GUJARAT"))
                .andExpect(jsonPath("$.data.status").value("PROBATION"));
        // Importing the same file again: both codes exist now → nothing saved
        importCall("/api/v1/employees/import", file)
                .andExpect(jsonPath("$.data.imported").value(false))
                .andExpect(jsonPath("$.data.errors.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)));
    }

    @Test
    void shouldRefuseFilesThatAreNotTheTemplate() throws Exception {
        importCall("/api/v1/employees/import/check", "hello".getBytes(), "notes.txt")
                .andExpect(jsonPath("$.data.errors[0].message").value("Upload an Excel file (.xlsx) – download the template first."));
        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            wb.createSheet("Employees").createRow(0).createCell(0).setCellValue("Name");
            importCall("/api/v1/employees/import/check", bytes(wb), "x.xlsx")
                    .andExpect(jsonPath("$.data.errors[?(@.column == 'First name')].message", hasItem("Column missing – use the template's headings.")));
        }
    }

    // ------------------------------------------------------------------ helpers

    private ResultActions create(Long managerId, String username, String extra) throws Exception {
        String json = createJson(code(), email(), username, extra == null ? "" : extra);
        if (managerId != null) {
            json = json.replace("\"reportingManagerId\":null", "\"reportingManagerId\":" + managerId);
        }
        return send(hr, post("/api/v1/employees"), json);
    }

    private String createJson(String code, String officialEmail, String username, String extra) {
        return """
                {"employeeCode":"%s","assignedUsername":%s,
                 "personal":{"firstName":"Test","lastName":"Person","pseudoName":"Raj","gender":"FEMALE","dateOfBirth":"1995-06-15",
                             "officialEmail":"%s","mobile":"9876543210","alternatePhone":"02012345678"},
                 "joiningDate":"2026-04-01",
                 "job":{"branchId":%d,"departmentId":%d,"designationId":%d,"employmentTypeId":%d,
                        "reportingManagerId":null,"status":"ACTIVE"}%s}"""
                .formatted(code, username == null ? "null" : "\"" + username + "\"", officialEmail, branchId, departmentId,
                        designationId, employmentTypeId, extra);
    }

    private String updateJson(long id, String version, String extra) throws Exception {
        Map<String, Object> e = JsonPath.read(mockMvc.perform(get("/api/v1/employees/" + id).session(hr))
                .andReturn().getResponse().getContentAsString(), "$.data");
        return """
                {"personal":{"firstName":"%s","lastName":"%s","gender":"%s","dateOfBirth":"%s","officialEmail":"%s"},
                 "joiningDate":"%s","version":%s%s}"""
                .formatted(e.get("firstName"), e.get("lastName"), e.get("gender"), e.get("dateOfBirth"), e.get("officialEmail"),
                        e.get("joiningDate"), version, extra);
    }

    private String versionOf(long id) throws Exception {
        return String.valueOf((Object) JsonPath.read(mockMvc.perform(get("/api/v1/employees/" + id).session(hr))
                .andReturn().getResponse().getContentAsString(), "$.data.version"));
    }

    private MockHttpSession signInAs(long employeeId, String role) throws Exception {
        User user = createUserWithRoles(PASSWORD, "EMPLOYEE", role);
        user.setEmployeeId(employeeId);
        userRepository.save(user);
        return signIn(user, PASSWORD);
    }

    /** A valid import row, with some values replaced. */
    private Map<ImportColumn, String> row(Map<ImportColumn, String> overrides) {
        Map<ImportColumn, String> values = new java.util.EnumMap<>(ImportColumn.class);
        values.put(ImportColumn.FIRST_NAME, "Imported");
        values.put(ImportColumn.LAST_NAME, "Person");
        values.put(ImportColumn.GENDER, "Female");
        values.put(ImportColumn.DATE_OF_BIRTH, "1994-02-10");
        values.put(ImportColumn.JOINING_DATE, "15-Apr-2026");
        values.put(ImportColumn.STATUS, "Probation");
        values.put(ImportColumn.BRANCH, branchCode + " – Pune");
        values.put(ImportColumn.DEPARTMENT, departmentCode);
        values.put(ImportColumn.DESIGNATION, designationCode.toLowerCase());
        values.put(ImportColumn.EMPLOYMENT_TYPE, "PERMANENT – Permanent");
        values.put(ImportColumn.OFFICIAL_EMAIL, email());
        values.put(ImportColumn.MOBILE, "9876543210");
        values.putAll(overrides);
        return values;
    }

    /** An .xlsx in the template's layout (headings in template order). */
    private static byte[] workbook(List<Map<ImportColumn, String>> rows) throws Exception {
        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet("Employees");
            ImportColumn[] columns = ImportColumn.values();
            Row header = sheet.createRow(0);
            for (int i = 0; i < columns.length; i++) {
                header.createCell(i).setCellValue(columns[i].templateHeading());
            }
            for (int r = 0; r < rows.size(); r++) {
                Row row = sheet.createRow(r + 1);
                for (int i = 0; i < columns.length; i++) {
                    String value = rows.get(r).get(columns[i]);
                    if (value != null && !value.isEmpty()) {
                        row.createCell(i).setCellValue(value);
                    }
                }
            }
            return bytes(wb);
        }
    }

    private static byte[] bytes(Workbook wb) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        wb.write(out);
        return out.toByteArray();
    }

    private ResultActions importCall(String path, byte[] file) throws Exception {
        return importCall(path, file, "employees.xlsx");
    }

    private ResultActions importCall(String path, byte[] file, String name) throws Exception {
        return mockMvc.perform(multipart(path).file(new MockMultipartFile("file", name, XLSX, file))
                .session(hr).with(xsrf()));
    }

    private long countEmployees() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM employees", Long.class);
    }

    private ResultActions send(MockHttpSession session, MockHttpServletRequestBuilder request, String json) throws Exception {
        return mockMvc.perform(request.session(session).with(xsrf()).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static long createdId(ResultActions actions) throws Exception {
        return ((Number) JsonPath.read(actions.andReturn().getResponse().getContentAsString(), "$.data.id")).longValue();
    }

    private static String code() {
        return "T" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }

    private static String email() {
        return "emp." + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
    }
}
