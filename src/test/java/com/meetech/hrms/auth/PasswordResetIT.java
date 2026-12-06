package com.meetech.hrms.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static com.meetech.hrms.support.Xsrf.xsrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import jakarta.mail.Message;
import jakarta.mail.internet.MimeMessage;

import com.meetech.hrms.AbstractIntegrationTest;
import com.meetech.hrms.auth.entity.User;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

class PasswordResetIT extends AbstractIntegrationTest {

    private static final String PASSWORD = "Correct#Pass1";
    private static final String NEW_PASSWORD = "Reset#NewPass2";
    private static final String GENERIC_MESSAGE =
            "If an account exists for these details, we've emailed a reset link. It expires in 30 minutes.";
    private static final Pattern TOKEN_IN_LINK = Pattern.compile("reset-password\\?token=([A-Za-z0-9_-]+)");
    private static final long MAIL_WAIT_MS = 5000;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldEmailLink_andLetUserSetNewPassword() throws Exception {
        User user = createUser(PASSWORD, false);

        forgot(user.getUsername()).andExpect(status().isOk()).andExpect(jsonPath("$.message").value(GENERIC_MESSAGE));
        MimeMessage email = captureSentEmail();
        assertThat(email.getRecipients(Message.RecipientType.TO)[0].toString()).isEqualTo(user.getEmail());
        assertThat(email.getSubject()).isEqualTo("Reset your HRMS password");
        String token = tokenFrom(email);

        reset(token, NEW_PASSWORD).andExpect(status().isOk());

        login(user.getUsername(), NEW_PASSWORD).andExpect(status().isOk());
        login(user.getUsername(), PASSWORD).andExpect(status().isUnauthorized());
    }

    @Test
    void shouldGiveSameAnswer_andSendNothing_whenAccountIsUnknown() throws Exception {
        forgot("nobody-here@example.com")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(GENERIC_MESSAGE));

        verify(mailSender, after(1000).never()).send(any(MimeMessage.class));
    }

    @Test
    void shouldStoreOnlyAHashOfTheToken() throws Exception {
        User user = createUser(PASSWORD, false);
        forgot(user.getUsername()).andExpect(status().isOk());
        String token = tokenFrom(captureSentEmail());

        String stored = jdbcTemplate.queryForObject(
                "SELECT token_hash FROM password_reset_tokens WHERE user_id = ?", String.class, user.getId());

        assertThat(stored).isNotEqualTo(token).hasSize(64).matches("[0-9a-f]+");
    }

    @Test
    void shouldRejectToken_whenUsedTwice() throws Exception {
        User user = createUser(PASSWORD, false);
        forgot(user.getUsername()).andExpect(status().isOk());
        String token = tokenFrom(captureSentEmail());
        reset(token, NEW_PASSWORD).andExpect(status().isOk());

        reset(token, "Another#Pass3")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.errorCode").value("INVALID_RESET_TOKEN"));
    }

    @Test
    void shouldRejectToken_after30Minutes() throws Exception {
        User user = createUser(PASSWORD, false);
        forgot(user.getUsername()).andExpect(status().isOk());
        String token = tokenFrom(captureSentEmail());

        clock.advance(Duration.ofMinutes(30));

        reset(token, NEW_PASSWORD)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.errorCode").value("INVALID_RESET_TOKEN"));
    }

    @Test
    void shouldKeepTokenUsable_whenNewPasswordIsRejected() throws Exception {
        User user = createUser(PASSWORD, false);
        forgot(user.getUsername()).andExpect(status().isOk());
        String token = tokenFrom(captureSentEmail());

        reset(token, "weak").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.newPassword").isNotEmpty());

        reset(token, NEW_PASSWORD).andExpect(status().isOk());
    }

    @Test
    void shouldInvalidateOlderLink_whenANewOneIsRequested() throws Exception {
        User user = createUser(PASSWORD, false);
        forgot(user.getUsername()).andExpect(status().isOk());
        String firstToken = tokenFrom(captureSentEmail());

        clock.advance(Duration.ofMinutes(2));   // past the 1-minute resend cooldown
        forgot(user.getUsername()).andExpect(status().isOk());

        reset(firstToken, NEW_PASSWORD).andExpect(jsonPath("$.errorCode").value("INVALID_RESET_TOKEN"));
    }

    @Test
    void shouldUnlockLockedAccount_whenPasswordIsReset() throws Exception {
        User user = createUser(PASSWORD, false);
        for (int attempt = 0; attempt < 5; attempt++) {
            login(user.getUsername(), "Wrong#Pass1");
        }
        login(user.getUsername(), PASSWORD).andExpect(jsonPath("$.errorCode").value("ACCOUNT_LOCKED"));

        forgot(user.getUsername()).andExpect(status().isOk());
        reset(tokenFrom(captureSentEmail()), NEW_PASSWORD).andExpect(status().isOk());

        login(user.getUsername(), NEW_PASSWORD).andExpect(status().isOk());
    }

    /** An email may belong to several accounts, so it doesn't identify one: nothing is sent. */
    @Test
    void shouldSendNothing_forAnEmailInsteadOfAUsername() throws Exception {
        User user = createUser(PASSWORD, false);

        forgot(user.getEmail()).andExpect(status().isOk()).andExpect(jsonPath("$.message").value(GENERIC_MESSAGE));

        verify(mailSender, after(1000).never()).send(any(MimeMessage.class));
    }

    // ------------------------------------------------------------------ helpers

    private MimeMessage captureSentEmail() {
        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender, timeout(MAIL_WAIT_MS)).send(captor.capture());
        return captor.getValue();
    }

    private static String tokenFrom(MimeMessage email) throws Exception {
        Matcher matcher = TOKEN_IN_LINK.matcher(email.getContent().toString());
        assertThat(matcher.find()).as("email contains a reset link").isTrue();
        return matcher.group(1);
    }

    private ResultActions forgot(String username) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/forgot-password").with(xsrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"username\":\"" + username + "\"}"));
    }

    private ResultActions reset(String token, String newPassword) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/reset-password").with(xsrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"" + token + "\",\"newPassword\":\"" + newPassword + "\"}"));
    }

    private ResultActions login(String username, String password) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/login").with(xsrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"));
    }
}
