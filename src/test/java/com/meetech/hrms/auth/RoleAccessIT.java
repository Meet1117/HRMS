package com.meetech.hrms.auth;

import static com.meetech.hrms.support.Xsrf.xsrf;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.meetech.hrms.AbstractIntegrationTest;
import com.meetech.hrms.auth.dto.RoleDetailResponse;
import com.meetech.hrms.auth.dto.RolePermissionResponse;
import com.meetech.hrms.auth.entity.Role;
import com.meetech.hrms.auth.entity.User;
import com.meetech.hrms.auth.service.RoleService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;

import tools.jackson.databind.json.JsonMapper;

class RoleAccessIT extends AbstractIntegrationTest {

    private static final String PASSWORD = "Correct#Pass1";

    @Autowired
    private RoleService roleService;

    @Autowired
    private JsonMapper jsonMapper;

    // ------------------------------------------------------------------ /auth/me

    @Test
    void shouldReturnRolesAndMergedPermissions_inCurrentUser() throws Exception {
        User manager = createUserWithRoles(PASSWORD, "EMPLOYEE", "MANAGER");
        MockHttpSession session = signIn(manager, PASSWORD);

        mockMvc.perform(get("/api/v1/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roles", hasItem("MANAGER")))
                .andExpect(jsonPath("$.data.permissions['leave.view']").value("TEAM"))        // SELF + TEAM → TEAM
                .andExpect(jsonPath("$.data.permissions['leave.apply']").isEmpty())           // granted, no scope
                .andExpect(jsonPath("$.data.permissions['role.manage']").doesNotExist());
    }

    // ------------------------------------------------------------------ backend enforcement

    /** Roadmap "done when": an Employee cannot reach admin/HR APIs even by calling the URL directly. */
    @Test
    void shouldReturn403_whenEmployeeCallsAdminApisDirectly() throws Exception {
        User employee = createUserWithRoles(PASSWORD, "EMPLOYEE");
        MockHttpSession session = signIn(employee, PASSWORD);
        Long roleId = roleId("EMPLOYEE");

        mockMvc.perform(get("/api/v1/roles").session(session))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"));
        mockMvc.perform(put("/api/v1/roles/" + roleId + "/permissions").session(session).with(xsrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"version\":0,\"permissions\":[]}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/users").session(session)).andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/users/" + employee.getId()).session(session).with(xsrf())
                        .contentType(MediaType.APPLICATION_JSON).content(
                                "{\"firstName\":\"X\",\"email\":\"x@example.com\",\"username\":\"xxx\","
                                + "\"setupRoleId\":1,\"roles\":[\"HR\"],\"version\":0}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldLetSuperAdminSeeRolesAndTheFullCatalogue() throws Exception {
        MockHttpSession admin = signIn(createUserWithRoles(PASSWORD, "EMPLOYEE", "SUPER_ADMIN"), PASSWORD);

        mockMvc.perform(get("/api/v1/roles").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(5)))
                .andExpect(jsonPath("$.data[4].code").value("SUPER_ADMIN"))
                .andExpect(jsonPath("$.data[4].allPermissions").value(true))
                .andExpect(jsonPath("$.data[4].permissionCount").value(45))
                .andExpect(jsonPath("$.data[0].code").value("EMPLOYEE"))
                .andExpect(jsonPath("$.data[0].permissionCount").value(13));
        mockMvc.perform(get("/api/v1/permissions").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(45)));
    }

    // ------------------------------------------------------------------ editing role permissions

    @Test
    void shouldApplyAPermissionChange_onTheNextRequest_withoutSigningInAgain() throws Exception {
        MockHttpSession admin = signIn(createUserWithRoles(PASSWORD, "EMPLOYEE", "SUPER_ADMIN"), PASSWORD);
        MockHttpSession hr = signIn(createUserWithRoles(PASSWORD, "EMPLOYEE", "HR"), PASSWORD);
        Long hrRoleId = roleId("HR");
        RoleDetailResponse original = roleService.getRole(hrRoleId);
        mockMvc.perform(get("/api/v1/roles").session(hr)).andExpect(status().isForbidden());

        try {
            List<RolePermissionResponse> withRoleView = new ArrayList<>(original.permissions());
            withRoleView.add(new RolePermissionResponse("role.view", null));
            savePermissions(admin, hrRoleId, original.version(), withRoleView).andExpect(status().isOk());

            mockMvc.perform(get("/api/v1/roles").session(hr)).andExpect(status().isOk());
        } finally {
            RoleDetailResponse changed = roleService.getRole(hrRoleId);
            savePermissions(admin, hrRoleId, changed.version(), original.permissions()).andExpect(status().isOk());
        }
        mockMvc.perform(get("/api/v1/roles").session(hr)).andExpect(status().isForbidden());
    }

    @Test
    void shouldRefuseToEditTheSuperAdminRole() throws Exception {
        MockHttpSession admin = signIn(createUserWithRoles(PASSWORD, "EMPLOYEE", "SUPER_ADMIN"), PASSWORD);

        savePermissions(admin, roleId(Role.SUPER_ADMIN), 0L, List.of())
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.errorCode").value("SYSTEM_ROLE_LOCKED"));
    }

    @Test
    void shouldRejectAStaleVersion_soTwoAdminsDontOverwriteEachOther() throws Exception {
        MockHttpSession admin = signIn(createUserWithRoles(PASSWORD, "EMPLOYEE", "SUPER_ADMIN"), PASSWORD);
        Long roleId = roleId("MANAGEMENT");
        RoleDetailResponse current = roleService.getRole(roleId);

        savePermissions(admin, roleId, current.version() - 1, current.permissions())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("CONCURRENT_MODIFICATION"));
    }

    @Test
    void shouldRequireAScope_forScopedPermissions() throws Exception {
        MockHttpSession admin = signIn(createUserWithRoles(PASSWORD, "EMPLOYEE", "SUPER_ADMIN"), PASSWORD);
        Long roleId = roleId("MANAGER");
        RoleDetailResponse current = roleService.getRole(roleId);

        savePermissions(admin, roleId, current.version(), List.of(new RolePermissionResponse("leave.view", null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.permissions").value("Choose a data scope for leave.view"));
        savePermissions(admin, roleId, current.version(), List.of(new RolePermissionResponse("no.such", null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.permissions").value("Unknown permission: no.such"));
    }

    // ------------------------------------------------------------------ helpers

    private Long roleId(String code) {
        return roleRepository.findByCode(code).orElseThrow().getId();
    }

    private ResultActions savePermissions(MockHttpSession session, Long roleId, Long version,
                                          List<RolePermissionResponse> permissions) throws Exception {
        String body = jsonMapper.writeValueAsString(new SaveBody(version, permissions));
        return mockMvc.perform(put("/api/v1/roles/" + roleId + "/permissions").session(session).with(xsrf())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }


    @JsonInclude(JsonInclude.Include.ALWAYS)
    private record SaveBody(Long version, List<RolePermissionResponse> permissions) {
    }
}
