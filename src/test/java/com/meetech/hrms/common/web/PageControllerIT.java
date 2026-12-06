package com.meetech.hrms.common.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.meetech.hrms.AbstractIntegrationTest;
import com.meetech.hrms.auth.entity.User;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

/** Server-rendered pages: clean URLs, access rules, legacy redirects and static assets. */
class PageControllerIT extends AbstractIntegrationTest {

    private static final String PASSWORD = "Str0ng#Pass1";

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "/login           | Sign in           | /js/pages/auth/login.js",
        "/forgot-password | Forgot password   | /js/pages/auth/forgot-password.js",
        "/reset-password  | Reset password    | /js/pages/auth/reset-password.js",
    })
    void shouldRenderPublicPage_whenNotLoggedIn(String url, String title, String script) throws Exception {
        mockMvc.perform(get(url).accept(MediaType.TEXT_HTML))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("<title>" + title + " | HRMS</title>")))
                .andExpect(content().string(containsString("href=\"/css/app.css\"")))
                .andExpect(content().string(containsString("src=\"" + script + "\"")))
                .andExpect(content().string(containsString("Company HRMS")))      // authBrand fragment
                .andExpect(content().string(containsString("id=\"toast-stack\"")))
                .andExpect(content().string(not(containsString("th:"))))
                .andExpect(content().string(not(containsString(".html\""))));
    }

    @Test
    void shouldRenderWelcomeTexts_whenResetPageOpenedFromInvite() throws Exception {
        mockMvc.perform(get("/reset-password").param("welcome", "1").param("token", "abc").accept(MediaType.TEXT_HTML))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<title>Set your password | HRMS</title>")))
                .andExpect(content().string(containsString("Welcome! Set your password")))
                .andExpect(content().string(containsString(">Set password</button>")))
                .andExpect(content().string(not(containsString("Set a new password"))));
    }

    @Test
    void shouldRenderResetTexts_whenNotAnInvite() throws Exception {
        mockMvc.perform(get("/reset-password").param("token", "abc").accept(MediaType.TEXT_HTML))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Set a new password")))
                .andExpect(content().string(containsString(">Reset password</button>")))
                .andExpect(content().string(not(containsString("Welcome!"))));
    }

    @ParameterizedTest
    @CsvSource({"/dashboard", "/change-password", "/settings/roles", "/config/branches", "/config/weekly-offs", "/setup", "/setup/company", "/setup/users", "/setup/roles", "/setup/users/new", "/setup/users/7", "/setup/user-logs", "/employees", "/employees/new", "/employees/12", "/employees/import"})
    void shouldRedirectToLoginAndBack_whenAppPageOpenedWithoutSession(String url) throws Exception {
        mockMvc.perform(get(url).accept(MediaType.TEXT_HTML))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/login?redirect=" + url.replace("/", "%2F")));
    }

    @Test
    void shouldKeepQueryInRedirectBack_whenAppPageOpenedWithoutSession() throws Exception {
        mockMvc.perform(get("/config/shifts?search=night").accept(MediaType.TEXT_HTML))
                .andExpect(redirectedUrl("/login?redirect=%2Fconfig%2Fshifts%3Fsearch%3Dnight"));
    }

    @Test
    void shouldAnswerJson401_whenApiCalledWithoutSession() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me").accept(MediaType.TEXT_HTML, MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("UNAUTHENTICATED"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "/dashboard               | Dashboard                | /js/pages/dashboard/dashboard.js",
        "/config/branches         | Branches                 | /js/pages/config/config-page.js",
        "/config/employment-types | Employment Types         | /js/pages/config/config-page.js",
        "/config/weekly-offs      | Weekly Offs              | /js/pages/config/config-page.js",
        "/setup/company           | Company · Setup          | /js/pages/setup/company.js",
        "/setup/users             | Users · Setup            | /js/pages/setup/users.js",
        "/setup/roles             | Roles · Setup            | /js/pages/setup/roles.js",
        "/setup/users/new         | Add user · Setup         | /js/pages/setup/user-edit.js",
        "/setup/users/42          | Edit user · Setup        | /js/pages/setup/user-edit.js",
        "/setup/user-logs         | User Logs · Setup        | /js/pages/setup/user-logs.js",
        "/employees               | Employees                | /js/pages/employee/list.js",
        "/employees/new           | Add employee             | /js/pages/employee/add.js",
        "/employees/12            | Employee                 | /js/pages/employee/profile.js",
        "/employees/import        | Import employees         | /js/pages/employee/import.js",
        "/settings/roles          | Roles &amp; Permissions  | /js/pages/settings/roles.js",
        "/change-password         | Change password          | /js/pages/auth/change-password.js",
    })
    void shouldRenderAppPage_whenLoggedIn(String url, String title, String script) throws Exception {
        User user = createUser(PASSWORD, false);
        MockHttpSession session = signIn(user, PASSWORD);

        mockMvc.perform(get(url).session(session).accept(MediaType.TEXT_HTML))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<title>" + title + " | HRMS</title>")))
                // Sign-in pages load their own script; app pages name it on <main> and load app.js (router)
                .andExpect(content().string(containsString(script.contains("/auth/")
                        ? "src=\"" + script + "\"" : "data-page-module=\"" + script + "\"")))
                .andExpect(content().string(not(containsString("th:"))));
    }

    @Test
    void shouldRenderAppShellPlaceholders_onAppPages() throws Exception {
        User user = createUser(PASSWORD, false);
        MockHttpSession session = signIn(user, PASSWORD);

        mockMvc.perform(get("/config/departments").session(session).accept(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("id=\"app-sidebar\"")))
                .andExpect(content().string(containsString("id=\"app-header\"")))
                .andExpect(content().string(containsString("id=\"page-content\"")))
                .andExpect(content().string(containsString("href=\"/css/tables.css\"")))
                .andExpect(content().string(containsString("href=\"/dashboard\">Home</a>")))
                .andExpect(content().string(containsString("data-config-page=\"departments\"")))
                .andExpect(content().string(containsString("src=\"/js/core/app.js\"")))
                .andExpect(content().string(containsString("data-nav=\"config-departments\"")))
                .andExpect(content().string(containsString("<h1 class=\"app-page-header__title\">Departments</h1>")));
    }

    @Test
    void shouldRedirectToChangePassword_whenPasswordChangeIsPending() throws Exception {
        User user = createUser(PASSWORD, true);
        MockHttpSession session = signIn(user, PASSWORD);

        mockMvc.perform(get("/dashboard").session(session).accept(MediaType.TEXT_HTML))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/change-password?redirect=%2Fdashboard"));
        mockMvc.perform(get("/change-password").session(session).accept(MediaType.TEXT_HTML))
                .andExpect(status().isOk());
    }

    @Test
    void shouldOpenTheFirstSetupPage_forSetup() throws Exception {
        MockHttpSession session = signIn(createUser(PASSWORD, false), PASSWORD);

        mockMvc.perform(get("/setup").session(session).accept(MediaType.TEXT_HTML))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/setup/company"));
        mockMvc.perform(get("/setup/company").session(session).accept(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("<body class=\"app app--setup\">")));
    }

    @Test
    void shouldRedirectRootToDashboard() throws Exception {
        mockMvc.perform(get("/").accept(MediaType.TEXT_HTML))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/dashboard"));
    }

    @ParameterizedTest
    @CsvSource({
        "/login.html,                          /login",
        "/index.html,                          /",
        "/dashboard.html,                      /dashboard",
        "/pages/settings/roles.html,           /settings/roles",
        "/pages/settings/company-setup.html,   /config/branches",
        "/settings/company-setup,              /config/branches",
    })
    void shouldPermanentlyRedirectLegacyHtmlUrl(String oldUrl, String newUrl) throws Exception {
        mockMvc.perform(get(oldUrl).accept(MediaType.TEXT_HTML))
                .andExpect(status().isMovedPermanently())
                .andExpect(redirectedUrl(newUrl));
    }

    /** Invite/reset emails sent before the move link to /reset-password.html?…&token=… */
    @Test
    void shouldKeepTokenInLegacyResetLinkRedirect() throws Exception {
        mockMvc.perform(get("/reset-password.html?welcome=1&token=abc_123").accept(MediaType.TEXT_HTML))
                .andExpect(status().isMovedPermanently())
                .andExpect(redirectedUrl("/reset-password?welcome=1&token=abc_123"));
    }

    @ParameterizedTest
    @CsvSource({"/css/app.css", "/js/core/api.js", "/icons/tabler-sprite.svg", "/lib/bootstrap-5.3.9/js/bootstrap.bundle.min.js"})
    void shouldServeStaticAsset_whenNotLoggedIn(String url) throws Exception {
        mockMvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(header().exists("Content-Type"));
    }
}
