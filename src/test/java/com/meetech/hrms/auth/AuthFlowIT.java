package com.meetech.hrms.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static com.meetech.hrms.support.Xsrf.xsrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.util.Arrays;

import jakarta.servlet.http.Cookie;

import com.meetech.hrms.AbstractIntegrationTest;
import com.meetech.hrms.auth.entity.Role;
import com.meetech.hrms.auth.entity.SetupRole;
import com.meetech.hrms.auth.entity.User;
import com.meetech.hrms.auth.entity.UserRole;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

class AuthFlowIT extends AbstractIntegrationTest {

    private static final String PASSWORD = "Correct#Pass1";
    private static final String NEW_PASSWORD = "Brand#NewPass2";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    // ------------------------------------------------------------------ login

    @Test
    void shouldSignIn_andServeCurrentUser_whenCredentialsAreValid() throws Exception {
        User user = createUser(PASSWORD, false);

        MockHttpSession session = sessionOf(login(user.getUsername(), PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value(user.getUsername()))
                .andExpect(jsonPath("$.data.mustChangePassword").value(false))
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist()));

        mockMvc.perform(get("/api/v1/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value(user.getEmail()))
                .andExpect(jsonPath("$.data.lastLoginAt").isNotEmpty());
    }

    @Test
    void shouldSignIn_withTheUsernameInAnyCase() throws Exception {
        User user = createUser(PASSWORD, false);

        login(user.getUsername().toUpperCase(), PASSWORD).andExpect(status().isOk());
    }

    /** Several accounts may share an email, so only the username signs in (06-Dec-2026). */
    @Test
    void shouldRefuseSigningInWithTheEmail() throws Exception {
        User user = createUser(PASSWORD, false);

        login(user.getEmail(), PASSWORD)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("INVALID_CREDENTIALS"));
    }

    /** The one exception (06-Dec-2026): the first admin's email signs in the built-in Super Admin. */
    @Test
    void shouldSignInTheBuiltInSuperAdmin_withTheAdminEmail() throws Exception {
        User admin = createBuiltInAdmin(true);
        try {
            login(ADMIN_EMAIL.toUpperCase(), PASSWORD)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.username").value("admin"));
            login("admin", PASSWORD).andExpect(status().isOk());
        } finally {
            removeAccount(admin);
        }
    }

    @Test
    void shouldNotSignInOtherAccounts_sharingTheAdminEmail() throws Exception {
        User admin = createBuiltInAdmin(true);
        User other = createUser(PASSWORD, false);
        jdbc.update("UPDATE users SET email = ? WHERE id = ?", ADMIN_EMAIL, other.getId());
        try {
            login(ADMIN_EMAIL, PASSWORD).andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.username").value("admin"));   // never the other account
            login(ADMIN_EMAIL, "Wrong#Pass9").andExpect(status().isUnauthorized());
        } finally {
            removeAccount(other);
            removeAccount(admin);
        }
    }

    @Test
    void shouldRefuseTheAdminEmail_whenTheBuiltInAccountIsNoLongerSuperAdmin() throws Exception {
        User admin = createBuiltInAdmin(false);
        try {
            login(ADMIN_EMAIL, PASSWORD)
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.errorCode").value("INVALID_CREDENTIALS"));
        } finally {
            removeAccount(admin);
        }
    }

    @Test
    void shouldReturnGenericError_whenPasswordIsWrong() throws Exception {
        User user = createUser(PASSWORD, false);

        login(user.getUsername(), "Wrong#Pass1")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.message").value("Invalid username or password."));
    }

    @Test
    void shouldReturnSameGenericError_whenUserDoesNotExist() throws Exception {
        login("nobody@example.com", PASSWORD)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.message").value("Invalid username or password."));
    }

