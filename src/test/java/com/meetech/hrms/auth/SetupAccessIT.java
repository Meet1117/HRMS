package com.meetech.hrms.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import com.meetech.hrms.AbstractIntegrationTest;
import com.meetech.hrms.auth.entity.User;
import com.meetech.hrms.auth.entity.UserRole;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;

/** Setup roles: Setup access + the page ceiling over the software roles (V009, PermissionService). */
class SetupAccessIT extends AbstractIntegrationTest {

    private static final String PASSWORD = "Correct#Pass1";

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void shouldGiveSetupAccess_onlyThroughTheSetupRole() throws Exception {
        MockHttpSession administrator = signIn(createSetupAdmin(PASSWORD, "EMPLOYEE"), PASSWORD);
        MockHttpSession superAdmin = signIn(createUserWithRoles(PASSWORD, "EMPLOYEE", "SUPER_ADMIN"), PASSWORD);

        mockMvc.perform(get("/api/v1/auth/me").session(administrator))
                .andExpect(jsonPath("$.data.permissions", hasKey("setup.access")))
                .andExpect(jsonPath("$.data.permissions", hasKey("dashboard.view")));
        // Super Admin is a software role: every page, but Setup only through a Setup role
        mockMvc.perform(get("/api/v1/auth/me").session(superAdmin))
                .andExpect(jsonPath("$.data.permissions", hasKey("role.manage")))
                .andExpect(jsonPath("$.data.permissions", not(hasKey("setup.access"))));
        mockMvc.perform(get("/api/v1/company").session(administrator)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/company").session(superAdmin)).andExpect(status().isForbidden());
    }

    @Test
    void shouldBlockPagesTheSetupRoleDoesNotAllow_whateverTheSoftwareRolesGrant() throws Exception {
        String limited = createSetupRole(false, "dashboard", "branches");
        User hr = createUserWithSetupRole(limited, "EMPLOYEE", "HR");
        User superAdmin = createUserWithSetupRole(limited, "EMPLOYEE", "SUPER_ADMIN");
        MockHttpSession hrSession = signIn(hr, PASSWORD);
        MockHttpSession superAdminSession = signIn(superAdmin, PASSWORD);

        mockMvc.perform(get("/api/v1/auth/me").session(hrSession))
                .andExpect(jsonPath("$.data.permissions", hasKey("dashboard.view")))
                .andExpect(jsonPath("$.data.permissions", hasKey("branch.manage")))
                .andExpect(jsonPath("$.data.permissions", not(hasKey("shift.view"))))
                .andExpect(jsonPath("$.data.permissions", not(hasKey("leave.view"))))
                .andExpect(jsonPath("$.data.permissions", not(hasKey("setup.access"))));
        mockMvc.perform(get("/api/v1/branches").session(hrSession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/shifts").session(hrSession)).andExpect(status().isForbidden());

        // The ceiling applies to Super Admin too
        mockMvc.perform(get("/api/v1/roles").session(superAdminSession)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/branches").session(superAdminSession)).andExpect(status().isOk());
    }

    @Test
    void shouldGiveSetupAccess_toACustomSetupRoleThatAllowsIt() throws Exception {
        String developer = createSetupRole(true, "dashboard");
        MockHttpSession session = signIn(createUserWithSetupRole(developer, "EMPLOYEE"), PASSWORD);

        mockMvc.perform(get("/api/v1/auth/me").session(session))
                .andExpect(jsonPath("$.data.permissions", hasKey("setup.access")))
                .andExpect(jsonPath("$.data.permissions", not(hasKey("leave.apply"))));
        mockMvc.perform(get("/api/v1/company").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/users").session(session)).andExpect(status().isOk());
    }

    @Test
    void shouldHaveLinkedEveryLivePermissionToAPage_andGivenStandardUserEveryPage() {
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM permissions WHERE is_deleted = FALSE AND page_id IS NULL", Long.class)).isZero();
        assertThat(jdbc.queryForList("SELECT code FROM permissions WHERE is_deleted = TRUE", String.class))
                .contains("user.view", "user.manage", "company.view", "company.manage");
        Long pages = jdbc.queryForObject("SELECT COUNT(*) FROM app_pages", Long.class);
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM setup_role_pages srp JOIN setup_roles sr ON sr.id = srp.setup_role_id
                WHERE sr.code = 'STANDARD_USER' AND srp.is_deleted = FALSE""", Long.class)).isEqualTo(pages);
    }

    // ------------------------------------------------------------------ helpers

    /** Inserts a custom Setup role allowing the given pages; returns its code. (The Roles screen comes in Phase D.) */
    private String createSetupRole(boolean setupAccess, String... pageCodes) {
        String code = "TEST_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
        jdbc.update("INSERT INTO setup_roles (code, name, setup_access, sort_order) VALUES (?, ?, ?, 100)",
                code, "Role " + code, setupAccess);
        for (String page : List.of(pageCodes)) {
            jdbc.update("""
                    INSERT INTO setup_role_pages (setup_role_id, page_id)
                    SELECT sr.id, ap.id FROM setup_roles sr, app_pages ap WHERE sr.code = ? AND ap.code = ?""", code, page);
        }
        return code;
    }

    private User createUserWithSetupRole(String setupRoleCode, String... roleCodes) {
        User user = createUser(PASSWORD, false, setupRoleCode);
        for (String code : roleCodes) {
            userRoleRepository.save(new UserRole(user, roleRepository.findByCode(code).orElseThrow()));
        }
        return user;
    }
}
