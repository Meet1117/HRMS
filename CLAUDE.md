# CLAUDE.md – HRMS Project

This file is read automatically by Claude Code at the start of every session.
Keep it short and up to date. Detailed rules live in the three `HRMS_*.md` docs in the project root.

## Project
In-house **HRMS** (Human Resource Management System) for **one company in India** (~200 employees, 1 branch now, more planned, **Day + Night shifts**). Not SaaS / not multi-tenant.
Built by a **single developer**, step by step: base first, then modules.

Roles (permission levels): **Management → HR → Manager → Employee** (+ Super Admin). Everyone is an employee first; roles add permissions. Approvals follow the **reporting manager**, not the role.

## Tech Stack
- **Backend:** Java 21, Spring Boot (latest stable), Maven, Spring Security (session login, HttpOnly cookie, CSRF ON), Spring Data JPA, Flyway, Bean Validation, MapStruct, Lombok, Apache POI, Spring Mail + Thymeleaf (emails), springdoc-openapi
- **Frontend:** Plain **HTML + CSS + Vanilla JS (ES modules)**, multi-page. Pages are **Thymeleaf templates** (`templates/`) rendered by Spring MVC `@Controller`s at clean URLs (no `.html`); assets in `static/`. Bootstrap 5.3 (themed via CSS variables), Tabler Icons, Inter font, Tabulator, Chart.js, Flatpickr, Tom Select, FullCalendar. **No React/Angular/jQuery.**
- **Database:** PostgreSQL (schema only via Flyway)
- **Tests:** JUnit 5, Mockito, Testcontainers (PostgreSQL – never H2)
- **DevOps:** Docker + Docker Compose, GitHub Actions, Nginx

## Reference Documents (read the relevant section before working on a task)
- `HRMS_Development_Plan.md` – modules, how they work, roadmap (Steps 0–12), DB tables
- `HRMS_Coding_Standards.md` – coding rules (MANDATORY)
- `HRMS_UI_UX_Design_System.md` – design tokens, components, layouts, animations (MANDATORY for UI)

## Commands
```bash
cp .env.example .env            # once; fill in DB values (dev profile reads .env)
docker compose up -d db mailpit  # PostgreSQL + Mailpit (dev emails at http://localhost:8025)
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
./mvnw test                      # unit + integration tests
./mvnw clean verify              # full build (CI)
```

## Project Structure (package-by-module, modular monolith)
```
src/main/java/com/meetech/hrms/
  common/   config, entity(BaseEntity), exception, security, web(ApiResponse, TraceIdFilter), setting,
            audit, notification, approval, file, util
  auth/  organization/  employee/  holiday/  attendance/  leave/  announcement/  policy/  dashboard/  report/
    └── each module: controller/ service/ repository/ entity/ dto/ mapper/
src/main/resources/
  db/migration/        Flyway V001__*.sql
  templates/           fragments/layout.html (shared head, auth brand, sidebar/header placeholders, toast stack)
                       auth/ dashboard/ config/ settings/ … page templates;  email/ Thymeleaf email templates
  static/              css/ (tokens, theme, base, layout, components, tables, animations, utilities)
                       js/core/ (api, auth, layout, ui, table, form, notifications, format)
                       js/pages/<module>/   icons/   lib/   images/
```

## Non-Negotiable Rules
**Backend**
- Controllers thin; logic in services; never return/accept JPA entities – use DTOs (MapStruct).
- Every endpoint: `@PreAuthorize("hasAuthority('<module>.<action>')")` + `@Valid` on request bodies. Data scope (SELF/TEAM/DEPARTMENT/BRANCH/ALL) checked in service; out-of-scope record → 404.
  Permission codes live in Flyway (`V004__seed_roles_and_permissions.sql`; new codes = new migration). Use `DataScopeService` (`scopeFor` / `checkAccess`) in services; Super Admin has every permission automatically.
