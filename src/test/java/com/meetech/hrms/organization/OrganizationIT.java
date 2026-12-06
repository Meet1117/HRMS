package com.meetech.hrms.organization;

import static com.meetech.hrms.support.Xsrf.xsrf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.jayway.jsonpath.JsonPath;
import com.meetech.hrms.AbstractIntegrationTest;
import com.meetech.hrms.auth.dto.RoleDetailResponse;
import com.meetech.hrms.auth.dto.UpdateRolePermissionsRequest;
import com.meetech.hrms.auth.repository.RoleRepository;
import com.meetech.hrms.auth.service.RoleService;
import com.meetech.hrms.organization.service.WeeklyOffRuleService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;

class OrganizationIT extends AbstractIntegrationTest {

    private static final String PASSWORD = "Correct#Pass1";

    @Autowired
    private WeeklyOffRuleService weeklyOffRuleService;

    @Autowired
    private RoleService roleService;

    @Autowired
    private RoleRepository roleRepository;

    private MockHttpSession hr;

    @BeforeEach
    void signInAsHr() throws Exception {
        hr = signIn(createUserWithRoles(PASSWORD, "EMPLOYEE", "HR"), PASSWORD);
    }

    // ------------------------------------------------------------------ permissions

    @Test
    void shouldRefuseEmployees_andLetManagementOnlyRead() throws Exception {
        MockHttpSession employee = signIn(createUserWithRoles(PASSWORD, "EMPLOYEE"), PASSWORD);
        MockHttpSession management = signIn(createUserWithRoles(PASSWORD, "EMPLOYEE", "MANAGEMENT"), PASSWORD);

        mockMvc.perform(get("/api/v1/branches").session(employee)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/branches").session(management)).andExpect(status().isOk());
        send(management, post("/api/v1/branches"), branchJson(code(), null)).andExpect(status().isForbidden());
    }

    @Test
    void shouldHaveGivenTheOldCompanySetupHoldersEveryConfigPermission() throws Exception {
        MockHttpSession management = signIn(createUserWithRoles(PASSWORD, "EMPLOYEE", "MANAGEMENT"), PASSWORD);
        for (String master : List.of("branches", "departments", "designations", "grades", "employment-types",
                "shifts", "weekly-off-rules")) {
            mockMvc.perform(get("/api/v1/" + master).session(hr)).andExpect(status().isOk());
            mockMvc.perform(get("/api/v1/" + master).session(management)).andExpect(status().isOk());
        }
        mockMvc.perform(get("/api/v1/auth/me").session(hr))
                .andExpect(jsonPath("$.data.permissions", hasKey("weekly_off.manage")))
                .andExpect(jsonPath("$.data.permissions", not(hasKey("company.manage"))))   // company → Setup (V009)
                .andExpect(jsonPath("$.data.permissions", not(hasKey("organization.view"))));
        mockMvc.perform(get("/api/v1/auth/me").session(management))
                .andExpect(jsonPath("$.data.permissions", hasKey("shift.view")))
                .andExpect(jsonPath("$.data.permissions", not(hasKey("shift.manage"))));
    }

    @Test
    void shouldCheckEachConfigPageOnItsOwn_andOpenOptionsToFormsThatNeedThem() throws Exception {
        Long managerRoleId = roleRepository.findByCode("MANAGER").orElseThrow().getId();
        RoleDetailResponse original = roleService.getRole(managerRoleId);
        try {
            List<UpdateRolePermissionsRequest.Entry> withShiftView = new ArrayList<>(entries(original));
            withShiftView.add(new UpdateRolePermissionsRequest.Entry("shift.view", null));
            roleService.updatePermissions(managerRoleId,
                    new UpdateRolePermissionsRequest(original.version(), withShiftView), null);
            MockHttpSession manager = signIn(createUserWithRoles(PASSWORD, "EMPLOYEE", "MANAGER"), PASSWORD);

            mockMvc.perform(get("/api/v1/shifts").session(manager)).andExpect(status().isOk());
            mockMvc.perform(get("/api/v1/shifts/options").session(manager)).andExpect(status().isOk());
            // The Shifts form picks a branch, so its viewers may load branch options – not the branch list
            mockMvc.perform(get("/api/v1/branches/options").session(manager)).andExpect(status().isOk());
            mockMvc.perform(get("/api/v1/branches").session(manager)).andExpect(status().isForbidden());
            mockMvc.perform(get("/api/v1/departments").session(manager)).andExpect(status().isForbidden());
            // …but managers hold employee.view, and the Employees list filters by department
            mockMvc.perform(get("/api/v1/departments/options").session(manager)).andExpect(status().isOk());
            mockMvc.perform(get("/api/v1/weekly-off-rules").session(manager)).andExpect(status().isForbidden());
            send(manager, post("/api/v1/shifts"), shiftJson(code(), "09:30", "18:30", 15, 480, 240))
                    .andExpect(status().isForbidden());
        } finally {
            RoleDetailResponse changed = roleService.getRole(managerRoleId);
            roleService.updatePermissions(managerRoleId,
                    new UpdateRolePermissionsRequest(changed.version(), entries(original)), null);
        }
    }

    @Test
    void shouldOfferOnlyActiveMasters_andTheShiftsBranch_inOptions() throws Exception {
        long branch = createdId(send(hr, post("/api/v1/branches"), branchJson(code(), null)));
        long inactive = createdId(send(hr, post("/api/v1/branches"), branchJson(code(), null)));
        send(hr, post("/api/v1/branches/" + inactive + "/deactivate"), "").andExpect(status().isOk());
        String shiftCode = code();
        long shift = createdId(send(hr, post("/api/v1/shifts"),
                shiftJson(shiftCode, "09:30", "18:30", 15, 480, 240).replace("\"branchId\":null", "\"branchId\":" + branch)));

        mockMvc.perform(get("/api/v1/branches/options").session(hr))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].id", hasItem((int) branch)))
                .andExpect(jsonPath("$.data[*].id", not(hasItem((int) inactive))));
        mockMvc.perform(get("/api/v1/shifts/options").session(hr))
                .andExpect(jsonPath("$.data[?(@.id == " + shift + ")].code").value(shiftCode))
                .andExpect(jsonPath("$.data[?(@.id == " + shift + ")].branchId").value((int) branch));
    }

