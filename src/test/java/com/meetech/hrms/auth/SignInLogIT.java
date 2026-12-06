package com.meetech.hrms.auth;

import static com.meetech.hrms.support.Xsrf.xsrf;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.meetech.hrms.AbstractIntegrationTest;
import com.meetech.hrms.auth.entity.User;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;

/** Setup → User Logs: every sign-in attempt is recorded (AuthService → SignInLogService). */
class SignInLogIT extends AbstractIntegrationTest {

    private static final String PASSWORD = "Correct#Pass1";
    private static final String CHROME_ON_MAC =
            "Mozilla/5.0 (Macintosh; Intel Mac OS X 14_5) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Safari/537.36";

    private MockHttpSession setup;

    @BeforeEach
    void signInAsSetupUser() throws Exception {
        setup = signIn(createSetupAdmin(PASSWORD, "EMPLOYEE"), PASSWORD);
    }

    @Test
    void shouldLogASuccessfulSignIn_withIpAndBrowser() throws Exception {
        User user = createUserWithRoles(PASSWORD, "EMPLOYEE");

        login(user.getUsername().toUpperCase(), PASSWORD).andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/sign-in-logs?userId=" + user.getId()).session(setup))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].outcome").value("SUCCESS"))
                .andExpect(jsonPath("$.data[0].username").value(user.getUsername()))
                .andExpect(jsonPath("$.data[0].displayName").value(user.getDisplayName()))
                .andExpect(jsonPath("$.data[0].ipAddress").value("127.0.0.1"))
                .andExpect(jsonPath("$.data[0].userAgent").value(CHROME_ON_MAC))
                .andExpect(jsonPath("$.data[0].occurredAt").exists());
    }

    /** Refused attempts are logged too – newest first – and the API still answers with the generic error. */
    @Test
    void shouldLogEveryRefusedAttempt_withItsReason() throws Exception {
        User user = createUserWithRoles(PASSWORD, "EMPLOYEE");
        for (int attempt = 1; attempt <= 5; attempt++) {
            login(user.getUsername(), "Wrong#Pass1").andExpect(status().isUnauthorized());
        }
        login(user.getUsername(), PASSWORD).andExpect(status().isUnauthorized());          // locked now

        mockMvc.perform(get("/api/v1/sign-in-logs?userId=" + user.getId() + "&size=10").session(setup))
                .andExpect(jsonPath("$.data[*].outcome", contains("LOCKED", "WRONG_PASSWORD", "WRONG_PASSWORD",
                        "WRONG_PASSWORD", "WRONG_PASSWORD", "WRONG_PASSWORD")));
        mockMvc.perform(get("/api/v1/sign-in-logs?userId=" + user.getId() + "&outcome=LOCKED").session(setup))
                .andExpect(jsonPath("$.data.length()").value(1));
    }

    @Test
    void shouldLogUnknownAndDeactivatedAccounts() throws Exception {
        String typed = "nobody-" + UUID.randomUUID().toString().substring(0, 8);
        User inactive = createUserWithRoles(PASSWORD, "EMPLOYEE");
        inactive.setActive(false);
        userRepository.save(inactive);

        login(typed.toUpperCase(), PASSWORD).andExpect(status().isUnauthorized());
        login(inactive.getUsername(), PASSWORD).andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/sign-in-logs?search=" + typed).session(setup))
                .andExpect(jsonPath("$.data[0].outcome").value("UNKNOWN_ACCOUNT"))
                .andExpect(jsonPath("$.data[0].username").value(typed))      // stored as typed (lower-case)
                .andExpect(jsonPath("$.data[0].userId").doesNotExist());
        mockMvc.perform(get("/api/v1/sign-in-logs?userId=" + inactive.getId()).session(setup))
                .andExpect(jsonPath("$.data[0].outcome").value("INACTIVE"));
    }

    @Test
    void shouldShowTheLogOnlyWithSetupAccess() throws Exception {
        MockHttpSession superAdmin = signIn(createUserWithRoles(PASSWORD, "EMPLOYEE", "SUPER_ADMIN"), PASSWORD);

        mockMvc.perform(get("/api/v1/sign-in-logs").session(superAdmin)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/sign-in-logs?sort=userAgentX,asc").session(setup))
                .andExpect(status().isBadRequest());
    }

    private ResultActions login(String username, String password) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/login").with(xsrf())
                .header(HttpHeaders.USER_AGENT, CHROME_ON_MAC)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"));
    }
}
