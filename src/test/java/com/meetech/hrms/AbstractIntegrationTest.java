package com.meetech.hrms;

import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.UUID;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;

import com.meetech.hrms.auth.entity.SetupRole;
import com.meetech.hrms.auth.entity.User;
import com.meetech.hrms.auth.entity.UserRole;
import com.meetech.hrms.auth.repository.RoleRepository;
import com.meetech.hrms.auth.repository.SetupRoleRepository;
import com.meetech.hrms.auth.repository.UserRoleRepository;
import com.meetech.hrms.auth.repository.UserRepository;
import com.meetech.hrms.support.MutableClock;
import com.meetech.hrms.support.Xsrf;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.TestSecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

/**
 * Base for integration tests: full Spring context + MockMvc + Testcontainers PostgreSQL.
 * All subclasses share one cached context, so the database container starts only once.
 *
 * <p>Time is controlled by {@link MutableClock} (reset to "now" before each test) and email is a
 * mock – no real mail leaves the tests. Only the HTTP session carries a login between requests,
 * like in a real browser (see {@link TestSupportConfiguration}).
 */
// A fixed, test-only AES key (32 bytes "0123456789abcdef0123456789abcdef") – never used outside tests
// The admin email is the one sign-in email accepted (for the built-in Super Admin – see AuthService.findAccount);
// no initial password, so no admin is bootstrapped in tests.
@SpringBootTest(properties = {
        "hrms.encryption-key=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "hrms.bootstrap.admin-email=" + AbstractIntegrationTest.ADMIN_EMAIL})
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, AbstractIntegrationTest.TestSupportConfiguration.class})
public abstract class AbstractIntegrationTest {

    /** HRMS_ADMIN_EMAIL in tests. */
    protected static final String ADMIN_EMAIL = "first.admin@hrms.test";

    @MockitoBean
    protected JavaMailSender mailSender;

    @Autowired
    protected MutableClock clock;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    @Autowired
    protected RoleRepository roleRepository;

    @Autowired
    protected SetupRoleRepository setupRoleRepository;

    @Autowired
    protected UserRoleRepository userRoleRepository;

    @Autowired
    protected MockMvc mockMvc;

    @BeforeEach
    void resetClockMailAndSecurityContext() {
        TestSecurityContextHolder.clearContext();
        clock.setToSystemNow();
        when(mailSender.createMimeMessage()).thenAnswer(invocation -> new MimeMessage((Session) null));
    }

    /** Creates an active user (Setup role: Standard User) with a unique username/email; returns it as saved. */
    protected User createUser(String password, boolean mustChangePassword) {
        return createUser(password, mustChangePassword, SetupRole.STANDARD_USER);
    }

    protected User createUser(String password, boolean mustChangePassword, String setupRoleCode) {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User user = new User("u" + suffix, "user." + suffix + "@example.com", "Test User " + suffix,
                passwordEncoder.encode(password));
        user.setMustChangePassword(mustChangePassword);
        user.setSetupRoleId(setupRoleRepository.findByCode(setupRoleCode).orElseThrow().getId());
        return userRepository.save(user);
    }

    /** Creates an active user with the Administrator Setup role (every page + Setup) and the given software roles. */
    protected User createSetupAdmin(String password, String... roleCodes) {
        User user = createUser(password, false, SetupRole.ADMINISTRATOR);
        for (String code : roleCodes) {
            userRoleRepository.save(new UserRole(user, roleRepository.findByCode(code).orElseThrow()));
        }
        return user;
    }

    /** Creates an active user (password already changed) holding the given roles. */
    protected User createUserWithRoles(String password, String... roleCodes) {
        User user = createUser(password, false);
        for (String code : roleCodes) {
            userRoleRepository.save(new UserRole(user, roleRepository.findByCode(code).orElseThrow()));
        }
        return user;
    }

    /** Signs in through the real login endpoint and returns the session (like a browser cookie). */
    protected MockHttpSession signIn(User user, String password) throws Exception {
        return (MockHttpSession) mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/login").with(Xsrf.xsrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + user.getUsername() + "\",\"password\":\"" + password + "\"}"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andReturn().getRequest().getSession(false);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class TestSupportConfiguration {

        @Bean
        @Primary
        MutableClock mutableClock() {
            return new MutableClock(Instant.now());
        }

        /**
         * Spring Security's test support keeps whatever a request put in the SecurityContext (our
         * login does) and copies it into the next MockMvc request. Clearing it after every request
         * means a test is logged in only if it sends the session – exactly like a browser.
         */
        @Bean
        MockMvcBuilderCustomizer clearTestSecurityContextAfterEachRequest() {
            return builder -> builder.alwaysDo(result -> TestSecurityContextHolder.clearContext());
        }
    }
}