    @Test
    void shouldHaveSeededTheFourEmploymentTypes() throws Exception {
        mockMvc.perform(get("/api/v1/employment-types?size=100").session(hr))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].code", hasItem("PERMANENT")))
                .andExpect(jsonPath("$.data[*].code", hasItem("PROBATION")))
                .andExpect(jsonPath("$.data[*].code", hasItem("CONTRACT")))
                .andExpect(jsonPath("$.data[*].code", hasItem("INTERN")));
    }

    // ------------------------------------------------------------------ generic master behaviour (via branches)

    @Test
    void shouldCreateSearchUpdateAndDeactivateABranch() throws Exception {
        String code = code();
        long id = createdId(send(hr, post("/api/v1/branches"), branchJson(code.toLowerCase(), null))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.code").value(code))                       // stored upper-case
                .andExpect(jsonPath("$.data.stateName").value("Maharashtra"))
                .andExpect(jsonPath("$.data.timezone").value("Asia/Kolkata")));

        mockMvc.perform(get("/api/v1/branches?search=" + code.toLowerCase()).session(hr))
                .andExpect(jsonPath("$.data[0].id").value(id));

        send(hr, put("/api/v1/branches/" + id), branchJson(code, 0L).replace("Pune Office", "Pune HQ"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Pune HQ"))
                .andExpect(jsonPath("$.data.version").value(1));

        send(hr, post("/api/v1/branches/" + id + "/deactivate"), "").andExpect(jsonPath("$.data.active").value(false));
        mockMvc.perform(get("/api/v1/branches?active=true&search=" + code).session(hr))
                .andExpect(jsonPath("$.data.length()").value(0));
        mockMvc.perform(get("/api/v1/branches?active=false&search=" + code).session(hr))
                .andExpect(jsonPath("$.data[0].id").value(id));
    }

    @Test
    void shouldRejectDuplicateCode_inAnyLetterCase() throws Exception {
        String code = code();
        send(hr, post("/api/v1/branches"), branchJson(code, null)).andExpect(status().isCreated());

        send(hr, post("/api/v1/branches"), branchJson(code.toLowerCase(), null))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("DUPLICATE_RESOURCE"));
    }

    @Test
    void shouldRejectAStaleVersion() throws Exception {
        String code = code();
        long id = createdId(send(hr, post("/api/v1/branches"), branchJson(code, null)));
        // Someone else saves a real change first → version becomes 1
        send(hr, put("/api/v1/branches/" + id), branchJson(code, 0L).replace("Pune Office", "Pune West"))
                .andExpect(status().isOk());

        send(hr, put("/api/v1/branches/" + id), branchJson(code, 0L).replace("Pune Office", "Pune East"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("CONCURRENT_MODIFICATION"));
    }

    @Test
    void shouldValidateBranchFields() throws Exception {
        send(hr, post("/api/v1/branches"), "{\"code\":\"bad code!\",\"name\":\"\",\"pincode\":\"12\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.code").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.name").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.state").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.pincode").value("Enter a 6-digit PIN code"));
    }

    // ------------------------------------------------------------------ departments

    @Test
    void shouldRefuseADepartmentLoop() throws Exception {
        long parent = createdId(send(hr, post("/api/v1/departments"), departmentJson(code(), null, null)));
        long child = createdId(send(hr, post("/api/v1/departments"), departmentJson(code(), parent, null))
                .andExpect(jsonPath("$.data.parentDepartmentId").value(parent)));
        String parentCode = JsonPath.read(mockMvc.perform(get("/api/v1/departments/" + parent).session(hr))
                .andReturn().getResponse().getContentAsString(), "$.data.code");

        send(hr, put("/api/v1/departments/" + parent), departmentJson(parentCode, child, 0L))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.parentDepartmentId")
                        .value("A department can't sit under itself or one of its sub-departments."));
    }

    // ------------------------------------------------------------------ shifts

    @Test
    void shouldDetectNightShift_fromItsTimes() throws Exception {
        send(hr, post("/api/v1/shifts"), shiftJson(code(), "21:00", "06:00", 15, 480, 240))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.crossesMidnight").value(true))
                .andExpect(jsonPath("$.data.durationMinutes").value(540));
    }

    @Test
    void shouldRejectInconsistentShiftMinutes() throws Exception {
        send(hr, post("/api/v1/shifts"), shiftJson(code(), "09:30", "18:30", 15, 600, 240))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.fullDayMinutes").value("Full day can't be longer than the shift (540 min)."));
        send(hr, post("/api/v1/shifts"), shiftJson(code(), "09:30", "18:30", 15, 480, 480))
                .andExpect(jsonPath("$.fieldErrors.halfDayMinutes").value("Half day must be shorter than full day."));
        send(hr, post("/api/v1/shifts"), shiftJson(code(), "09:30", "09:30", 15, 480, 240))
                .andExpect(jsonPath("$.fieldErrors.endTime").isNotEmpty());
    }

    // ------------------------------------------------------------------ weekly offs

    @Test
    void shouldManageWeeklyOffRules_andAnswerWeeklyOffQuestions() throws Exception {
        long branch = createdId(send(hr, post("/api/v1/branches"), branchJson(code(), null)));
        long nightShift = createdId(send(hr, post("/api/v1/shifts"), shiftJson(code(), "21:00", "06:00", 15, 480, 240)));

        send(hr, post("/api/v1/weekly-off-rules"), ruleJson(branch, null, "SUNDAY", "[]"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.description").value("Every Sunday"));
        send(hr, post("/api/v1/weekly-off-rules"), ruleJson(branch, null, "SATURDAY", "[4,2]"))
                .andExpect(jsonPath("$.data.description").value("2nd & 4th Saturday"));
        send(hr, post("/api/v1/weekly-off-rules"), ruleJson(branch, nightShift, "SATURDAY", "[]"))
                .andExpect(status().isCreated());
        send(hr, post("/api/v1/weekly-off-rules"), ruleJson(branch, null, "SUNDAY", "[1]"))
                .andExpect(status().isConflict());

        // Branch rules: Sunday + 2nd/4th Saturday. Night shift: only every Saturday (replaces branch rules)
        assertThat(weeklyOffRuleService.isWeeklyOff(branch, null, LocalDate.of(2026, 4, 5))).isTrue();
        assertThat(weeklyOffRuleService.isWeeklyOff(branch, null, LocalDate.of(2026, 4, 11))).isTrue();
        assertThat(weeklyOffRuleService.isWeeklyOff(branch, null, LocalDate.of(2026, 4, 4))).isFalse();
        assertThat(weeklyOffRuleService.isWeeklyOff(branch, nightShift, LocalDate.of(2026, 4, 4))).isTrue();
        assertThat(weeklyOffRuleService.isWeeklyOff(branch, nightShift, LocalDate.of(2026, 4, 5))).isFalse();
    }

    @Test
    void shouldRefuseAShiftFromAnotherBranch_inAWeeklyOffRule() throws Exception {
        long branchA = createdId(send(hr, post("/api/v1/branches"), branchJson(code(), null)));
        long branchB = createdId(send(hr, post("/api/v1/branches"), branchJson(code(), null)));
        String shift = shiftJson(code(), "09:30", "18:30", 15, 480, 240).replace("\"branchId\":null", "\"branchId\":" + branchB);
        long shiftOfB = createdId(send(hr, post("/api/v1/shifts"), shift));

        send(hr, post("/api/v1/weekly-off-rules"), ruleJson(branchA, shiftOfB, "SUNDAY", "[]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.shiftId").value("This shift belongs to another branch."));
    }

    // ------------------------------------------------------------------ company

    @Test
    void shouldSaveTheCompanyProfile_inSetup_andCheckStatutoryFormats() throws Exception {
        MockHttpSession setup = signIn(createSetupAdmin(PASSWORD, "EMPLOYEE"), PASSWORD);
        String body = """
                {"name":"Meetech Pvt Ltd","state":"MAHARASHTRA","pincode":"411001","pan":"ABCDE1234F",
                 "tan":"PNEA12345B","gstin":"27ABCDE1234F1Z5","version":%s}""";
        String current = mockMvc.perform(get("/api/v1/company").session(setup)).andReturn().getResponse().getContentAsString();
        Object version = JsonPath.read(current, "$.data") == null ? null : JsonPath.read(current, "$.data.version");

        send(setup, put("/api/v1/company"), body.formatted(version))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.gstin").value("27ABCDE1234F1Z5"));

        send(setup, put("/api/v1/company"), body.formatted(0).replace("ABCDE1234F\",\n", "abc\",\n"))
                .andExpect(status().isBadRequest());
        send(setup, put("/api/v1/company"), body.formatted(0).replace("27ABCDE1234F1Z5", "27ZZZZZ9999Z1Z5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.gstin").value("GSTIN doesn't contain the company PAN (characters 3–12)."));
    }

    /** The company profile moved to Setup: HR (no Setup access) can neither read nor change it. */
    @Test
    void shouldKeepTheCompanyProfileForSetupOnly() throws Exception {
        mockMvc.perform(get("/api/v1/company").session(hr)).andExpect(status().isForbidden());
        send(hr, put("/api/v1/company"), "{\"name\":\"X\",\"version\":0}").andExpect(status().isForbidden());
    }

    @Test
    void shouldListIndianStates_forBranchesAndSetup() throws Exception {
        MockHttpSession employee = signIn(createUserWithRoles(PASSWORD, "EMPLOYEE"), PASSWORD);
        mockMvc.perform(get("/api/v1/reference/indian-states").session(employee)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/reference/indian-states").session(hr))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(36))
                .andExpect(jsonPath("$.data[*].label", hasItem("Maharashtra")));
    }

    // ------------------------------------------------------------------ helpers

    private static List<UpdateRolePermissionsRequest.Entry> entries(RoleDetailResponse role) {
        return role.permissions().stream()
                .map(p -> new UpdateRolePermissionsRequest.Entry(p.code(), p.scope()))
                .toList();
    }

    private static String code() {
        return "T" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }

    private ResultActions send(MockHttpSession session,
                               org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request,
                               String json) throws Exception {
        return mockMvc.perform(request.session(session).with(xsrf()).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static long createdId(ResultActions actions) throws Exception {
        return ((Number) JsonPath.read(actions.andReturn().getResponse().getContentAsString(), "$.data.id")).longValue();
    }

    private static String branchJson(String code, Long version) {
        return """
                {"code":"%s","name":"Pune Office","city":"Pune","state":"MAHARASHTRA","pincode":"411001","version":%s}"""
                .formatted(code, version);
    }

    private static String departmentJson(String code, Long parentId, Long version) {
        return "{\"code\":\"%s\",\"name\":\"Dept %s\",\"parentDepartmentId\":%s,\"version\":%s}"
                .formatted(code, code, parentId, version);
    }

    private static String shiftJson(String code, String start, String end, int grace, int full, int half) {
        return """
                {"code":"%s","name":"Shift %s","branchId":null,"startTime":"%s","endTime":"%s",
                 "graceMinutes":%d,"fullDayMinutes":%d,"halfDayMinutes":%d}"""
                .formatted(code, code, start, end, grace, full, half);
    }

    private static String ruleJson(long branchId, Long shiftId, String day, String weeks) {
        return "{\"branchId\":%d,\"shiftId\":%s,\"dayOfWeek\":\"%s\",\"weekNumbers\":%s}"
                .formatted(branchId, shiftId, day, weeks);
    }
}