- Logged-in user's id comes from the security context, never from the request.
- Constructor injection only (`@RequiredArgsConstructor`). No `@Data` on entities. `EnumType.STRING`. All relations `LAZY`.
- `ddl-auto=validate`, `open-in-view=false`. **Never edit an applied Flyway migration** – add a new one.
- Every table: `id, created_at, created_by, updated_at, updated_by, version, is_deleted`. Soft delete only.
  *Exception (agreed 06-Dec-2026):* Setup → Users → **Delete user** hard-deletes the account (+ its roles, password links, password history); `sign_in_logs` keep it via `user_id → NULL` + username snapshot.
- Money: `BigDecimal` / `NUMERIC(12,2)`. Never double/float.
- Dates: `java.time` only; timestamps `TIMESTAMPTZ` (UTC), display IST (`Asia/Kolkata`); inject `Clock`. Financial year Apr–Mar.
- **Night shift:** attendance date = shift **start** date (logic in one place: `organization.service.ShiftTimeResolver`).
  Weekly offs: `WeeklyOffRuleService.isWeeklyOff(branch, shift, date)` – a shift's own rules replace the branch's.
- Sensitive data (bank, Aadhaar, PAN) encrypted at rest, masked in responses, never logged.
- Standard API response `{ success, data, message }` / error `{ success:false, errorCode, message, fieldErrors, traceId }` via one `GlobalExceptionHandler`. Base path `/api/v1`.
- SLF4J logging with placeholders; no `System.out`, no empty catch.

