package com.meetech.hrms.auth;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.meetech.hrms.AbstractIntegrationTest;
import com.meetech.hrms.auth.entity.SetupRole;
import com.meetech.hrms.auth.entity.User;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;

/** The "User account" search on the employee form (GET /users/assignable). */
class AssignableAccountIT extends AbstractIntegrationTest {

    private static final String PASSWORD = "Correct#Pass1";

    @Autowired
    private JdbcTemplate jdbc;

    private MockHttpSession hr;
    private String tag;

    @BeforeEach
    void setUp() throws Exception {
        hr = signIn(createUserWithRoles(PASSWORD, "EMPLOYEE", "HR"), PASSWORD);
        tag = "q" + UUID.randomUUID().toString().replace("-", "").substring(0, 6);    // keeps tests apart
    }

    @Test
    void shouldNeedThreeCharacters_andEmployeeFormPermissions() throws Exception {
        mockMvc.perform(get("/api/v1/users/assignable?q=ab").session(hr)).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/users/assignable?q=abc").session(hr)).andExpect(status().isOk());
        MockHttpSession employee = signIn(createUserWithRoles(PASSWORD, "EMPLOYEE"), PASSWORD);
        mockMvc.perform(get("/api/v1/users/assignable?q=abc").session(employee)).andExpect(status().isForbidden());
    }

    /** Exact username, then username prefix, then name prefix, then a later name word, then anything containing. */
    @Test
    void shouldRankTheBestMatchesFirst() throws Exception {
        account("z" + tag + "x", "Zed Only");                          // username contains (rank 4)
        account("b" + tag, "Asha " + tag);                            // a name word starts (rank 3)
        account("c" + UUID.randomUUID().toString().substring(0, 4), tag + " Kumar");   // name starts (rank 2)
        account(tag + "plus", "Someone");                             // username starts (rank 1)
        account(tag, "Exact Match");                                   // exact username (rank 0)

        mockMvc.perform(get("/api/v1/users/assignable?q=" + tag.toUpperCase()).session(hr))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].displayName",
                        contains("Exact Match", "Someone", tag + " Kumar", "Asha " + tag, "Zed Only")));
        mockMvc.perform(get("/api/v1/users/assignable?q=" + tag + "&limit=2").session(hr))
                .andExpect(jsonPath("$.data.length()").value(2));
    }

    @Test
    void shouldOfferOnlyFreeAccounts_plusTheEditedEmployeesOwn() throws Exception {
        User free = account(tag + "free", "Free One");
        User taken = account(tag + "taken", "Taken One");
        Long employeeId = anyEmployeeId();
        jdbc.update("UPDATE users SET employee_id = ? WHERE id = ?", employeeId, taken.getId());

        mockMvc.perform(get("/api/v1/users/assignable?q=" + tag).session(hr))
                .andExpect(jsonPath("$.data[*].username", hasItem(free.getUsername())))
                .andExpect(jsonPath("$.data[*].username", not(hasItem(taken.getUsername()))));
        mockMvc.perform(get("/api/v1/users/assignable?q=" + tag + "&employeeId=" + employeeId).session(hr))
                .andExpect(jsonPath("$.data[*].username", hasItem(taken.getUsername())));
    }

    @Test
    void shouldTreatPercentAndUnderscoreAsPlainText() throws Exception {
        account(tag + "_x", "Under Score");
        account(tag + "ax", "Not Matching");

        mockMvc.perform(get("/api/v1/users/assignable?q=" + tag + "_x").session(hr))
                .andExpect(jsonPath("$.data[*].displayName", contains("Under Score")));
        mockMvc.perform(get("/api/v1/users/assignable?q=%25%25%25").session(hr))
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    // ------------------------------------------------------------------ helpers

    private User account(String username, String displayName) {
        User user = new User(username, username + "@example.com", displayName, passwordEncoder.encode(PASSWORD));
        user.setSetupRoleId(setupRoleRepository.findByCode(SetupRole.STANDARD_USER).orElseThrow().getId());
        return userRepository.save(user);
    }

    /** An employee row to link to (created by a minimal insert – the employee API is tested elsewhere). */
    private Long anyEmployeeId() {
        Long branch = jdbc.queryForObject("INSERT INTO branches (code, name, state) VALUES (?, 'B', 'MAHARASHTRA') RETURNING id", Long.class, tag.toUpperCase());
        Long department = jdbc.queryForObject("INSERT INTO departments (code, name) VALUES (?, 'D') RETURNING id", Long.class, tag.toUpperCase());
        Long designation = jdbc.queryForObject("INSERT INTO designations (code, name) VALUES (?, 'G') RETURNING id", Long.class, tag.toUpperCase());
        Long type = jdbc.queryForObject("SELECT id FROM employment_types WHERE code = 'PERMANENT'", Long.class);
        return jdbc.queryForObject("""
                INSERT INTO employees (employee_code, first_name, last_name, gender, date_of_birth, joining_date, status,
                                       branch_id, department_id, designation_id, employment_type_id)
                VALUES (?, 'A', 'B', 'MALE', '1990-01-01', '2020-01-01', 'ACTIVE', ?, ?, ?, ?) RETURNING id""",
                Long.class, tag.toUpperCase(), branch, department, designation, type);
    }
}
