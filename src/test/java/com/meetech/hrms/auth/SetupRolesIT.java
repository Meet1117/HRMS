package com.meetech.hrms.auth;

import static com.meetech.hrms.support.Xsrf.xsrf;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.jayway.jsonpath.JsonPath;
import com.meetech.hrms.AbstractIntegrationTest;
import com.meetech.hrms.auth.entity.SetupRole;
import com.meetech.hrms.auth.entity.User;
import com.meetech.hrms.auth.entity.UserRole;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Setup → Roles (SetupRoleController / SetupRoleService). */
class SetupRolesIT extends AbstractIntegrationTest {

    private static final String PASSWORD = "Correct#Pass1";

    private MockHttpSession setup;

    @BeforeEach
    void signInAsSetupUser() throws Exception {
        setup = signIn(createSetupAdmin(PASSWORD, "EMPLOYEE", "HR"), PASSWORD);
    }

    @Test
    void shouldRefuseEveryoneWithoutSetupAccess() throws Exception {
        MockHttpSession hr = signIn(createUserWithRoles(PASSWORD, "EMPLOYEE", "HR"), PASSWORD);

        mockMvc.perform(get("/api/v1/setup-roles").session(hr)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/setup-roles/pages").session(hr)).andExpect(status().isForbidden());
        send(hr, post("/api/v1/setup-roles"), body("X" + unique(), false, 0L, "dashboard")).andExpect(status().isForbidden());
    }

    @Test
    void shouldListTheBuiltInRoles_andThePageCatalogue() throws Exception {
        mockMvc.perform(get("/api/v1/setup-roles").session(setup))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.code == 'ADMINISTRATOR')].allPages", hasItem(true)))
                .andExpect(jsonPath("$.data[?(@.code == 'ADMINISTRATOR')].system", hasItem(true)))
                .andExpect(jsonPath("$.data[?(@.code == 'STANDARD_USER')].pageCount", hasItem(19)))
                .andExpect(jsonPath("$.data[?(@.code == 'STANDARD_USER')].setupAccess", hasItem(false)));
        mockMvc.perform(get("/api/v1/setup-roles/pages").session(setup))
                .andExpect(jsonPath("$.data.length()").value(19))
                .andExpect(jsonPath("$.data[0].code").value("dashboard"))
                .andExpect(jsonPath("$.data[?(@.code == 'shifts')].menuGroup", hasItem("Config")));
    }

    /** A custom role limits its accounts to its pages, and a change applies on their next request. */
    @Test
    void shouldCreateARole_thatLimitsItsAccounts_andApplyChangesOnTheNextRequest() throws Exception {
        String name = "Payroll " + unique();
        String json = send(setup, post("/api/v1/setup-roles"), body(name, false, null, "leave", "dashboard"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.code", startsWith("PAYROLL_")))
                .andExpect(jsonPath("$.data.pages", contains("dashboard", "leave")))    // sidebar order
                .andExpect(jsonPath("$.data.userCount").value(0))
                .andReturn().getResponse().getContentAsString();
        long roleId = ((Number) JsonPath.read(json, "$.data.id")).longValue();
        String code = JsonPath.read(json, "$.data.code");

        MockHttpSession hr = signIn(createUserWithSetupRole(code, "EMPLOYEE", "HR"), PASSWORD);
        mockMvc.perform(get("/api/v1/auth/me").session(hr))
                .andExpect(jsonPath("$.data.permissions", hasKey("leave.approve")))
                .andExpect(jsonPath("$.data.permissions", not(hasKey("attendance.view"))));
        mockMvc.perform(get("/api/v1/branches").session(hr)).andExpect(status().isForbidden());

        send(setup, put("/api/v1/setup-roles/" + roleId), body(name, false, 0L, "dashboard", "leave", "branches"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.version").value(1));
        mockMvc.perform(get("/api/v1/branches").session(hr)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/setup-roles").session(setup))
                .andExpect(jsonPath("$.data[?(@.id == " + roleId + ")].userCount", hasItem(1)))
                .andExpect(jsonPath("$.data[?(@.id == " + roleId + ")].pageCount", hasItem(3)));
    }

    @Test
    void shouldValidateNamesAndPages() throws Exception {
        String name = "Auditors " + unique();
        send(setup, post("/api/v1/setup-roles"), body(name, false, null, "dashboard")).andExpect(status().isCreated());

        send(setup, post("/api/v1/setup-roles"), body(name.toUpperCase(), false, null, "dashboard"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").value("Another Setup role already has this name."));
        send(setup, post("/api/v1/setup-roles"), body("Other " + unique(), false, null, "payroll"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.pages").value("Unknown page: payroll"));
        send(setup, post("/api/v1/setup-roles"), "{\"name\":\"\",\"pages\":[]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").value("Enter a name."))
                .andExpect(jsonPath("$.fieldErrors.setupAccess").value("Choose whether the role can open Setup."));
    }

    @Test
    void shouldKeepAdministratorLocked_andBuiltInRolesUndeletable() throws Exception {
        long administrator = setupRoleRepository.findByCode(SetupRole.ADMINISTRATOR).orElseThrow().getId();
        long standardUser = setupRoleRepository.findByCode(SetupRole.STANDARD_USER).orElseThrow().getId();

        send(setup, put("/api/v1/setup-roles/" + administrator), body("Administrator", true, 0L, "dashboard"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.errorCode").value("SETUP_ROLE_LOCKED"));
        send(setup, delete("/api/v1/setup-roles/" + administrator), "").andExpect(status().isUnprocessableContent());
        send(setup, delete("/api/v1/setup-roles/" + standardUser), "")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message").value("Standard User is a built-in role and can't be deleted."));
    }

    @Test
    void shouldDeleteOnlyRolesNoAccountHolds() throws Exception {
        long used = createRole("Used " + unique(), false);
        createUserWithSetupRole(codeOf(used), "EMPLOYEE");
        long unused = createRole("Unused " + unique(), false);

        send(setup, delete("/api/v1/setup-roles/" + used), "")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message").value("1 user has this role. Give them another Setup role first."));
        send(setup, delete("/api/v1/setup-roles/" + unused), "").andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/setup-roles/" + unused).session(setup)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/setup-roles").session(setup))
                .andExpect(jsonPath("$.data[*].id", not(hasItem((int) unused))));
    }

    @Test
    void shouldNotLetUsersRemoveSetupFromTheirOwnRole_butLetOthers() throws Exception {
        long developers = createRole("Developers " + unique(), true);
        User developer = createUserWithSetupRole(codeOf(developers), "EMPLOYEE");
        MockHttpSession developerSession = signIn(developer, PASSWORD);
        mockMvc.perform(get("/api/v1/auth/me").session(developerSession))
                .andExpect(jsonPath("$.data.permissions", hasKey("setup.access")));

        send(developerSession, put("/api/v1/setup-roles/" + developers), body("Developers X", false, 0L, "dashboard"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message").value("You can't remove Setup access from your own Setup role."));

        send(setup, put("/api/v1/setup-roles/" + developers), body("Developers X", false, 0L, "dashboard"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/auth/me").session(developerSession))
                .andExpect(jsonPath("$.data.permissions", not(hasKey("setup.access"))));
    }

    @Test
    void shouldRejectAStaleVersion() throws Exception {
        long role = createRole("Stale " + unique(), false);
        send(setup, put("/api/v1/setup-roles/" + role), body("Stale A " + unique(), false, 0L, "dashboard"))
                .andExpect(status().isOk());

        send(setup, put("/api/v1/setup-roles/" + role), body("Stale B " + unique(), false, 0L, "leave"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("CONCURRENT_MODIFICATION"));
    }

    // ------------------------------------------------------------------ helpers

    private static String unique() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private static String body(String name, boolean setupAccess, Long version, String... pages) {
        StringBuilder list = new StringBuilder();
        for (String page : pages) {
            list.append(list.isEmpty() ? "" : ",").append('"').append(page).append('"');
        }
        return "{\"name\":\"%s\",\"description\":\"Test role\",\"setupAccess\":%s,\"pages\":[%s],\"version\":%s}"
                .formatted(name, setupAccess, list, version);
    }

    private long createRole(String name, boolean setupAccess) throws Exception {
        String json = send(setup, post("/api/v1/setup-roles"), body(name, setupAccess, null, "dashboard"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.data.id")).longValue();
    }

    private String codeOf(long roleId) {
        return setupRoleRepository.findById(roleId).orElseThrow().getCode();
    }

    private User createUserWithSetupRole(String setupRoleCode, String... roleCodes) {
        User user = createUser(PASSWORD, false, setupRoleCode);
        for (String code : roleCodes) {
            userRoleRepository.save(new UserRole(user, roleRepository.findByCode(code).orElseThrow()));
        }
        return user;
    }

    private ResultActions send(MockHttpSession session, MockHttpServletRequestBuilder request, String json)
            throws Exception {
        return mockMvc.perform(request.session(session).with(xsrf()).contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
