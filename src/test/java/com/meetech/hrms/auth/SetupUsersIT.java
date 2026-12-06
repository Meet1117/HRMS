package com.meetech.hrms.auth;

import static com.meetech.hrms.support.Xsrf.xsrf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import jakarta.mail.Address;
import jakarta.mail.internet.MimeMessage;

import com.jayway.jsonpath.JsonPath;
import com.meetech.hrms.AbstractIntegrationTest;
import com.meetech.hrms.auth.entity.SetupRole;
import com.meetech.hrms.auth.entity.User;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.mockito.invocation.Invocation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Setup → Users (UserAccountController / SetupUserService). */
class SetupUsersIT extends AbstractIntegrationTest {

    private static final String PASSWORD = "Correct#Pass1";
    private static final String NEW_PASSWORD = "Brand#NewPass2";
    private static final Pattern TOKEN_IN_LINK = Pattern.compile("token=([A-Za-z0-9_-]+)");
    private static final long MAIL_WAIT_MS = 5000;

    @Autowired
    private JdbcTemplate jdbc;

    private User setupUser;
    private MockHttpSession setup;
    private long administratorId;
    private long standardUserId;

    @BeforeEach
    void signInAsSetupUser() throws Exception {
        setupUser = createSetupAdmin(PASSWORD, "EMPLOYEE", "HR");          // Setup access, no role.manage
        setup = signIn(setupUser, PASSWORD);
        administratorId = setupRoleRepository.findByCode(SetupRole.ADMINISTRATOR).orElseThrow().getId();
        standardUserId = setupRoleRepository.findByCode(SetupRole.STANDARD_USER).orElseThrow().getId();
    }

    // ------------------------------------------------------------------ access