**Frontend**
- New page = template in `templates/<area>/` + a thin `@Controller` (`<Name>PageController` in the module's `controller/` package) that sets `pageTitle` and returns the view; URL constant in `common.web.PageRoutes` (+ `PUBLIC_PAGES` if no sign-in needed). Data still comes from the REST API via JS; page controllers hold no logic. Link assets with `th:href="@{…}"`/`th:src="@{…}"` and include `fragments/layout` pieces.
- App pages need a session (server redirects to `/login?redirect=…`); permission checks stay in the APIs (pages show the no-access state).
- Sidebar + header rendered once by `js/core/layout.js`; pages only fill `<main id="page-content">`.
- **Soft navigation (SPA feel):** app templates load only `js/core/app.js` and declare the page on `<main id="page-content" th:data-page-module="@{/js/pages/…}" th:data-nav="<sidebar id>">`. The page module **exports `mount({ user, main })`** (no top-level start-up code – it runs on every visit). `js/core/router.js` swaps `<main>` without reloading (same shell only; Setup ↔ software, sign-in pages, errors → full load). Anything set up outside `<main>` (window/document listeners, timers) uses `pageSignal()` / `onLeave()` from `js/core/page.js`; unsaved changes → `guardLeave()`. Links opt out with `data-no-router`.
- All API calls through `js/core/api.js` (CSRF, errors, 401 redirect). No direct `fetch` in pages.
- **Never `innerHTML` with server/user data** – use `textContent` or escape.
- Only design tokens from `css/tokens.css` (no hard-coded colors/px outside the scale). 4px spacing grid.
- Use shared components: `ui.toast`, `ui.confirm`, `ui.drawer`, badge, skeleton, empty state, `table.js` (Tabulator, link `css/tables.css`), `form.js` (`buildField`/`fillForm`/`readForm`).
- Animate only `transform`/`opacity`, 150–300 ms; respect `prefers-reduced-motion`.
- Dates `DD-MMM-YYYY`, money `₹1,25,000.00` (`en-IN`). Mobile-ready at 360 px.

**Testing & Git**
- Unit tests required for calculation logic (attendance, leave, later payroll). Every bug fix gets a test.
- Conventional commits: `feat(leave): ...`, `fix(attendance): ...`, `db(employee): ...`.
- Never commit secrets; config secrets via env vars (`.env.example` lists names only).

## How to Work With Me (Claude Code)
1. Work on **one roadmap step at a time**. Plan first, show the plan, then implement.
2. Before adding any new library/dependency – ask me.
3. After each step: run tests, run the app, summarize what changed and what I should test manually.
4. Don't invent business rules (leave/attendance/payroll). If unclear – ask.
5. Keep this file's **Progress** section updated.

## Progress
- [x] Step 0 – Project setup (Spring Boot, Docker PostgreSQL, Flyway, BaseEntity, error handling, frontend shell & tokens, CI)
- [x] Step 1 – Login & user accounts
- [x] Step 2 – Roles & permissions (with data scope)
- [x] Step 3 – Company setup / master data (branches, departments, designations, grades, shifts, weekly-offs)
- [x] Refactor (05-Dec-2026) – pages moved to Thymeleaf templates + `*PageController`s at clean URLs (no `.html`); module packages kept
- [x] Setup & Config (inserted before Step 4 finishes) – two role layers: software roles (actions + scope) and one Setup role per account (Setup access + page ceiling)
  - [x] Phase A – Config menu: 7 separate pages `/config/*` (one template), per-page permissions `<master>.view/.manage` (V008; `organization.*` → `company.*`), `/{master}/options` for drop-downs
  - [x] Phase B – Setup roles + page ceiling (V009: `app_pages`, `setup_roles`, `setup_role_pages`, `users.setup_role_id`; logic in `PermissionService.applyCeiling`), `setup.access` authority, Setup shell (`initSetupLayout`, `/setup/*`) + Company page; `user.*` / `company.*` retired → `setup.access`
  - [x] Phase C – Setup → Users (`/setup/users`, `/api/v1/users`, `SetupUserService`): create (invite email) / edit / (de)activate / unlock / resend invite; first + last name, phone (V010); one Setup role + software roles; guards: own roles, self-deactivate, last Super Admin, last Setup-access account
  - [x] Phase D – Setup → Roles (`/setup/roles`, `/api/v1/setup-roles`, `SetupRoleService`): create / edit (name, "Can open Setup", page checklist) / delete unused custom roles; Administrator locked, built-ins undeletable; guards: own role's Setup access, last Setup-access account
  - [x] Phase E – Employee "Assign User" (`assignedUsername` on create/edit → `UserAccountService.assignToEmployee`; no auto-login; exit → account deactivated; Setup → Users shows the employee via `common.util.EmployeeLookup`)
  - [x] Shared emails (06-Dec-2026, V013): email no longer unique – one person may hold several accounts; sign-in and "Forgot password" by **username only** (one exception: `HRMS_ADMIN_EMAIL` also signs in the built-in `admin` while it is Super Admin with that email – `AuthService.findAccount`); every mail names its username
  - [x] Users page rework (06-Dec-2026): row click → own page `/setup/users/{id}` (+ `/new`): edit, password email (invite or reset), unlock, (de)activate, hard delete; **User Logs** `/setup/user-logs` – every sign-in attempt (V011 `sign_in_logs`, recorded in `AuthService.authenticate`)
- [x] Step 4 – Employee master (06-Dec-2026): list `/employees` (filters, account column), Add `/employees/new`, employee page `/employees/{id}` (tabs, per-section save, job change, **Exit / Re-join ↔ user account**), Excel export + import (`/employees/import`: template, check, all-or-nothing, new only, managers by code; Apache POI). V012: full record (preferred name, 2 addresses, terms, HR manager, emergency, background, HR notes) + hidden columns for later modules (payroll, leave, attendance devices, onboarding, appraisal, documents)
- [ ] Step 5 – Audit log & notifications (bell + email)
- [ ] Step 6 – My Profile, Directory, Org Chart
- [ ] Step 7 – Approval workflow engine
- [ ] Step 8 – Holiday management
- [ ] Step 9 – Attendance (manual + Excel upload, night shift, regularization, month lock)
- [ ] Step 10 – Leave management
- [ ] Step 11 – Announcements & policies
- [ ] Step 12 – Dashboards & basic reports
