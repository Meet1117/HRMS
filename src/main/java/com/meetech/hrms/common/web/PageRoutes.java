package com.meetech.hrms.common.web;

import java.util.Map;

/**
 * URLs of the server-rendered pages (clean URLs, no ".html"). Page controllers, security rules
 * and email links all use these, so a page URL is defined in exactly one place.
 * The frontend has its own copies in {@code js/core/auth.js} and {@code js/core/layout.js}.
 */
public final class PageRoutes {

    public static final String HOME = "/";
    public static final String LOGIN = "/login";
    public static final String FORGOT_PASSWORD = "/forgot-password";
    public static final String RESET_PASSWORD = "/reset-password";
    public static final String CHANGE_PASSWORD = "/change-password";
    public static final String DASHBOARD = "/dashboard";
    public static final String ROLES = "/settings/roles";

    /** Setup area (needs setup.access – checked by the APIs; pages show the no-access state). */
    public static final String SETUP = "/setup";
    public static final String SETUP_COMPANY = "/setup/company";
    public static final String SETUP_USERS = "/setup/users";
    public static final String SETUP_USER_NEW = "/setup/users/new";
    /** One user's edit page; {id} is the account id (digits only, so /setup/users/new isn't caught). */
    public static final String SETUP_USER_EDIT = "/setup/users/{id:\\d+}";
    public static final String SETUP_USER_LOGS = "/setup/user-logs";
    public static final String SETUP_ROLES = "/setup/roles";

    /** Employee master (Step 4). */
    public static final String EMPLOYEES = "/employees";
    public static final String EMPLOYEE_NEW = "/employees/new";
    public static final String EMPLOYEE_IMPORT = "/employees/import";
    /** One employee's page; {id} digits only so /employees/new and /employees/import aren't caught. */
    public static final String EMPLOYEE_VIEW = "/employees/{id:\\d+}";

    /** Config menu – one page per master (organization module). */
    public static final String CONFIG_BRANCHES = "/config/branches";
    public static final String CONFIG_DEPARTMENTS = "/config/departments";
    public static final String CONFIG_DESIGNATIONS = "/config/designations";
    public static final String CONFIG_GRADES = "/config/grades";
    public static final String CONFIG_EMPLOYMENT_TYPES = "/config/employment-types";
    public static final String CONFIG_SHIFTS = "/config/shifts";
    public static final String CONFIG_WEEKLY_OFFS = "/config/weekly-offs";

    /** Model attribute every page controller sets; the shared head renders it as "<title> | HRMS". */
    public static final String PAGE_TITLE = "pageTitle";

    /** Pages anyone may open. Every other page needs a signed-in user. */
    public static final String[] PUBLIC_PAGES = {HOME, LOGIN, FORGOT_PASSWORD, RESET_PASSWORD};

    /** Static assets served from {@code static/}. Always public. */
    public static final String[] STATIC_RESOURCES = {
        "/favicon.ico", "/css/**", "/js/**", "/lib/**", "/icons/**", "/images/**", "/fonts/**",
    };

    /**
     * Old static-page URLs → new URLs. Kept so bookmarks and links in emails sent before the move
     * (welcome invites stay valid for 72 h) keep working. See {@code LegacyPageRedirectController}.
     */
    public static final Map<String, String> LEGACY_PAGES = Map.of(
            "/index.html", HOME,
            "/login.html", LOGIN,
            "/forgot-password.html", FORGOT_PASSWORD,
            "/reset-password.html", RESET_PASSWORD,
            "/change-password.html", CHANGE_PASSWORD,
            "/dashboard.html", DASHBOARD,
            "/pages/settings/company-setup.html", CONFIG_BRANCHES,
            "/settings/company-setup", CONFIG_BRANCHES,        // Company Setup was split into the Config pages
            "/pages/settings/roles.html", ROLES);

    private PageRoutes() {
    }
}