    @Test
    void shouldRefuseEveryoneWithoutSetupAccess_evenSuperAdmins() throws Exception {
        MockHttpSession hr = signIn(createUserWithRoles(PASSWORD, "EMPLOYEE", "HR"), PASSWORD);
        MockHttpSession superAdmin = signIn(createUserWithRoles(PASSWORD, "EMPLOYEE", "SUPER_ADMIN"), PASSWORD);

        for (MockHttpSession session : new MockHttpSession[] {hr, superAdmin}) {
            mockMvc.perform(get("/api/v1/users").session(session)).andExpect(status().isForbidden());
            mockMvc.perform(get("/api/v1/setup-roles/options").session(session)).andExpect(status().isForbidden());
            send(session, post("/api/v1/users"), body(unique(), "MANAGER", standardUserId, null))
                    .andExpect(status().isForbidden());
        }
        mockMvc.perform(get("/api/v1/roles/options").session(hr)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/roles/options").session(setup))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].code", hasItem("SUPER_ADMIN")));
        mockMvc.perform(get("/api/v1/setup-roles/options").session(setup))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.code == 'ADMINISTRATOR')].setupAccess", hasItem(true)))
                .andExpect(jsonPath("$.data[?(@.code == 'STANDARD_USER')].setupAccess", hasItem(false)));
    }

    // ------------------------------------------------------------------ creating

    /** The whole flow: Setup creates the account → email link → password → sign in with the username. */
    @Test
    void shouldCreateAnAccount_thatSignsInWithItsUsername_afterChoosingAPasswordFromTheEmail() throws Exception {
        String name = unique();
        String username = name + "@gmail.com";                       // a username may look like an email

        send(setup, post("/api/v1/users"), body(name, "MANAGER", standardUserId, null)
                        .replace("\"username\":\"" + name + "\"", "\"username\":\"" + username.toUpperCase() + "\""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.username").value(username))
                .andExpect(jsonPath("$.data.displayName").value("Meet " + name))
                .andExpect(jsonPath("$.data.phone").value("+91 98765 43210"))
                .andExpect(jsonPath("$.data.status").value("INVITED"))
                .andExpect(jsonPath("$.data.setupRoleName").value("Standard User"))
                .andExpect(jsonPath("$.data.roles", containsInAnyOrder("EMPLOYEE", "MANAGER")));

        String token = tokenFrom(captureSentEmailTo(name.toLowerCase() + "@example.com"));
        mockMvc.perform(post("/api/v1/auth/reset-password").with(xsrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + token + "\",\"newPassword\":\"" + NEW_PASSWORD + "\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/auth/login").with(xsrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + NEW_PASSWORD + "\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/users?status=ACTIVE&search=" + name).session(setup))
                .andExpect(jsonPath("$.data[0].username").value(username));
    }

    @Test
    void shouldRefuseDuplicateUsernames_ignoringCase() throws Exception {
        String name = unique();
        send(setup, post("/api/v1/users"), body(name, "MANAGER", standardUserId, null)).andExpect(status().isCreated());

        send(setup, post("/api/v1/users"), body(unique(), "MANAGER", standardUserId, null)
                        .replaceFirst("\"username\":\"[^\"]+\"", "\"username\":\"" + name.toUpperCase() + "\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.username").value("Another account already uses this username."));
    }

    /**
     * One person may hold several accounts: they share the email (each mail names its username), and
     * a username may even look like another account's email – the two are separate.
     */
    @Test
    void shouldLetSeveralAccountsShareOneEmail_eachWithItsOwnInvitation() throws Exception {
        String shared = unique() + "@example.com";
        String first = unique();
        String second = unique();
        send(setup, post("/api/v1/users"), body(first, "MANAGER", standardUserId, null)
                        .replaceFirst("\"email\":\"[^\"]+\"", "\"email\":\"" + shared + "\""))
                .andExpect(status().isCreated());
        send(setup, post("/api/v1/users"), body(second, "HR", standardUserId, null)
                        .replaceFirst("\"email\":\"[^\"]+\"", "\"email\":\"" + shared.toUpperCase() + "\"")
                        .replaceFirst("\"username\":\"[^\"]+\"", "\"username\":\"" + shared + "\""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.username").value(shared))
                .andExpect(jsonPath("$.data.email").value(shared));

        List<String> bodies = emailsSentTo(shared, 2);
        assertThat(bodies).anyMatch(text -> text.contains(first.toLowerCase()));
        assertThat(bodies).anyMatch(text -> text.contains(shared));
    }

    @Test
    void shouldValidateTheForm() throws Exception {
        send(setup, post("/api/v1/users"), """
                {"firstName":"","email":"not-an-email","username":"a b","phone":"12","setupRoleId":null,"roles":[]}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors", hasKey("firstName")))
                .andExpect(jsonPath("$.fieldErrors", hasKey("email")))
                .andExpect(jsonPath("$.fieldErrors", hasKey("username")))
                .andExpect(jsonPath("$.fieldErrors", hasKey("phone")))
                .andExpect(jsonPath("$.fieldErrors", hasKey("setupRoleId")));
        send(setup, post("/api/v1/users"), body(unique(), "NOT_A_ROLE", standardUserId, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.roles").value("Unknown role: NOT_A_ROLE"));
    }

    // ------------------------------------------------------------------ editing

    @Test
    void shouldApplyNewRolesAndSetupRole_onTheTargetsNextRequest() throws Exception {
        User target = createUserWithRoles(PASSWORD, "EMPLOYEE");
        MockHttpSession targetSession = signIn(target, PASSWORD);
        mockMvc.perform(get("/api/v1/branches").session(targetSession)).andExpect(status().isForbidden());

        // A Setup user may give any software role, Super Admin included
        update(target, body("Renamed", "SUPER_ADMIN", administratorId, versionOf(target)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.firstName").value("Meet"))
                .andExpect(jsonPath("$.data.lastName").value("Renamed"))
                .andExpect(jsonPath("$.data.setupAccess").value(true))
                .andExpect(jsonPath("$.data.roles", containsInAnyOrder("EMPLOYEE", "SUPER_ADMIN")));

        mockMvc.perform(get("/api/v1/branches").session(targetSession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/auth/me").session(targetSession))
                .andExpect(jsonPath("$.data.permissions", hasKey("setup.access")))
                .andExpect(jsonPath("$.data.displayName").value("Meet Renamed"));
    }

    @Test
    void shouldLetUsersEditTheirOwnDetails_butNotTheirRoles() throws Exception {
        long version = versionOf(setupUser);
        update(setupUser, body("Myself", "HR", administratorId, version))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.displayName").value("Meet Myself"));

        update(setupUser, body("Myself", "MANAGEMENT", administratorId, version + 1))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message").value("You can't change your own roles."));
        update(setupUser, body("Myself", "HR", standardUserId, version + 1))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.errorCode").value("ROLE_CHANGE_NOT_ALLOWED"));
    }

    @Test
    void shouldRejectAStaleVersion() throws Exception {
        User target = createUserWithRoles(PASSWORD, "EMPLOYEE");
        long version = versionOf(target);
        update(target, body("First", "MANAGER", standardUserId, version)).andExpect(status().isOk());

        update(target, body("Second", "HR", standardUserId, version))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("CONCURRENT_MODIFICATION"));
    }

    // ------------------------------------------------------------------ status actions

    @Test
    void shouldDeactivateAnotherAccount_signingItOutRightAway_butNeverYourself() throws Exception {
        User target = createUserWithRoles(PASSWORD, "EMPLOYEE");
        MockHttpSession targetSession = signIn(target, PASSWORD);

        send(setup, post("/api/v1/users/" + setupUser.getId() + "/deactivate"), "")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message").value("You can't deactivate your own account."));

        send(setup, post("/api/v1/users/" + target.getId() + "/deactivate"), "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("INACTIVE"));
        mockMvc.perform(get("/api/v1/auth/me").session(targetSession)).andExpect(status().isUnauthorized());
        send(setup, post("/api/v1/users/" + target.getId() + "/password-email"), "")
                .andExpect(status().isUnprocessableContent());

        send(setup, post("/api/v1/users/" + target.getId() + "/activate"), "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(true));
    }

    @Test
    void shouldUnlockALockedAccount() throws Exception {
        User target = createUserWithRoles(PASSWORD, "EMPLOYEE");
        target.setFailedAttempts(5);
        target.setLockedUntil(Instant.now().plus(10, ChronoUnit.MINUTES));
        userRepository.save(target);
        mockMvc.perform(get("/api/v1/users?status=LOCKED&search=" + target.getUsername()).session(setup))
                .andExpect(jsonPath("$.data[0].status").value("LOCKED"));

        send(setup, post("/api/v1/users/" + target.getId() + "/unlock"), "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.locked").value(false));
        signIn(target, PASSWORD);
    }

    @Test
    void shouldResendTheInvitation_toAnAccountThatNeverChoseAPassword() throws Exception {
        User target = createUserWithRoles(PASSWORD, "EMPLOYEE");

        send(setup, post("/api/v1/users/" + target.getId() + "/password-email"), "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.kind").value("INVITATION"))
                .andExpect(jsonPath("$.message").value("Invitation sent"));

        MimeMessage email = captureSentEmailTo(target.getEmail());
        assertThat(email.getSubject()).isEqualTo("Welcome to HRMS – set your password");
        assertThat(tokenFrom(email)).isNotBlank();
    }

    @Test
    void shouldSendAResetLink_toAnAccountThatHasSignedInBefore() throws Exception {
        User target = createUserWithRoles(PASSWORD, "EMPLOYEE");
        signIn(target, PASSWORD);

        send(setup, post("/api/v1/users/" + target.getId() + "/password-email"), "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.kind").value("RESET"))
                .andExpect(jsonPath("$.data.email").value(target.getEmail()));

        assertThat(captureSentEmailTo(target.getEmail()).getSubject()).isEqualTo("Reset your HRMS password");
    }

    // ------------------------------------------------------------------ delete (hard)

    @Test
    void shouldDeleteAnAccountForGood_signingItOut_butKeepItsSignInLogs() throws Exception {
        User target = createUserWithRoles(PASSWORD, "EMPLOYEE", "MANAGER");
        MockHttpSession targetSession = signIn(target, PASSWORD);
        send(setup, post("/api/v1/users/" + target.getId() + "/password-email"), "").andExpect(status().isOk());

        send(setup, delete("/api/v1/users/" + target.getId()), "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("User deleted"));

        mockMvc.perform(get("/api/v1/users/" + target.getId()).session(setup)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/auth/me").session(targetSession)).andExpect(status().isUnauthorized());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE id = ?", Long.class, target.getId())).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM user_roles WHERE user_id = ?", Long.class, target.getId()))
                .isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM password_reset_tokens WHERE user_id = ?", Long.class,
                target.getId())).isZero();
        // The sign-in is still in the log, now without an account
        mockMvc.perform(get("/api/v1/sign-in-logs?search=" + target.getUsername()).session(setup))
                .andExpect(jsonPath("$.data[0].username").value(target.getUsername()))
                .andExpect(jsonPath("$.data[0].userId").doesNotExist())
                .andExpect(jsonPath("$.data[0].outcome").value("SUCCESS"));
        // The username is free again
        send(setup, post("/api/v1/users"), body(target.getUsername(), "MANAGER", standardUserId, null))
                .andExpect(status().isCreated());
    }

    @Test
    void shouldNotLetUsersDeleteThemselves() throws Exception {
        send(setup, delete("/api/v1/users/" + setupUser.getId()), "")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message").value("You can't delete your own account."));
    }

    // ------------------------------------------------------------------ listing

    @Test
    void shouldFilterBySetupRoleAndStatus_andNeverExposeThePasswordHash() throws Exception {
        String name = unique();
        send(setup, post("/api/v1/users"), body(name, "MANAGER", administratorId, null)).andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/users?setupRoleId=" + administratorId + "&status=INVITED&search=" + name)
                        .session(setup))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].setupAccess").value(true))
                .andExpect(jsonPath("$.data[*].passwordHash").doesNotExist());
        mockMvc.perform(get("/api/v1/users?setupRoleId=" + standardUserId + "&search=" + name).session(setup))
                .andExpect(jsonPath("$.data.length()").value(0));
        mockMvc.perform(get("/api/v1/users?status=ACTIVE&search=" + setupUser.getUsername()).session(setup))
                .andExpect(jsonPath("$.data[*].id", hasItem(setupUser.getId().intValue())));
    }

    @Test
    void shouldReject400_forAnUnknownSortField() throws Exception {
        mockMvc.perform(get("/api/v1/users?sort=passwordHashX,asc").session(setup))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_PARAMETER"));
    }

    // ------------------------------------------------------------------ helpers

    private static String unique() {
        return "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
    }

    /** A full request body: first name "Meet", last name = {@code name}, username = name, email = name@example.com. */
    private static String body(String name, String role, long setupRoleId, Long version) {
        return """
                {"firstName":"Meet","lastName":"%s","email":"%s@example.com","username":"%s",
                 "phone":"+91 98765 43210","setupRoleId":%d,"roles":["%s"],"version":%s}"""
                .formatted(name, name.toLowerCase(), name, setupRoleId, role, version);
    }

    private long versionOf(User user) throws Exception {
        String json = mockMvc.perform(get("/api/v1/users/" + user.getId()).session(setup))
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.data.version")).longValue();
    }

    /** Keeps the target's username/email so only the name, roles and Setup role change. */
    private ResultActions update(User target, String json) throws Exception {
        String keepLogin = json
                .replaceFirst("\"username\":\"[^\"]+\"", "\"username\":\"" + target.getUsername() + "\"")
                .replaceFirst("\"email\":\"[^\"]+\"", "\"email\":\"" + target.getEmail() + "\"");
        return send(setup, put("/api/v1/users/" + target.getId()), keepLogin);
    }

    private ResultActions send(MockHttpSession session, MockHttpServletRequestBuilder request, String json)
            throws Exception {
        return mockMvc.perform(request.session(session).with(xsrf()).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    /**
     * The email sent to {@code address}. Emails go out asynchronously, so one from an earlier test can
     * still arrive during this one – pick ours by recipient instead of taking "the" email.
     */
    private MimeMessage captureSentEmailTo(String address) throws Exception {
        long deadline = System.currentTimeMillis() + MAIL_WAIT_MS;
        while (System.currentTimeMillis() < deadline) {
            for (Invocation call : Mockito.mockingDetails(mailSender).getInvocations()) {
                if ("send".equals(call.getMethod().getName()) && call.getArguments().length == 1
                        && call.getArgument(0) instanceof MimeMessage message && sentTo(message, address)) {
                    return message;
                }
            }
            Thread.sleep(50);
        }
        throw new AssertionError("No email was sent to " + address);
    }

    /** The bodies of the first {@code count} emails sent to {@code address} (waits for them). */
    private List<String> emailsSentTo(String address, int count) throws Exception {
        long deadline = System.currentTimeMillis() + MAIL_WAIT_MS;
        List<String> bodies = new java.util.ArrayList<>();
        while (System.currentTimeMillis() < deadline) {
            bodies.clear();
            for (Invocation call : Mockito.mockingDetails(mailSender).getInvocations()) {
                if ("send".equals(call.getMethod().getName()) && call.getArguments().length == 1
                        && call.getArgument(0) instanceof MimeMessage message && sentTo(message, address)) {
                    bodies.add(message.getContent().toString());
                }
            }
            if (bodies.size() >= count) {
                return bodies;
            }
            Thread.sleep(50);
        }
        throw new AssertionError("Expected " + count + " emails to " + address + ", got " + bodies.size());
    }

    private static boolean sentTo(MimeMessage message, String address) throws Exception {
        Address[] recipients = message.getAllRecipients();
        return recipients != null && Arrays.stream(recipients).anyMatch(r -> r.toString().equalsIgnoreCase(address));
    }

    private static String tokenFrom(MimeMessage email) throws Exception {
        Matcher matcher = TOKEN_IN_LINK.matcher(email.getContent().toString());
        assertThat(matcher.find()).as("email contains a set-password link").isTrue();
        return matcher.group(1);
    }
}
