package com.meetech.hrms.employee;

import static com.meetech.hrms.support.Xsrf.xsrf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import jakarta.mail.internet.MimeMessage;

import com.jayway.jsonpath.JsonPath;
import com.meetech.hrms.AbstractIntegrationTest;
import com.meetech.hrms.auth.entity.User;
import com.meetech.hrms.auth.entity.UserRole;
import com.meetech.hrms.organization.entity.Branch;
import com.meetech.hrms.organization.entity.Department;
import com.meetech.hrms.organization.entity.Designation;
import com.meetech.hrms.organization.entity.EmploymentType;
import com.meetech.hrms.organization.entity.IndianState;
import com.meetech.hrms.organization.repository.BranchRepository;
import com.meetech.hrms.organization.repository.DepartmentRepository;
import com.meetech.hrms.organization.repository.DesignationRepository;
import com.meetech.hrms.organization.repository.EmploymentTypeRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

class EmployeeIT extends AbstractIntegrationTest {

    private static final String PASSWORD = "Correct#Pass1";

    @Autowired private BranchRepository branchRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private DesignationRepository designationRepository;
    @Autowired private EmploymentTypeRepository employmentTypeRepository;
    @Autowired private JdbcTemplate jdbcTemplate;

    private MockHttpSession hr;
    private long branchId;
    private long departmentId;
    private long designationId;
    private long seniorDesignationId;
    private long employmentTypeId;

    @BeforeEach
    void setUp() throws Exception {
        hr = signIn(createUserWithRoles(PASSWORD, "EMPLOYEE", "HR"), PASSWORD);
        Branch branch = new Branch();
        branch.setCode(code());
        branch.setName("Pune");
        branch.setState(IndianState.MAHARASHTRA);
        branchId = branchRepository.save(branch).getId();
        Department department = new Department();
        department.setCode(code());
        department.setName("Engineering");
        departmentId = departmentRepository.save(department).getId();
        designationId = designation("Engineer");
        seniorDesignationId = designation("Senior Engineer");
        employmentTypeId = employmentTypeRepository.findAll().stream()
                .filter(type -> "PERMANENT".equals(type.getCode())).findFirst().map(EmploymentType::getId).orElseThrow();
    }

    // ------------------------------------------------------------------ create + Assign User

    /** The account is created in Setup → Users; the employee record only points at it by username. */
    @Test
    void shouldCreateEmployee_withAnAssignedAccount_andSendNoEmail() throws Exception {
        User account = createUserWithRoles(PASSWORD, "EMPLOYEE");
        long id = createdId(create(email(), null, null, account.getUsername().toUpperCase())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.employeeCode", matchesPattern("EMP\\d{4,}")))
                .andExpect(jsonPath("$.data.assignedUser.username").value(account.getUsername()))
                .andExpect(jsonPath("$.data.assignedUser.active").value(true))
                .andExpect(jsonPath("$.data.department.name").value("Engineering")));
        verify(mailSender, after(500).never()).send(any(MimeMessage.class));

        MockHttpSession setup = signIn(createSetupAdmin(PASSWORD, "EMPLOYEE"), PASSWORD);
        String code = JsonPath.read(fetchJson(hr, "/api/v1/employees/" + id), "$.data.employeeCode");
        mockMvc.perform(get("/api/v1/users/" + account.getId()).session(setup))
                .andExpect(jsonPath("$.data.employeeId").value(id))
                .andExpect(jsonPath("$.data.employeeLabel").value(code + " · Test Person"));
    }