    @Test
    void shouldRefuseInactiveUser_withGenericError() throws Exception {
        User user = createUser(PASSWORD, false);
        user.setActive(false);
        userRepository.save(user);

        login(user.getUsername(), PASSWORD)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("INVALID_CREDENTIALS"));
    }

    @Test
    void shouldValidateLoginRequest() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login").with(xsrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"username\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.username").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.password").isNotEmpty());
    }

    // ------------------------------------------------------------------ account lock

    @Test
    void shouldLockAccount_onFifthWrongPassword_andUnlockAfter15Minutes() throws Exception {
        User user = createUser(PASSWORD, false);
        for (int attempt = 1; attempt <= 4; attempt++) {
            login(user.getUsername(), "Wrong#Pass1").andExpect(jsonPath("$.errorCode").value("INVALID_CREDENTIALS"));
        }

        login(user.getUsername(), "Wrong#Pass1")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("ACCOUNT_LOCKED"))
                .andExpect(jsonPath("$.message").value(
                        "Too many failed attempts. Try again in 15 minutes or reset your password."));

        login(user.getUsername(), PASSWORD)
                .andExpect(jsonPath("$.errorCode").value("ACCOUNT_LOCKED"));

        clock.advance(Duration.ofMinutes(15));
        login(user.getUsername(), PASSWORD).andExpect(status().isOk());
        assertThat(userRepository.findById(user.getId()).orElseThrow().getFailedAttempts()).isZero();
    }

    // ------------------------------------------------------------------ CSRF & session

    @Test
    void shouldRejectLogin_whenCsrfTokenIsMissing() throws Exception {
        User user = createUser(PASSWORD, false);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(loginJson(user.getUsername(), PASSWORD)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("CSRF_TOKEN_INVALID"));
    }

    @Test
    void shouldAcceptLogin_withCsrfTokenFromCookie_likeApiJsDoes() throws Exception {
        User user = createUser(PASSWORD, false);
        Cookie csrfCookie = mockMvc.perform(get("/login")).andReturn().getResponse().getCookie("XSRF-TOKEN");
        assertThat(csrfCookie).isNotNull();

        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .cookie(csrfCookie)
                        .header("X-XSRF-TOKEN", csrfCookie.getValue())
                        .contentType(MediaType.APPLICATION_JSON).content(loginJson(user.getUsername(), PASSWORD)))
                .andExpect(status().isOk())
                .andReturn();

        // The old token cookie is cleared and a new one issued in the same response
        Cookie rotated = Arrays.stream(result.getResponse().getCookies())
                .filter(cookie -> "XSRF-TOKEN".equals(cookie.getName()) && !cookie.getValue().isEmpty())
                .reduce((first, last) -> last)
                .orElse(null);
        assertThat(rotated).as("CSRF token is rotated on login").isNotNull();
        assertThat(rotated.getValue()).isNotEqualTo(csrfCookie.getValue());
    }

    /** Session-fixation protection: signing in on a browser that already has a session gets a new id. */
    @Test
    void shouldChangeSessionId_whenSigningInWithAnExistingSession() throws Exception {
        User user = createUser(PASSWORD, false);
        MockHttpSession session = sessionOf(login(user.getUsername(), PASSWORD));
        String idBefore = session.getId();

        MvcResult result = mockMvc.perform(post("/api/v1/auth/login").session(session).with(xsrf())
                        .with(request -> {
                            // A browser sends the session cookie; MockMvc's .session() alone doesn't
                            request.setRequestedSessionId(idBefore);
                            request.setRequestedSessionIdValid(true);
                            request.setRequestedSessionIdFromCookie(true);
                            return request;
                        })
                        .contentType(MediaType.APPLICATION_JSON).content(loginJson(user.getUsername(), PASSWORD)))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(result.getRequest().getSession(false).getId()).isNotEqualTo(idBefore);
    }

    /** Regression: the forced-change gate used to block signing in again from the same browser. */
    @Test
    void shouldAllowSigningInAgain_whilePasswordChangeIsPending() throws Exception {
        User user = createUser(PASSWORD, true);
        MockHttpSession session = sessionOf(login(user.getUsername(), PASSWORD));

        mockMvc.perform(post("/api/v1/auth/login").session(session).with(xsrf())
                        .contentType(MediaType.APPLICATION_JSON).content(loginJson(user.getUsername(), PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mustChangePassword").value(true));
    }

    @Test
    void shouldEndSession_onLogout() throws Exception {
        User user = createUser(PASSWORD, false);
        MockHttpSession session = sessionOf(login(user.getUsername(), PASSWORD));

        mockMvc.perform(post("/api/v1/auth/logout").session(session).with(xsrf()))
                .andExpect(status().isOk());

        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    void shouldReturn401_whenMeIsCalledWithoutSession() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("UNAUTHENTICATED"));
    }

    // ------------------------------------------------------------------ forced & voluntary password change

    @Test
    void shouldBlockOtherApis_untilFirstLoginPasswordIsChanged() throws Exception {
        User user = createUser(PASSWORD, true);
        MockHttpSession session = sessionOf(login(user.getUsername(), PASSWORD)
                .andExpect(jsonPath("$.data.mustChangePassword").value(true)));

        mockMvc.perform(get("/api/v1/employees").session(session))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("PASSWORD_CHANGE_REQUIRED"));
        mockMvc.perform(get("/api/v1/auth/me").session(session)).andExpect(status().isOk());

        MockHttpSession newSession = sessionOf(changePassword(session, PASSWORD, NEW_PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mustChangePassword").value(false)));

        // Gate lifted: the request now reaches the normal permission check (a plain employee may not list employees)
        mockMvc.perform(get("/api/v1/employees").session(newSession))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"));
        login(user.getUsername(), NEW_PASSWORD).andExpect(status().isOk());
    }

    @Test
    void shouldRejectChange_whenCurrentPasswordIsWrong() throws Exception {
        User user = createUser(PASSWORD, false);
        MockHttpSession session = sessionOf(login(user.getUsername(), PASSWORD));

        changePassword(session, "Not#MyPass1", NEW_PASSWORD)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.currentPassword").value("Current password is incorrect."));
    }

    @Test
    void shouldRejectNewPassword_whenItBreaksThePolicy() throws Exception {
        User user = createUser(PASSWORD, false);
        MockHttpSession session = sessionOf(login(user.getUsername(), PASSWORD));

        changePassword(session, PASSWORD, "weakpass")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.newPassword").isNotEmpty());
    }

    @Test
    void shouldRejectReuse_ofAnyOfTheLastThreePasswords() throws Exception {
        User user = createUser(PASSWORD, false);
        MockHttpSession session = sessionOf(login(user.getUsername(), PASSWORD));
        session = sessionOf(changePassword(session, PASSWORD, "Second#Pass2").andExpect(status().isOk()));
        session = sessionOf(changePassword(session, "Second#Pass2", "Third#Pass3").andExpect(status().isOk()));

        changePassword(session, "Third#Pass3", "Third#Pass3")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.newPassword").value("You can't reuse one of your last 3 passwords."));
        changePassword(session, "Third#Pass3", PASSWORD)
                .andExpect(jsonPath("$.fieldErrors.newPassword").value("You can't reuse one of your last 3 passwords."));
        changePassword(session, "Third#Pass3", "Fourth#Pass4").andExpect(status().isOk());
    }

    @Test
    void shouldSignOutOtherSessions_whenPasswordIsChanged() throws Exception {
        User user = createUser(PASSWORD, false);
        MockHttpSession laptop = sessionOf(login(user.getUsername(), PASSWORD));
        MockHttpSession phone = sessionOf(login(user.getUsername(), PASSWORD));

        changePassword(laptop, PASSWORD, NEW_PASSWORD).andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/auth/me").session(phone))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("SESSION_EXPIRED"));
    }

    @Test
    void shouldRecordWhoChangedTheRow_inAuditColumns() throws Exception {
        User user = createUser(PASSWORD, false);
        MockHttpSession session = sessionOf(login(user.getUsername(), PASSWORD));

        changePassword(session, PASSWORD, NEW_PASSWORD).andExpect(status().isOk());

        assertThat(userRepository.findById(user.getId()).orElseThrow().getUpdatedBy()).isEqualTo(user.getId());
    }

    // ------------------------------------------------------------------ helpers

    private ResultActions login(String username, String password) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/login").with(xsrf())
                .contentType(MediaType.APPLICATION_JSON).content(loginJson(username, password)));
    }

    private ResultActions changePassword(MockHttpSession session, String current, String next) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/change-password").session(session).with(xsrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentPassword\":\"" + current + "\",\"newPassword\":\"" + next + "\"}"));
    }

    private static MockHttpSession sessionOf(ResultActions actions) {
        return (MockHttpSession) actions.andReturn().getRequest().getSession(false);
    }

    private static String loginJson(String username, String password) {
        return "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}";
    }

    // ------------------------------------------------------------------ helpers (built-in admin)

    /** The account AdminBootstrap creates: username "admin" with the configured admin email. */
    private User createBuiltInAdmin(boolean superAdmin) {
        User admin = new User("admin", ADMIN_EMAIL, "Super Admin", passwordEncoder.encode(PASSWORD));
        admin.setSetupRoleId(setupRoleRepository.findByCode(SetupRole.ADMINISTRATOR).orElseThrow().getId());
        admin = userRepository.save(admin);
        if (superAdmin) {
            userRoleRepository.save(new UserRole(admin, roleRepository.findByCode(Role.SUPER_ADMIN).orElseThrow()));
        }
        return admin;
    }

    /** Removes a test account completely, so "admin" is free for the next test. */
    private void removeAccount(User user) {
        jdbc.update("DELETE FROM user_roles WHERE user_id = ?", user.getId());
        jdbc.update("DELETE FROM password_history WHERE user_id = ?", user.getId());
        jdbc.update("DELETE FROM password_reset_tokens WHERE user_id = ?", user.getId());
        jdbc.update("DELETE FROM users WHERE id = ?", user.getId());
    }
}
