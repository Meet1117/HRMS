# Starting HRMS Development with Claude Code

## 1. One-time setup (5 minutes)

1. Install the prerequisites: **JDK 21**, **Docker Desktop**, **Git**, **VS Code** + the Claude Code extension.
2. Create the project folder and put the documents in it:
```
hrms/
├── CLAUDE.md                              ← put it in the project root (Claude Code reads it automatically)
└── docs/
    ├── HRMS_Development_Plan.md
    ├── HRMS_Coding_Standards.md
    └── HRMS_UI_UX_Design_System.md
```
3. Open `hrms/` in VS Code and start Claude Code.
4. In `CLAUDE.md`, replace `com.company.hrms` with your real package name (for example `com.yourcompany.hrms`) if you want a different one.

---

## 2. First prompt: Step 0 (copy and paste)

```
Read CLAUDE.md and docs/HRMS_Development_Plan.md (sections 5, 6, 7, 9 – Step 0),
docs/HRMS_Coding_Standards.md and docs/HRMS_UI_UX_Design_System.md (sections 2–9, 13, 16, 23).

We are starting Step 0 – Project Setup. First give me a short plan, wait for my OK, then build:

Backend
1. Spring Boot project (Java 21, Maven wrapper, latest stable Spring Boot) with: Web, Security,
   Data JPA, Validation, PostgreSQL, Flyway, Lombok, MapStruct, Mail, Thymeleaf, Actuator, springdoc-openapi,
   and test deps JUnit 5, Mockito, Testcontainers.
2. Package structure as in CLAUDE.md (empty module packages are fine).
3. application.yml + application-dev.yml + application-prod.yml, secrets from env vars, .env.example.
4. docker-compose.yml with PostgreSQL (and a Dockerfile for the app).
5. Flyway V001 baseline migration (can be a minimal table, e.g. app_settings).
6. common/: BaseEntity (audit columns, version, soft delete, JPA auditing), ApiResponse,
   ErrorCode enum, HrmsException hierarchy, GlobalExceptionHandler with traceId (MDC),
   Clock bean, AppConstants (IST zone).
7. Temporary SecurityConfig that permits static files and /actuator/health (real login comes in Step 1).
8. A health test + one Testcontainers integration test proving Flyway runs.

Frontend
9. static/css: tokens.css, theme.css, base.css, layout.css, components.css, animations.css,
   utilities.css, app.css – exactly as in the design system.
10. static/js/core: api.js, layout.js (sidebar + header with mock user/menu), ui.js (toast, confirm,
    skeleton, badge), format.js.
11. login.html (UI only) and dashboard.html using the app shell, with a demo of toasts and badges.

DevOps
12. .gitignore, README.md (setup/run instructions), GitHub Actions workflow running ./mvnw verify.

Ask me before adding any library not listed. At the end: run the tests, start the app,
and tell me exactly what to check in the browser.
```

---

## 3. Prompts for the next steps (use one at a time)

After each step: test it yourself, commit it, tick it in the **Progress** section of `CLAUDE.md`, then run `/clear` before starting the next step.

```
Step 1 – Read CLAUDE.md and docs (Plan §9 Step 1, Coding Standards §11 Security).
Build Login & User Accounts: users table (Flyway), BCrypt, session login with Spring Security,
CSRF for api.js, logout, account lock after 5 failed attempts, forgot/reset password by email
(hashed single-use token, 30 min expiry), change password, force change on first login.
Connect login.html. Plan first, then implement with tests.
```

```
Step 2 – Roles & Permissions: roles, permissions, role_permissions (with data scope),
user_roles; seed data via Flyway; @PreAuthorize permission codes; DataScope helper in common/security;
Super Admin screen to manage role permissions; layout.js menu driven by the user's permissions
(GET /api/v1/auth/me). Plan first.
```

```
Step 3 – Company Setup: company, branches, departments (parent/child), designations, grades,
employment types, shifts (incl. crosses_midnight, grace, full/half day minutes), weekly-off rules.
APIs + list/form screens using the standard table, drawer forms and toasts. Plan first.
```

```
Step 4 – Employee Master: employees + related tables (address, bank [encrypted],
statutory ids [encrypted, masked], education, experience, family, emergency contacts,
documents, job history with effective dates). Auto-create login + welcome email.
Excel bulk import (Apache POI) with row-wise errors. Employee list + tabbed form + profile view. Plan first.
```

Continue the same way for Steps 5–12 using the roadmap in `docs/HRMS_Development_Plan.md`.

---

## 4. Tips for working with Claude Code

- **Plan first.** Use Plan mode (Shift+Tab) for each step. Read the plan and correct it before any code is written.
- **Small steps.** If a step feels big, split it (for example, Step 4a backend, Step 4b screens, Step 4c Excel import).
- **Review every change.** Check the diff before accepting, especially security, Flyway migrations and calculations.
- **Commit often.** Ask: *"Commit this with a conventional commit message."*
- **Keep context clean.** Run `/clear` between steps. `CLAUDE.md` keeps the important memory.
- **Business rules come from you, not Claude.** Give it the real leave policy, shift timings and holiday list from HR before Steps 9 and 10.
- **When something breaks,** paste the exact error and say: *"Find the root cause, fix it, and add a test so it doesn't happen again."*
- **Keep the docs current.** When you decide a new rule, ask Claude Code to add it to `CLAUDE.md` or the relevant doc.