    @Test
    void shouldCreateEmployee_withoutAnAccount() throws Exception {
        create(email(), null, null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.assignedUser").doesNotExist());
    }

    @Test
    void shouldRefuseAnUnknownUsername_andAnAccountAssignedToAnotherEmployee() throws Exception {
        User account = createUserWithRoles(PASSWORD, "EMPLOYEE");
        create(email(), null, null, account.getUsername()).andExpect(status().isCreated());

        create(email(), null, null, account.getUsername())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.assignedUsername")
                        .value("This account is already assigned to another employee."));
        create(email(), null, null, "nobody-" + code())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.assignedUsername")
                        .value("No account has this username. Create it in Setup → Users first."));
    }

    /** Changing the assignment signs the accounts out, so "Own"/"Team" data follows the new link. */
    @Test
    void shouldReassignAndUnassignTheAccount_signingTheAffectedAccountsOut() throws Exception {
        User first = createUserWithRoles(PASSWORD, "EMPLOYEE");
        User second = createUserWithRoles(PASSWORD, "EMPLOYEE");
        long id = createdId(create(email(), null, null, first.getUsername()));
        MockHttpSession firstSession = signIn(first, PASSWORD);

        update(id, second.getUsername())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.assignedUser.username").value(second.getUsername()));
        mockMvc.perform(get("/api/v1/auth/me").session(firstSession)).andExpect(status().isUnauthorized());
        assertThat(userRepository.findById(first.getId()).orElseThrow().getEmployeeId()).isNull();

        update(id, "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.assignedUser").doesNotExist());
        assertThat(userRepository.findById(second.getId()).orElseThrow().getEmployeeId()).isNull();
    }

    @Test
    void shouldRefuseAnOfficialEmailAnotherEmployeeHas() throws Exception {
        String email = email();
        create(email, null, null).andExpect(status().isCreated());

        create(email.toUpperCase(), null, null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors['personal.officialEmail']").isNotEmpty());
    }

    @Test
    void shouldValidatePersonalDetails() throws Exception {
        send(hr, post("/api/v1/employees"), """
                {"personal":{"firstName":"","lastName":"X","gender":"MALE","dateOfBirth":"2099-01-01","mobile":"12345"},
                 "joiningDate":"2026-04-01","job":{"branchId":%d,"departmentId":%d,"designationId":%d,
                 "employmentTypeId":%d,"status":"ACTIVE"}}""".formatted(branchId, departmentId, designationId, employmentTypeId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors['personal.firstName']").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors['personal.dateOfBirth']").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors['personal.mobile']").value("Enter a 10-digit Indian mobile number"));
    }

    // ------------------------------------------------------------------ job history

    @Test
    void shouldRecordAPromotion_asJobHistory_andRefuseFutureOrOutOfOrderDates() throws Exception {
        long id = createdId(create(email(), null, null));
        String today = LocalDate.now(ZoneId.of("Asia/Kolkata")).toString();

        jobChange(id, 0, "PROMOTION", today, seniorDesignationId, null, "ACTIVE", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.designation.name").value("Senior Engineer"));
        mockMvc.perform(get("/api/v1/employees/" + id + "/job-history").session(hr))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].changeType").value("PROMOTION"))
                .andExpect(jsonPath("$.data[1].changeType").value("JOINING"));

        jobChange(id, 1, "TRANSFER", LocalDate.now(ZoneId.of("Asia/Kolkata")).plusDays(1).toString(),
                designationId, null, "ACTIVE", null)
                .andExpect(jsonPath("$.fieldErrors.effectiveFrom").value("Use today or an earlier date."));
        jobChange(id, 1, "TRANSFER", "2026-01-01", designationId, null, "ACTIVE", null)
                .andExpect(jsonPath("$.fieldErrors.effectiveFrom").isNotEmpty());
        jobChange(id, 1, "CORRECTION", today, seniorDesignationId, null, "ACTIVE", null)
                .andExpect(jsonPath("$.fieldErrors.job").value("Nothing changed – pick the new values first."));
    }

    @Test
    void shouldRefuseAReportingLoop() throws Exception {
        long manager = createdId(create(email(), null, null));
        long report = createdId(create(email(), manager, null));
        String today = LocalDate.now(ZoneId.of("Asia/Kolkata")).toString();

        jobChange(manager, 0, "MANAGER_CHANGE", today, designationId, report, "ACTIVE", null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors['job.reportingManagerId']",
                        matchesPattern(".*reports to this employee – that would make a loop\\.")));
    }

    @Test
    void shouldDisableTheLogin_whenEmployeeExits_butOnlyAfterReportsAreReassigned() throws Exception {
        User account = createUserWithRoles(PASSWORD, "EMPLOYEE");
        long manager = createdId(create(email(), null, null, account.getUsername()));
        long report = createdId(create(email(), manager, null));
        String today = LocalDate.now(ZoneId.of("Asia/Kolkata")).toString();
        MockHttpSession accountSession = signIn(account, PASSWORD);

        jobChange(manager, 0, "STATUS_CHANGE", today, designationId, null, "EXITED", null)
                .andExpect(jsonPath("$.fieldErrors.exitDate").value("Enter the last working day."));
        jobChange(manager, 0, "STATUS_CHANGE", today, designationId, null, "EXITED", today)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message", matchesPattern("1 person reports to .*")));

        jobChange(report, 0, "MANAGER_CHANGE", today, designationId, null, "ACTIVE", null).andExpect(status().isOk());
        jobChange(manager, 0, "STATUS_CHANGE", today, designationId, null, "EXITED", today)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("EXITED"))
                .andExpect(jsonPath("$.data.assignedUser.active").value(false));
        mockMvc.perform(get("/api/v1/auth/me").session(accountSession)).andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------ data scope

    @Test
    void shouldShowAManagerOnlyTheirTeam_andHideOthersWith404() throws Exception {
        long manager = createdId(create(email(), null, null));
        long direct = createdId(create(email(), manager, null));
        long indirect = createdId(create(email(), direct, null));
        long stranger = createdId(create(email(), null, null));
        MockHttpSession managerSession = signInAsEmployee(manager, "MANAGER");

        String list = mockMvc.perform(get("/api/v1/employees?size=100").session(managerSession))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        List<Integer> ids = JsonPath.read(list, "$.data[*].id");
        assertThat(ids).extracting(Integer::longValue).containsExactlyInAnyOrder(manager, direct, indirect);

        mockMvc.perform(get("/api/v1/employees/" + indirect).session(managerSession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/employees/" + stranger).session(managerSession))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldRefuseEmployeesWithoutEmployeeView() throws Exception {
        long id = createdId(create(email(), null, null));
        MockHttpSession employee = signInAsEmployee(id);

        mockMvc.perform(get("/api/v1/employees").session(employee)).andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------ sensitive data

    @Test
    void shouldEncryptBankDetails_maskThem_andRevealOnlyWithPermission() throws Exception {
        long manager = createdId(create(email(), null, null));
        long id = createdId(create(email(), manager, null));

        send(hr, put("/api/v1/employees/" + id + "/bank"), """
                {"bankName":"SBI","accountHolderName":"Test User","accountNumber":"000123454321","ifsc":"SBIN0001234"}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accountNumberMasked").value("XXXXXXXX4321"))
                .andExpect(jsonPath("$.data.accountNumber").doesNotExist());

        String stored = jdbcTemplate.queryForObject(
                "SELECT account_number_enc FROM employee_bank_details WHERE employee_id = ?", String.class, id);
        assertThat(stored).startsWith("v1:").doesNotContain("000123454321");

        mockMvc.perform(get("/api/v1/employees/" + id + "/bank/reveal").session(hr))
                .andExpect(jsonPath("$.data.value").value("000123454321"));
        MockHttpSession managerSession = signInAsEmployee(manager, "MANAGER");
        mockMvc.perform(get("/api/v1/employees/" + id + "/bank").session(managerSession))
                .andExpect(jsonPath("$.data.accountNumberMasked").value("XXXXXXXX4321"));
        mockMvc.perform(get("/api/v1/employees/" + id + "/bank/reveal").session(managerSession))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldMaskStatutoryIds_andRefuseAPanAnotherEmployeeHas() throws Exception {
        long first = createdId(create(email(), null, null));
        long second = createdId(create(email(), null, null));
        String pan = "ABCDE" + (1000 + (int) (Math.random() * 8999)) + "F";

        send(hr, put("/api/v1/employees/" + first + "/statutory"), "{\"pan\":\"" + pan + "\",\"aadhaar\":\"234512341234\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.panMasked").value("XXXXX" + pan.substring(5)))
                .andExpect(jsonPath("$.data.aadhaarMasked").value("XXXX-XXXX-1234"));
        send(hr, put("/api/v1/employees/" + second + "/statutory"), "{\"pan\":\"" + pan + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.pan").value("This PAN is already recorded for another employee."));

        mockMvc.perform(get("/api/v1/employees/" + first + "/statutory/reveal?field=PAN").session(hr))
                .andExpect(jsonPath("$.data.value").value(pan));
    }

    // ------------------------------------------------------------------ helpers

    private long designation(String name) {
        Designation designation = new Designation();
        designation.setCode(code());
        designation.setName(name);
        return designationRepository.save(designation).getId();
    }

    private ResultActions create(String officialEmail, Long managerId, String code) throws Exception {
        return create(officialEmail, managerId, code, null);
    }

    private ResultActions create(String officialEmail, Long managerId, String code, String assignedUsername)
            throws Exception {
        return send(hr, post("/api/v1/employees"), """
                {"employeeCode":%s,"assignedUsername":%s,
                 "personal":{"firstName":"Test","lastName":"Person","gender":"FEMALE","dateOfBirth":"1995-06-15",
                             "officialEmail":"%s","mobile":"9876543210"},
                 "joiningDate":"2026-04-01",
                 "job":{"branchId":%d,"departmentId":%d,"designationId":%d,"employmentTypeId":%d,
                        "reportingManagerId":%s,"status":"ACTIVE"}}"""
                .formatted(code == null ? "null" : "\"" + code + "\"",
                        assignedUsername == null ? "null" : "\"" + assignedUsername + "\"", officialEmail, branchId,
                        departmentId, designationId, employmentTypeId, managerId));
    }

    /** Personal edit that keeps the details and sets the assigned account. */
    private ResultActions update(long id, String assignedUsername) throws Exception {
        String current = fetchJson(hr, "/api/v1/employees/" + id);
        return send(hr, put("/api/v1/employees/" + id), """
                {"personal":{"firstName":"Test","lastName":"Person","gender":"FEMALE","dateOfBirth":"1995-06-15",
                             "officialEmail":"%s","mobile":"9876543210"},
                 "joiningDate":"2026-04-01","assignedUsername":"%s","version":%d}"""
                .formatted(JsonPath.<String>read(current, "$.data.officialEmail"), assignedUsername,
                        JsonPath.<Number>read(current, "$.data.version").longValue()));
    }

    private ResultActions jobChange(long id, long version, String type, String date, long designation, Long manager,
                                    String status, String exitDate) throws Exception {
        String current = fetchJson(hr, "/api/v1/employees/" + id);
        Number currentVersion = JsonPath.read(current, "$.data.version");
        return send(hr, post("/api/v1/employees/" + id + "/job-changes"), """
                {"effectiveFrom":"%s","changeType":"%s","reason":"test",
                 "job":{"branchId":%d,"departmentId":%d,"designationId":%d,"employmentTypeId":%d,
                        "reportingManagerId":%s,"status":"%s"},
                 "exitDate":%s,"version":%d}"""
                .formatted(date, type, branchId, departmentId, designation, employmentTypeId, manager, status,
                        exitDate == null ? "null" : "\"" + exitDate + "\"", currentVersion.longValue()));
    }

    /** Signs in as an account assigned to the employee (assigned directly – the API is tested above). */
    private MockHttpSession signInAsEmployee(long employeeId, String... extraRoles) throws Exception {
        User user = createUserWithRoles(PASSWORD, "EMPLOYEE");
        for (String role : extraRoles) {
            userRoleRepository.save(new UserRole(user, roleRepository.findByCode(role).orElseThrow()));
        }
        user.setEmployeeId(employeeId);
        userRepository.save(user);
        return signIn(user, PASSWORD);
    }

    private String fetchJson(MockHttpSession session, String url) throws Exception {
        return mockMvc.perform(get(url).session(session))
                .andReturn().getResponse().getContentAsString();
    }

    private ResultActions send(MockHttpSession session, MockHttpServletRequestBuilder request, String json) throws Exception {
        if (session != null) {
            request.session(session);
        }
        return mockMvc.perform(request.with(xsrf()).contentType(MediaType.APPLICATION_JSON).content(json));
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
