# CLAUDE.md – HRMS Project

This file is read automatically by Claude Code at the start of every session.
Keep it short and up to date. Detailed rules live in `docs/`.

## Project
In-house **HRMS** (Human Resource Management System) for **one company in India** (~200 employees, 1 branch now, more planned, **Day + Night shifts**). Not SaaS / not multi-tenant.
Built by a **single developer**, step by step: base first, then modules.

Roles (permission levels): **Management → HR → Manager → Employee** (+ Super Admin). Everyone is an employee first; roles add permissions. Approvals follow the **reporting manager**, not the role.

## Tech Stack
- **Backend:** Java 21, Spring Boot (latest stable), Maven, Spring Security (session login, HttpOnly cookie, CSRF ON), Spring Data JPA, Flyway, Bean Validation, MapStruct, Lombok, Apache POI, Spring Mail + Thymeleaf (emails), springdoc-openapi
- **Frontend:** Plain **HTML + CSS + Vanilla JS (ES modules)**, multi-page, served from `src/main/resources/static`. Bootstrap 5.3 (themed via CSS variables), Tabler Icons, Inter font, Tabulator, Chart.js, Flatpickr, Tom Select, FullCalendar. **No React/Angular/jQuery.**
- **Database:** PostgreSQL (schema only via Flyway)
- **Tests:** JUnit 5, Mockito, Testcontainers (PostgreSQL – never H2)
- **DevOps:** Docker + Docker Compose, GitHub Actions, Nginx

## Reference Documents (read the relevant section before working on a task)
- `docs/HRMS_Development_Plan.md` – modules, how they work, roadmap (Steps 0–12), DB tables
- `docs/HRMS_Coding_Standards.md` – coding rules (MANDATORY)
- `docs/HRMS_UI_UX_Design_System.md` – design tokens, components, layouts, animations (MANDATORY for UI)

## Commands
```bash
docker compose up -d db          # start PostgreSQL
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
./mvnw test                      # unit + integration tests
./mvnw clean verify              # full build (CI)
```

## Project Structure (package-by-module, modular monolith)
```
src/main/java/com/company/hrms/
  common/   config, entity(BaseEntity), exception, security, audit, notification, approval, file, util
  auth/  organization/  employee/  holiday/  attendance/  leave/  announcement/  policy/  dashboard/  report/
    └── each module: controller/ service/ repository/ entity/ dto/ mapper/
src/main/resources/
  db/migration/        Flyway V001__*.sql
  templates/email/     Thymeleaf email templates
  static/              css/ (tokens, theme, base, layout, components, tables, animations, utilities)
                       js/core/ (api, auth, layout, ui, table, form, notifications, format)
                       js/pages/<module>/   pages/<module>/   icons/   lib/
```

## Non-Negotiable Rules
**Backend**
- Controllers thin; logic in services; never return/accept JPA entities – use DTOs (MapStruct).
- Every endpoint: `@PreAuthorize("hasAuthority('<module>.<action>')")` + `@Valid` on request bodies. Data scope (SELF/TEAM/DEPARTMENT/BRANCH/ALL) checked in service; out-of-scope record → 404.
- Logged-in user's id comes from the security context, never from the request.
- Constructor injection only (`@RequiredArgsConstructor`). No `@Data` on entities. `EnumType.STRING`. All relations `LAZY`.
- `ddl-auto=validate`, `open-in-view=false`. **Never edit an applied Flyway migration** – add a new one.
- Every table: `id, created_at, created_by, updated_at, updated_by, version, is_deleted`. Soft delete only.
- Money: `BigDecimal` / `NUMERIC(12,2)`. Never double/float.
- Dates: `java.time` only; timestamps `TIMESTAMPTZ` (UTC), display IST (`Asia/Kolkata`); inject `Clock`. Financial year Apr–Mar.
- **Night shift:** attendance date = shift **start** date (logic in one place: `ShiftTimeResolver`).
- Sensitive data (bank, Aadhaar, PAN) encrypted at rest, masked in responses, never logged.
- Standard API response `{ success, data, message }` / error `{ success:false, errorCode, message, fieldErrors, traceId }` via one `GlobalExceptionHandler`. Base path `/api/v1`.
- SLF4J logging with placeholders; no `System.out`, no empty catch.

**Frontend**
- Sidebar + header rendered once by `js/core/layout.js`; pages only fill `<main id="page-content">`.
- All API calls through `js/core/api.js` (CSRF, errors, 401 redirect). No direct `fetch` in pages.
- **Never `innerHTML` with server/user data** – use `textContent` or escape.
- Only design tokens from `css/tokens.css` (no hard-coded colors/px outside the scale). 4px spacing grid.
- Use shared components: `ui.toast`, `ui.confirm`, drawer, badge, skeleton, empty state, `table.js`.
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
- [ ] Step 0 – Project setup (Spring Boot, Docker PostgreSQL, Flyway, BaseEntity, error handling, frontend shell & tokens, CI)
- [ ] Step 1 – Login & user accounts
- [ ] Step 2 – Roles & permissions (with data scope)
- [ ] Step 3 – Company setup / master data (branches, departments, designations, grades, shifts, weekly-offs)
- [ ] Step 4 – Employee master (+ Excel import, job history)
- [ ] Step 5 – Audit log & notifications (bell + email)
- [ ] Step 6 – My Profile, Directory, Org Chart
- [ ] Step 7 – Approval workflow engine
- [ ] Step 8 – Holiday management
- [ ] Step 9 – Attendance (manual + Excel upload, night shift, regularization, month lock)
- [ ] Step 10 – Leave management
- [ ] Step 11 – Announcements & policies
- [ ] Step 12 – Dashboards & basic reports
