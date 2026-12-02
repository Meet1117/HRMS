# HRMS – Coding Standards, Rules & Regulations

**Project:** HRMS (Human Resource Management System)
**Tech Stack:** Java 21 + Spring Boot · HTML, CSS, JavaScript · PostgreSQL
**Applies to:** Every line of code, SQL script, config file and commit in this project
**Status:** Mandatory. If a rule must be broken, write the reason in a code comment and in the commit message.

> **Why these rules matter:** HRMS handles salaries, bank details, Aadhaar/PAN and personal data of every employee. A small mistake can mean wrong salary, a data leak, or a legal problem. These rules keep the code **safe, consistent, and easy to change** – even when you open it again after 6 months.

---

## Table of Contents

1. [Golden Rules](#1-golden-rules)
2. [Git & Version Control](#2-git--version-control)
3. [Project Structure Rules](#3-project-structure-rules)
4. [Java Coding Standards](#4-java-coding-standards)
5. [Spring Boot Standards](#5-spring-boot-standards)
6. [REST API Standards](#6-rest-api-standards)
7. [Database & SQL Standards (PostgreSQL + Flyway)](#7-database--sql-standards-postgresql--flyway)
8. [Frontend Standards – HTML](#8-frontend-standards--html)
9. [Frontend Standards – CSS](#9-frontend-standards--css)
10. [Frontend Standards – JavaScript](#10-frontend-standards--javascript)
11. [Security Rules](#11-security-rules)
12. [Logging Standards](#12-logging-standards)
13. [Error Handling Standards](#13-error-handling-standards)
14. [Date, Time & Money Rules](#14-date-time--money-rules)
15. [Testing Standards](#15-testing-standards)
16. [Configuration & Secrets](#16-configuration--secrets)
17. [Dependencies & Libraries](#17-dependencies--libraries)
18. [Performance Rules](#18-performance-rules)
19. [Documentation Rules](#19-documentation-rules)
20. [Self Code Review Checklist](#20-self-code-review-checklist)
21. [Definition of Done](#21-definition-of-done)
22. [Release & Deployment Rules](#22-release--deployment-rules)
23. [Production Data Rules](#23-production-data-rules)
24. [Strictly Prohibited (Never Do)](#24-strictly-prohibited-never-do)

---

## 1. Golden Rules

1. **Security first.** Every API checks permissions in the backend. Hiding a button is not security.
2. **Never trust input.** Everything coming from the browser, Excel file or URL is validated.
3. **Money is `BigDecimal`.** Never `double` or `float`.
4. **Nothing is hard-deleted.** HR data is soft-deleted and kept.
5. **Every database change goes through Flyway.** Never change the production DB by hand.
6. **No secrets in code.** Passwords, keys, tokens live in environment variables.
7. **Keep it simple (KISS).** Simple code that works beats clever code.
8. **Don't repeat yourself (DRY)** – but don't over-abstract too early. Duplicate twice, extract on the third time.
9. **You aren't gonna need it (YAGNI).** Build what the current step needs, not what "might" be needed.
10. **Leave the code cleaner than you found it** (Boy Scout Rule).
11. **If it is calculation logic (attendance, leave, payroll), it must have unit tests.**
12. **`main` branch must always be deployable.**

---

## 2. Git & Version Control

### 2.1 Branching Strategy (simple, for solo developer)

| Branch | Purpose | Rules |
|---|---|---|
| `main` | Production code | Always stable. Only merged from `develop` or `hotfix/*`. Tagged on every release |
| `develop` | Integration / staging | All features merge here first |
| `feature/<module>-<short-desc>` | New work | Created from `develop` |
| `bugfix/<short-desc>` | Non-urgent bug fix | Created from `develop` |
| `hotfix/<short-desc>` | Urgent production fix | Created from `main`, merged to `main` **and** `develop` |

**Examples:** `feature/leave-apply-request`, `feature/attendance-night-shift`, `bugfix/employee-import-date-format`, `hotfix/payslip-pf-rounding`

**Rules:**
- Branch names: lowercase, hyphen-separated, no spaces.
- One branch = one feature/fix. Keep branches short-lived (ideally < 1 week).
- Delete branch after merge.
- Even as a solo developer, merge through a **Pull Request** – it forces a self-review and runs CI.

### 2.2 Commit Messages – Conventional Commits

**Format:**
```
<type>(<module>): <short summary in present tense>

<optional body: what and why, not how>

<optional footer: Refs #12, BREAKING CHANGE: ...>
```

| Type | When |
|---|---|
| `feat` | New feature |
| `fix` | Bug fix |
| `refactor` | Code change without behavior change |
| `test` | Adding/updating tests |
| `docs` | Documentation only |
| `style` | Formatting only (no logic change) |
| `perf` | Performance improvement |
| `db` | Flyway migration / schema change |
| `chore` | Build, dependencies, config |
| `ci` | CI/CD pipeline changes |

**Examples:**
```
feat(leave): add half-day leave application
fix(attendance): assign night shift punch-out to previous shift date
db(employee): add employee_job_history table
refactor(common): extract pagination helper
```

**Rules:**
- Summary ≤ 72 characters, no full stop at the end.
- Small commits. One logical change per commit.
- Never commit: `.env`, passwords, `target/`, `node_modules/`, IDE files, uploaded files, DB dumps, logs.
- Never commit code that doesn't compile or fails tests.
- Never rewrite history (`push --force`) on `main` or `develop`.

### 2.3 Versioning & Tags
- Use **Semantic Versioning**: `MAJOR.MINOR.PATCH` → e.g., `v1.3.2`
  - MAJOR – big breaking change (rare)
  - MINOR – new module/feature
  - PATCH – bug fixes
- Tag every production release: `git tag -a v1.0.0 -m "Phase 1 go-live"`
- Maintain `CHANGELOG.md`.

### 2.4 Mandatory `.gitignore` entries
```
target/
*.log
.env
.env.*
application-local.yml
.idea/
.vscode/
*.iml
uploads/
backups/
*.sql.gz
.DS_Store
```

---

## 3. Project Structure Rules

### 3.1 Package by module (feature), not by layer

✅ **Correct**
```
com.company.hrms.leave.controller
com.company.hrms.leave.service
com.company.hrms.leave.repository
com.company.hrms.leave.entity
com.company.hrms.leave.dto
com.company.hrms.leave.mapper
```

❌ **Wrong**
```
com.company.hrms.controller.LeaveController
com.company.hrms.controller.EmployeeController
com.company.hrms.service.LeaveService
```

### 3.2 Module boundary rules
- A module may call **another module's Service**, never another module's **Repository** or **Entity internals**.
  - ✅ `LeaveService` → `EmployeeService.getActiveEmployee(id)`
  - ❌ `LeaveService` → `EmployeeRepository.findById(id)`
- Shared/common code lives only in `com.company.hrms.common`.
- No circular dependencies between modules (e.g., `leave` ↔ `attendance`). If two modules need each other, use an **event** (`ApplicationEventPublisher`) or move shared logic to `common`.

### 3.3 Layer responsibilities

| Layer | Does | Must NOT do |
|---|---|---|
| **Controller** | Receive request, validate DTO (`@Valid`), call service, return response | Business logic, DB access, try/catch for normal errors |
| **Service** | Business logic, transactions, permission/data-scope checks, call repositories | Return entities to controller, know about HTTP |
| **Repository** | Database queries | Business logic |
| **Entity** | Map DB table | Be sent to frontend directly |
| **DTO** | Shape of API request/response | Contain business logic |
| **Mapper** | Convert Entity ↔ DTO (MapStruct) | Call DB or services |

---

## 4. Java Coding Standards

Base: **Google Java Style Guide**, with the rules below. Use IntelliJ formatter / Spotless to auto-format.

### 4.1 Formatting
- Indentation: **4 spaces** (no tabs).
- Max line length: **120 characters**.
- Always use braces `{}` – even for single-line `if`.
- One statement per line. One class per file.
- No wildcard imports (`import java.util.*;` ❌).
- Remove unused imports and variables before commit.
- File encoding UTF-8, Unix line endings (LF).

### 4.2 Naming Conventions

| Element | Convention | Example |
|---|---|---|
| Package | lowercase, no underscore | `com.company.hrms.leave` |
| Class / Interface | PascalCase, noun | `LeaveRequest`, `EmployeeService` |
| Method | camelCase, verb | `applyLeave()`, `calculateBalance()` |
| Variable | camelCase, meaningful | `remainingDays`, `reportingManager` |
| Constant | UPPER_SNAKE_CASE | `MAX_LOGIN_ATTEMPTS` |
| Enum values | UPPER_SNAKE_CASE | `LeaveStatus.PENDING_APPROVAL` |
| Boolean | starts with is/has/can/should | `isActive`, `hasPendingApproval` |
| Test class | `<ClassName>Test` / `<ClassName>IT` | `LeaveServiceTest`, `LeaveControllerIT` |

**Class suffix standards:**

| Type | Suffix | Example |
|---|---|---|
| REST controller | `Controller` | `LeaveController` |
| Service | `Service` (+ `ServiceImpl` only if interface truly needed) | `LeaveService` |
| Repository | `Repository` | `LeaveRequestRepository` |
| Request DTO | `Request` | `ApplyLeaveRequest` |
| Response DTO | `Response` | `LeaveRequestResponse` |
| Mapper | `Mapper` | `LeaveMapper` |
| Exception | `Exception` | `InsufficientLeaveBalanceException` |
| Config | `Config` | `SecurityConfig` |
| Scheduled job | `Job` | `MonthlyLeaveCreditJob` |
| Event | `Event` | `LeaveApprovedEvent` |
| Listener | `Listener` | `LeaveApprovedListener` |

**Avoid:** single-letter names (except loop `i`), abbreviations (`empMgrDt` ❌), meaningless names (`data`, `temp`, `obj`, `manager2`).

### 4.3 Methods & Classes
- A method does **one thing**. Target ≤ 30 lines; if > 50 lines, split it.
- Max 4 parameters; more → use a parameter object/DTO.
- Class target ≤ 400 lines; split if it grows beyond.
- Max nesting depth 3. Use **guard clauses / early return**.

```java
// ❌ Deep nesting
if (employee != null) {
    if (employee.isActive()) {
        if (balance >= days) { ... }
    }
}

// ✅ Guard clauses
if (employee == null) throw new ResourceNotFoundException("Employee", id);
if (!employee.isActive()) throw new BusinessException("EMPLOYEE_INACTIVE", "Employee is not active");
if (balance.compareTo(days) < 0) throw new InsufficientLeaveBalanceException(...);
// main logic
```

### 4.4 General Java Rules
- Use `final` for fields that don't change; prefer immutability.
- Use **constructor injection** (with `@RequiredArgsConstructor`), never field injection (`@Autowired` on fields ❌).
- Use `Optional` only as a **return type**, never as a field or parameter. Never call `.get()` without checking – use `orElseThrow()`.
- Never return `null` for collections – return an empty list.
- Use `enum` instead of magic strings/numbers.
- No magic numbers: `if (attempts > 5)` ❌ → `if (attempts > MAX_LOGIN_ATTEMPTS)` ✅
- Use `equals()` for objects/strings, never `==`. Use `Objects.equals(a, b)` when null is possible.
- Use `record` for simple immutable DTOs where suitable.
- Use Streams for readability, but don't write unreadable stream chains (> 5 operations → use a loop or split).
- Don't catch `Exception` / `Throwable` generally – catch specific exceptions.
- Never swallow exceptions (empty `catch {}` ❌).
- Close resources with try-with-resources.
- Remove `System.out.println` and `e.printStackTrace()` – use the logger.
- Remove commented-out code – Git remembers it.
- `TODO` comments must have context: `// TODO(leave): handle sandwich rule for optional holidays - Step 10`

### 4.5 Lombok Rules
- ✅ Allowed: `@Getter`, `@Setter`, `@RequiredArgsConstructor`, `@Builder`, `@Slf4j`, `@NoArgsConstructor`, `@AllArgsConstructor`
- ❌ **Never use `@Data` or `@EqualsAndHashCode` / `@ToString` on JPA entities** – causes lazy-loading issues, infinite loops and performance bugs.
- On entities, `@ToString` must exclude relationships and sensitive fields.

---

## 5. Spring Boot Standards

### 5.1 Controllers
```java
@RestController
@RequestMapping("/api/v1/leave/requests")
@RequiredArgsConstructor
public class LeaveRequestController {

    private final LeaveRequestService leaveRequestService;

    @PostMapping
    @PreAuthorize("hasAuthority('leave.apply')")
    public ResponseEntity<ApiResponse<LeaveRequestResponse>> apply(
            @Valid @RequestBody ApplyLeaveRequest request) {
        LeaveRequestResponse response = leaveRequestService.apply(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }
}
```
**Rules:**
- Every endpoint has `@PreAuthorize` with a **permission code** (not role name).
- Every request body has `@Valid`.
- Controllers are thin – max ~10 lines per method.
- Never accept or return an `Entity`.
- Never take `employeeId` of the **logged-in user** from the request – always get it from the security context (`CurrentUser`).

### 5.2 Services
- `@Transactional` on **service** methods that write data; `@Transactional(readOnly = true)` for read-only methods (can be set at class level and overridden).
- Never put `@Transactional` on controllers or private methods (it won't work on private methods).
- Data-scope check (SELF/TEAM/DEPARTMENT/BRANCH/ALL) is done in the service for every read of someone else's data.
- Business rule failures throw custom exceptions (see §13).
- Side effects (notifications, emails, audit) are triggered via events or the common services – not written inline everywhere.
- Emails and notifications are sent **after commit** (`@TransactionalEventListener(phase = AFTER_COMMIT)`) and `@Async` – so a failed email never rolls back a leave approval.

### 5.3 Entities (JPA)
- Every entity extends `BaseEntity`:
```java
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter
public abstract class BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @CreatedDate   @Column(nullable = false, updatable = false) private Instant createdAt;
    @CreatedBy     @Column(updatable = false)                   private Long createdBy;
    @LastModifiedDate                                           private Instant updatedAt;
    @LastModifiedBy                                             private Long updatedBy;

    @Version
    private Long version;          // optimistic locking – prevents two HR users overwriting each other

    @Column(nullable = false)
    private boolean deleted = false;
}
```
- All relationships `FetchType.LAZY` (`@ManyToOne(fetch = FetchType.LAZY)` – default for ManyToOne is EAGER, so set it explicitly).
- Use `@Enumerated(EnumType.STRING)` – **never** `ORDINAL`.
- Never use `CascadeType.ALL` / `REMOVE` across aggregates (e.g., deleting a department must not delete employees).
- Use `spring.jpa.hibernate.ddl-auto=validate` – **never** `update` or `create` (Flyway owns the schema).
- Set `spring.jpa.open-in-view=false`.

### 5.4 Repositories
- Use Spring Data method names for simple queries; `@Query` (JPQL) for complex ones.
- Native SQL only for reports/performance – always with named parameters.
- **Never build queries with string concatenation** (SQL injection).
- Always paginate list queries (`Pageable`) – never return all rows of a large table.
- Soft-deleted rows must be excluded by default (`@SQLRestriction("deleted = false")` or explicit condition).

### 5.5 DTOs & Validation
```java
public record ApplyLeaveRequest(
        @NotNull Long leaveTypeId,
        @NotNull @FutureOrPresent LocalDate fromDate,
        @NotNull LocalDate toDate,
        @NotNull HalfDayType halfDay,
        @NotBlank @Size(max = 500) String reason
) {}
```
- Validation annotations on every request DTO field.
- Cross-field rules (e.g., `toDate >= fromDate`) → custom validator or service check.
- Response DTOs must **never** contain password hash, full bank account, full Aadhaar, or internal fields.
- Use MapStruct for mapping; no manual mapping spread across services.

### 5.6 Scheduled Jobs
- Class name ends with `Job`; cron expression in config, not hard-coded.
- All cron times in **IST** (`zone = "Asia/Kolkata"`).
- Jobs must be **idempotent** (running twice must not credit leave twice). Store a job run record.
- Log start, end, record count and errors.

---

## 6. REST API Standards

### 6.1 URL Design
- Base: `/api/v1/`
- Nouns, plural, lowercase, kebab-case: `/api/v1/leave-types`, `/api/v1/employees/{id}/documents`
- No verbs in URL except for actions that are not CRUD:
  - `POST /api/v1/leave/requests/{id}/approve`
  - `POST /api/v1/attendance/months/{yearMonth}/lock`
- Max nesting: 2 levels.

### 6.2 HTTP Methods & Status Codes

| Method | Use | Success Code |
|---|---|---|
| `GET` | Read | 200 |
| `POST` | Create / action | 201 (create) / 200 (action) |
| `PUT` | Full update | 200 |
| `PATCH` | Partial update | 200 |
| `DELETE` | Soft delete | 204 |

| Error Code | Meaning |
|---|---|
| 400 | Validation error / bad input |
| 401 | Not logged in |
| 403 | Logged in but no permission |
| 404 | Not found (also used when user has no access to the record – don't reveal it exists) |
| 409 | Conflict (duplicate, optimistic lock failure, already approved) |
| 422 | Business rule failed (e.g., insufficient leave balance) |
| 500 | Unexpected server error |

### 6.3 Standard Response Format
**Success:**
```json
{
  "success": true,
  "data": { },
  "message": "Leave applied successfully"
}
```
**Paginated:**
```json
{
  "success": true,
  "data": [ ],
  "page": { "number": 0, "size": 20, "totalElements": 213, "totalPages": 11 }
}
```
**Error:**
```json
{
  "success": false,
  "errorCode": "INSUFFICIENT_LEAVE_BALANCE",
  "message": "You have only 2 Casual Leaves remaining.",
  "fieldErrors": { "toDate": "must be after fromDate" },
  "traceId": "a1b2c3d4"
}
```

### 6.4 Other API Rules
- JSON field names: **camelCase**.
- Dates: ISO-8601 → `"2026-04-15"`; date-time: `"2026-04-15T09:30:00+05:30"`.
- Pagination params: `page` (0-based), `size` (max 100), `sort=field,asc`.
- Filtering: query params → `/employees?departmentId=3&status=ACTIVE&search=rahul`.
- Every API documented in Swagger (springdoc) with summary and examples.
- Never expose stack traces or SQL errors to the client.
- Breaking changes → new version (`/api/v2/`).

---

## 7. Database & SQL Standards (PostgreSQL + Flyway)

### 7.1 Naming

| Object | Convention | Example |
|---|---|---|
| Table | snake_case, plural | `employees`, `leave_requests` |
| Column | snake_case, singular | `first_name`, `joining_date` |
| Primary key | `id` | `id BIGINT GENERATED ALWAYS AS IDENTITY` |
| Foreign key column | `<singular_table>_id` | `employee_id`, `department_id` |
| Boolean | `is_` / `has_` prefix | `is_active`, `has_documents` |
| Date | `_date` suffix | `joining_date` |
| Timestamp | `_at` suffix | `approved_at` |
| Primary key constraint | `pk_<table>` | `pk_employees` |
| Foreign key constraint | `fk_<table>_<ref_table>` | `fk_employees_departments` |
| Unique constraint | `uk_<table>_<columns>` | `uk_employees_employee_code` |
| Index | `idx_<table>_<columns>` | `idx_attendance_employee_id_date` |
| Check constraint | `ck_<table>_<column>` | `ck_leave_requests_status` |

**No** SQL reserved words as names (`user`, `order`, `group`), no camelCase, no abbreviations.

### 7.2 Mandatory columns on every table
```sql
id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
created_by  BIGINT,
updated_at  TIMESTAMPTZ,
updated_by  BIGINT,
version     BIGINT NOT NULL DEFAULT 0,
is_deleted  BOOLEAN NOT NULL DEFAULT FALSE
```

### 7.3 Data Type Rules

| Data | Type |
|---|---|
| Money / salary / amounts | `NUMERIC(12,2)` (never `REAL`/`FLOAT`/`MONEY`) |
| Leave days (half-days) | `NUMERIC(5,2)` |
| Timestamps | `TIMESTAMPTZ` (never `TIMESTAMP` without time zone) |
| Date only | `DATE` |
| Time only (shift start) | `TIME` |
| Status / type values | `VARCHAR(30)` + `CHECK` constraint |
| Flexible data (change requests, audit old/new) | `JSONB` |
| Names | `VARCHAR(100)` |
| Email | `VARCHAR(150)` |
| Long text | `TEXT` |

### 7.4 Flyway Migration Rules
- Location: `src/main/resources/db/migration/`
- Naming: `V<number>__<description>.sql` → `V001__create_auth_tables.sql`, `V002__create_organization_tables.sql`
- **Never edit a migration after it has run on any shared environment.** Create a new one to fix it.
- One migration = one logical change.
- Seed/master data: `V0xx__seed_roles_and_permissions.sql`. Test-only data: separate location loaded only in dev profile.
- Every migration tested on a fresh DB **and** on a copy of existing data before production.
- Destructive changes (drop column/table) done in two releases: stop using it → drop later.

### 7.5 Query & Index Rules
- Every foreign key column has an index.
- Index columns used in `WHERE`, `JOIN`, `ORDER BY` frequently (e.g., `attendance(employee_id, attendance_date)` unique).
- Never `SELECT *` in native queries – list columns.
- Check slow queries with `EXPLAIN ANALYZE`.
- Use DB constraints (NOT NULL, UNIQUE, CHECK, FK) – don't rely only on Java validation.
- SQL keywords in UPPERCASE in scripts; formatted and readable.

---

## 8. Frontend Standards – HTML

- `<!DOCTYPE html>`, `<html lang="en">`, `<meta charset="UTF-8">`, viewport meta on every page.
- Use **semantic tags**: `header`, `nav`, `main`, `section`, `footer`, `button`, `table`.
- Use `<button>` for actions, `<a>` for navigation. Never `<div onclick>`.
- **No inline styles** (`style="..."`) and **no inline JS** (`onclick="..."`) – use CSS classes and `addEventListener`.
- Every `<input>` has a `<label for="...">`; required fields marked with `required` and a visual `*`.
- Every `<img>` has `alt`.
- IDs: kebab-case, unique → `id="leave-from-date"`. Use `data-*` attributes for JS hooks → `data-action="approve"`.
- Forms: proper `type` (`email`, `date`, `number`, `tel`), `maxlength` matching DB.
- Indentation: 2 spaces.
- File naming: lowercase kebab-case → `leave-apply.html`, `employee-list.html`.
- Common layout (sidebar, header) is injected by `layout.js` – never copy-paste it into every page.
- Load scripts at end of body or with `defer`; use `type="module"` for page scripts.

**Page template:**
```html
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Apply Leave | HRMS</title>
  <link rel="stylesheet" href="/css/main.css">
</head>
<body>
  <div id="app-layout"></div>
  <main id="page-content" class="page">
    <!-- page content -->
  </main>
  <script type="module" src="/js/pages/leave/leave-apply.js"></script>
</body>
</html>
```

---

## 9. Frontend Standards – CSS

- **Design tokens** in `css/variables.css` – colors, spacing, fonts, radius, shadows. **No hard-coded colors** in components.
```css
:root {
  --color-primary: #2563eb;
  --color-danger: #dc2626;
  --color-success: #16a34a;
  --color-text: #1f2937;
  --color-bg: #f9fafb;
  --space-1: 4px;
  --space-2: 8px;
  --space-4: 16px;
  --radius: 6px;
  --font-family: 'Inter', system-ui, sans-serif;
}
```
- Naming: **BEM** → `.card`, `.card__title`, `.card--highlighted`, `.btn`, `.btn--primary`.
- File split: `variables.css`, `base.css` (reset + typography), `layout.css`, `components.css`, `pages/*.css` (only if really needed), `utilities.css`.
- No `!important` (except utility classes, rarely).
- No ID selectors for styling – use classes.
- Max selector depth: 3.
- Use `rem` for font size, `px`/tokens for spacing; Flexbox/Grid for layout (no floats).
- **Responsive** – mobile first; must work at 360px width (managers approve from phones).
- Accessible colors (contrast ratio ≥ 4.5:1); visible focus outline.
- Indentation 2 spaces; one property per line; properties grouped (layout → box → typography → visual).

---

## 10. Frontend Standards – JavaScript

### 10.1 General
- Modern **ES6+**, ES modules (`import`/`export`). **No jQuery.**
- `'use strict'` is implicit in modules.
- `const` by default, `let` when reassigned, **never `var`**.
- Always `===` / `!==`.
- Semicolons always; 2-space indentation; single quotes; max line 120.
- Use **Prettier** + **ESLint** for formatting/lint.
- `async/await` instead of `.then()` chains.
- No global variables – everything inside modules.
- No `console.log` in committed code (except inside the central logger in dev mode).

### 10.2 Naming

| Element | Convention | Example |
|---|---|---|
| Variables / functions | camelCase | `leaveBalance`, `loadEmployees()` |
| Constants | UPPER_SNAKE_CASE | `API_BASE_URL` |
| Classes | PascalCase | `DataTable` |
| Files | kebab-case | `leave-apply.js` |
| DOM element variables | suffix `El` | `submitBtnEl`, `tableEl` |
| Event handlers | prefix `on` / `handle` | `onApproveClick()` |

### 10.3 Structure
```
js/
├── core/        api.js, auth.js, layout.js, table.js, form.js, ui.js, utils.js, validators.js, constants.js
├── components/  reusable widgets (modal.js, file-upload.js, employee-picker.js)
└── pages/
    ├── employees/  employee-list.js, employee-form.js
    └── leave/      leave-apply.js, leave-approvals.js
```
- **One JS file per page**, plus shared modules from `core/` and `components/`.
- Page files only contain page logic; reusable code goes into `core/` or `components/`.

### 10.4 API Calls – always through `api.js`
```javascript
// ✅ Correct
import { api } from '../../core/api.js';
const balances = await api.get('/leave/balances/me');

// ❌ Wrong – direct fetch in page files
const res = await fetch('/api/v1/leave/balances/me');
```
`api.js` must handle: base URL, JSON headers, **CSRF token**, credentials (cookies), error format, `401 → redirect to login`, `403 → show "no permission"`, loading indicator, network errors.

### 10.5 Security in JS (very important)
- **Never use `innerHTML` with data from the server or user.** Use `textContent`, or create elements with `document.createElement`. If HTML templates are needed, escape every value with a shared `escapeHtml()` helper.
- Never store passwords, tokens, salary or personal data in `localStorage`/`sessionStorage`.
- Never trust frontend checks – backend must validate again.
- Never put secrets/keys in JS files.

### 10.6 UX Rules
- Disable the submit button while a request is in progress (prevents double submission – e.g., two leave requests).
- Show loading state, success toast and clear error messages.
- Confirm dialog before destructive/important actions (Reject, Delete, Lock Payroll).
- Show field-level errors returned from the API next to the fields.
- Format dates as `DD-MMM-YYYY` (e.g., `15-Apr-2026`) and money as Indian format `₹1,25,000.00` using `Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' })`.

---

## 11. Security Rules

### 11.1 Authentication
- Passwords hashed with **BCrypt** (strength ≥ 10). Never store/log plain passwords.
- Password policy: min 8 chars, upper, lower, number, special char; not same as last 3.
- Lock account after **5 failed attempts** for 15 minutes.
- Session timeout: 30 minutes of inactivity. Cookies: `HttpOnly`, `Secure`, `SameSite=Lax`.
- Session ID regenerated on login (session fixation protection – Spring default, don't disable).
- Password reset tokens: random, single-use, stored **hashed**, expire in 30 minutes.
- Generic login error: "Invalid username or password" (don't reveal which one is wrong).

### 11.2 Authorization
- **Every** API endpoint has `@PreAuthorize` with a permission code. Deny by default:
  ```java
  .anyRequest().authenticated()
  ```
  and only `/login`, `/forgot-password`, static assets are public.
- Data scope enforced in the service layer (an Employee requesting `/employees/57` that is not theirs gets **404**).
- Approvers can approve only requests assigned to them.
- Users cannot approve their own requests.
- Salary/bank/statutory data requires specific permissions (`employee.salary.view`, `employee.bank.view`).

### 11.3 Data Protection
- HTTPS everywhere (HSTS enabled in production).
- **Encrypt at rest:** bank account number, Aadhaar, PAN, passport (AES-256-GCM via JPA `AttributeConverter`; key from environment variable).
- **Mask on screen and in APIs:** `XXXXXXXX4321`, `XXXX-XXXX-1234`. Full value only for users with explicit permission, and that view is audit-logged.
- Store Aadhaar only if legally needed; prefer masked/last-4 digits.
- Follow **DPDP Act, 2023**: collect minimum data, purpose limitation, access control, breach response plan.

### 11.4 Input & Output
- Validate on backend (Bean Validation) for every input – frontend validation is only for UX.
- Parameterized queries only (JPA/named params).
- Escape output in HTML (see §10.5).
- Security headers: `Content-Security-Policy`, `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy`.
- CSRF protection **enabled** (never `csrf().disable()` for session-based login).

### 11.5 File Uploads
- Allowed types whitelist: `pdf, jpg, jpeg, png, xlsx, docx` – check **extension + MIME + file signature**.
- Max size: 5 MB (documents), 2 MB (photos), 10 MB (Excel imports) – configurable.
- Store **outside** the web root with a random generated name (UUID); keep original name in DB.
- Downloads go through an API that checks permission – never a public URL.
- Never execute or render uploaded files.

### 11.6 Dependencies & Secrets
- Run **OWASP Dependency-Check** (or GitHub Dependabot) – fix High/Critical vulnerabilities before release.
- No secrets in Git (see §16).

### 11.7 Audit
Must be audit-logged: login/logout/failed login, role & permission changes, employee create/update, salary & bank changes, approvals/rejections, payroll lock/unlock, attendance lock, viewing full sensitive data, data exports.

---

## 12. Logging Standards

- Use **SLF4J** (`@Slf4j`). Never `System.out`.
- Use placeholders, not string concatenation:
  ```java
  log.info("Leave approved: requestId={}, approverId={}", requestId, approverId); // ✅
  log.info("Leave approved: " + requestId);                                     // ❌
  ```

| Level | Use for |
|---|---|
| `ERROR` | Something failed and needs attention (with exception stack trace) |
| `WARN` | Unexpected but handled (e.g., email retry, invalid import row) |
| `INFO` | Important business events (login, leave approved, payroll locked, job finished) |
| `DEBUG` | Developer details (disabled in production) |
| `TRACE` | Very detailed (almost never) |

**Rules:**
- **Never log:** passwords, OTPs, tokens, session IDs, full bank/Aadhaar/PAN, salary amounts, full request bodies with personal data.
- Every log line includes a **traceId** (MDC) – the same ID returned in error responses for easy debugging.
- Log in JSON format in production; rotate daily, keep 30–90 days.
- Log the **ID** of objects, not the whole object.

---

## 13. Error Handling Standards

- One **`@RestControllerAdvice` GlobalExceptionHandler** converts all exceptions to the standard error format (§6.3).
- Custom exception hierarchy:
```
HrmsException (abstract, has errorCode)
├── ResourceNotFoundException       → 404
├── BusinessException               → 422
│   ├── InsufficientLeaveBalanceException
│   ├── AttendanceLockedException
│   └── PayrollAlreadyProcessedException
├── DuplicateResourceException      → 409
├── AccessDeniedException (Spring)  → 403
└── ValidationException             → 400
```
- **Error codes** are UPPER_SNAKE_CASE strings, kept in one place (`ErrorCode` enum) – e.g., `EMPLOYEE_NOT_FOUND`, `LEAVE_OVERLAP`, `ATTENDANCE_MONTH_LOCKED`.
- User messages are simple and actionable: *"Attendance for March 2026 is locked. Contact HR to make changes."*
- Unexpected exceptions → `500` with generic message + traceId; full details only in logs.
- Don't use exceptions for normal flow control.

---

## 14. Date, Time & Money Rules

### 14.1 Date & Time
| Use | Java type | DB type |
|---|---|---|
| Moment in time (punch time, created_at) | `Instant` / `OffsetDateTime` | `TIMESTAMPTZ` |
| Calendar date (leave date, DOB, attendance date) | `LocalDate` | `DATE` |
| Time of day (shift start) | `LocalTime` | `TIME` |
| Month (attendance lock, payroll) | `YearMonth` | `DATE` (1st of month) or `CHAR(7)` |

- **Never** use `java.util.Date`, `Calendar`, `SimpleDateFormat`.
- Server JVM timezone set to UTC; business timezone `Asia/Kolkata` defined as a constant (`AppConstants.IST`).
- Use an injected `Clock` bean (not `LocalDate.now()` directly) so date logic can be tested.
- **Night shift:** attendance date = shift **start** date. Write this logic in one place only (`ShiftTimeResolver`).
- Financial year: April 1 – March 31; use a single helper `FinancialYear.of(date)`.

### 14.2 Money & Numbers
- Java: `BigDecimal` only. Create with `new BigDecimal("100.50")` or `BigDecimal.valueOf(...)`, **never** `new BigDecimal(100.50)`.
- Compare with `compareTo()`, not `equals()` (`2.0` vs `2.00`).
- Rounding: `RoundingMode.HALF_UP`, scale 2 – defined in one `MoneyUtils` class. Statutory rounding rules (PF, ESI, PT) implemented exactly as per law and documented in code.
- Leave days: `BigDecimal` with scale 2 (supports 0.5 days).
- Display: Indian format `₹1,25,000.00`.

---

## 15. Testing Standards

### 15.1 What must be tested

| Area | Test Type | Coverage Target |
|---|---|---|
| Calculation logic (attendance status, leave balance, sandwich rule, payroll, F&F, tax) | Unit tests | **≥ 90%** |
| Service layer (business rules) | Unit tests (Mockito) | ≥ 70% |
| Permission / data-scope checks | Integration tests | All sensitive endpoints |
| Repositories with custom queries | Integration (Testcontainers + PostgreSQL) | All custom queries |
| Controllers | `@WebMvcTest` for important endpoints | Key flows |
| Flyway migrations | Run on fresh Testcontainers DB in CI | Always |
| Frontend | Manual test checklist per page | Every release |

**Overall backend line coverage target: ≥ 70%** (measured with JaCoCo).

### 15.2 Rules
- Test names describe behavior:
  ```java
  @Test
  void shouldAssignPunchOutToPreviousDate_whenNightShiftCrossesMidnight() { ... }

  @Test
  void shouldThrowInsufficientBalance_whenAppliedDaysExceedBalance() { ... }
  ```
- Structure: **Given / When / Then** (Arrange / Act / Assert).
- One behavior per test. Tests independent of each other and of execution order.
- No real emails, no external calls in tests – mock them.
- Use **Testcontainers PostgreSQL**, not H2 (H2 behaves differently from PostgreSQL).
- Test edge cases: month end, leap year, financial year boundary, half-day, holiday on weekend, night shift over month end, employee joining mid-month, exit mid-month.
- **Every bug fix comes with a test** that reproduces the bug.
- All tests must pass before merge – CI blocks the merge otherwise.

---

## 16. Configuration & Secrets

- Profiles: `application.yml` (common), `application-dev.yml`, `application-staging.yml`, `application-prod.yml`.
- **Secrets only via environment variables** (or a secrets manager):
  ```yaml
  spring:
    datasource:
      url: ${DB_URL}
      username: ${DB_USERNAME}
      password: ${DB_PASSWORD}
  hrms:
    encryption-key: ${HRMS_ENCRYPTION_KEY}
  ```
- Keep an `.env.example` in Git with **names only**, no values.
- Business settings that HR may change (grace minutes, leave rules) belong in the **database (settings screens)**, not in `application.yml`.
- Typed config via `@ConfigurationProperties` classes – not scattered `@Value`.
- Production: Swagger UI disabled (or protected), Actuator only `health` exposed publicly, debug logging off.
- Rotate DB passwords and encryption keys if ever exposed. Encryption key loss = data loss → keep a secure backup of the key.

---

## 17. Dependencies & Libraries

- Before adding a library, ask: *Is it maintained? Is it popular? Do I really need it? Can I write it in < 50 lines?*
- Use only **stable** versions; pin exact versions (Maven properties, no `LATEST`/ranges).
- Frontend libraries stored in `static/lib/` with version in the folder name (`lib/chartjs-4.4.x/`) or loaded via a pinned CDN URL with SRI hash.
- Update dependencies **monthly**; security patches immediately.
- Remove unused dependencies.
- Approved core libraries: Spring Boot starters, Flyway, MapStruct, Lombok, Apache POI, OpenPDF/Flying Saucer, springdoc-openapi, Testcontainers, JUnit 5, Mockito, Chart.js, FullCalendar, Tabulator, d3-org-chart, Flatpickr. New libraries must be added to this list in `docs/`.

---

## 18. Performance Rules

- Avoid the **N+1 query problem** – use `JOIN FETCH`, `@EntityGraph` or DTO projections for lists. Enable `hibernate.generate_statistics` in dev to check.
- Always paginate lists (default 20, max 100).
- Use DTO projections for reports and large lists (don't load full entities).
- Batch inserts for bulk imports (`hibernate.jdbc.batch_size=50`).
- Heavy work (bulk import, payroll run, report generation, emails) runs **asynchronously** with a progress/status record.
- Cache only rarely changing master data (roles, permissions, leave types, holidays) with Spring Cache; evict on update.
- API response target: < 500 ms for normal screens; reports < 5 s (else make them async).
- Frontend: minimize requests per page, debounce search inputs (300 ms), lazy-load heavy libraries only on pages that need them, compress images.

---

## 19. Documentation Rules

- **README.md** – how to set up, run, test and deploy the project from scratch.
- **CHANGELOG.md** – every release.
- **`docs/` folder:**
  - `architecture.md` – modules and how they connect
  - `decisions/` – Architecture Decision Records (ADR) for important decisions (e.g., `001-session-auth-over-jwt.md`)
  - `business-rules/` – leave rules, attendance rules, payroll formulas (in plain language, with examples)
  - `runbook.md` – backup, restore, deploy, rollback, common production issues
- **JavaDoc** for public service methods and all calculation logic (explain the *business rule*, not the obvious code).
- **Comments explain *why*, not *what*:**
  ```java
  // ❌ Increment counter
  count++;

  // ✅ As per company policy, the 3rd late mark in a month is converted into half-day LOP
  if (lateMarks == LATE_MARKS_PER_HALF_DAY) { ... }
  ```
- Swagger annotations on all APIs.

---

## 20. Self Code Review Checklist

Before every merge (PR), check:

**Functionality**
- [ ] Feature works as per requirement, including edge cases
- [ ] Night shift / month end / financial year boundaries considered (if relevant)

**Security**
- [ ] `@PreAuthorize` on every new endpoint
- [ ] Data-scope check for reading/updating others' data
- [ ] Input validated with `@Valid` and constraints
- [ ] No sensitive data in response, logs, or URLs
- [ ] No `innerHTML` with dynamic data
- [ ] No secrets in code

**Code Quality**
- [ ] Follows naming and package rules
- [ ] No entity returned from controller
- [ ] No duplicated logic; no commented-out code; no unused imports
- [ ] Methods small and readable
- [ ] `BigDecimal` for money; `LocalDate`/`Instant` for dates

**Database**
- [ ] New Flyway migration (old ones untouched)
- [ ] Indexes for new FKs/search columns
- [ ] Mandatory audit columns present

**Tests**
- [ ] Unit tests for new logic; all tests green
- [ ] Bug fix has a regression test

**Others**
- [ ] Swagger docs updated
- [ ] Audit logging for sensitive actions
- [ ] Notifications sent (after commit)
- [ ] Works on mobile width (360px)
- [ ] CHANGELOG / docs updated if needed

---

## 21. Definition of Done

A feature/step is **DONE** only when:

1. ✅ Code complete and follows this document
2. ✅ Self-review checklist (§20) passed
3. ✅ Unit/integration tests written and passing in CI
4. ✅ Flyway migration runs cleanly on a fresh DB and on staging data
5. ✅ API documented in Swagger
6. ✅ Manually tested on staging for each role (Employee, Manager, HR, Management)
7. ✅ Tested on desktop and mobile browser (Chrome, Edge, Firefox)
8. ✅ Business rules documented in `docs/business-rules/` (if new)
9. ✅ Demoed to / accepted by an HR user (for user-facing features)
10. ✅ Merged to `develop`, deployed to staging, CHANGELOG updated

---

## 22. Release & Deployment Rules

- **Release flow:** `feature/*` → `develop` → staging deploy → HR testing (UAT) → `main` → tag → production deploy.
- **Never deploy directly from your laptop** – always through the CI/CD pipeline from a tagged commit.
- **Never deploy on Friday evening or during payroll processing days** (last 3 days / first 5 days of the month) unless it is a hotfix.
- **Before every production deploy:**
  1. Take a fresh database backup
  2. Check migrations on a copy of production data (staging)
  3. Inform HR about downtime (if any)
- **After deploy:** check `/actuator/health`, log in as test user, check key flows (login, attendance, leave), monitor logs for 30 minutes.
- **Rollback plan** ready for every release (previous Docker image tag + DB restore steps in `runbook.md`).
- Backups: daily automatic DB + uploads backup, stored off-server, retained 30 days (monthly copies for 1 year). **Test restore monthly.**

---

## 23. Production Data Rules

- **Never** run manual `UPDATE`/`DELETE` on production DB. If unavoidable (emergency), then:
  1. Take a backup first
  2. Write the script, test it on staging
  3. Run inside a transaction (`BEGIN; ... ; COMMIT;`) after checking affected row count
  4. Record it in `docs/production-changes.md` with date and reason
- **Never copy production data to your laptop or dev environment.** If realistic data is needed, use **anonymized/masked** data.
- Production DB access only through a secure connection (SSH tunnel / VPN), never exposed to the internet.
- Access to production servers limited to you (and future authorized team members) with SSH keys, no password login.
- Data export (Excel reports with personal data) must be permission-based and audit-logged.
- Exited employee data retained as per legal requirements (generally **minimum 8 years** for salary/statutory records under Indian labour and tax laws – confirm with HR/legal).

---

## 24. Strictly Prohibited (Never Do)

| ❌ Never | ✅ Instead |
|---|---|
| Use `double`/`float` for money | `BigDecimal` / `NUMERIC(12,2)` |
| Return JPA entities from APIs | DTOs |
| `@Data` on entities | `@Getter`/`@Setter` |
| Field injection `@Autowired` | Constructor injection |
| `ddl-auto=update/create` | Flyway + `validate` |
| Edit an already-applied migration | New migration |
| String-concatenated SQL | Parameterized queries |
| `csrf().disable()` with session login | Keep CSRF enabled |
| Plain-text passwords, tokens, keys in code/Git | Environment variables, hashing |
| Log passwords, salary, Aadhaar, PAN, bank numbers | Log IDs only |
| `innerHTML` with user/server data | `textContent` / escaped templates |
| Store personal data/tokens in `localStorage` | HttpOnly session cookie |
| Permission checks only in frontend | Backend `@PreAuthorize` + data scope |
| Hard delete HR records | Soft delete |
| `java.util.Date`, `SimpleDateFormat` | `java.time` API |
| `EnumType.ORDINAL` | `EnumType.STRING` |
| Empty catch blocks / `printStackTrace()` | Proper handling + logger |
| `System.out.println` | SLF4J logger |
| Commit commented-out code | Delete it (Git has history) |
| Push untested/failing code to `main`/`develop` | CI must be green |
| Manual changes on production DB | Migration / documented emergency process |
| Copy production data to dev | Anonymized test data |
| Deploy without backup | Backup → deploy → verify |
| Add a library without review | Check need, maintenance, security |
| Hard-code business rules HR may change | Configurable settings in DB |

---

*This document is a living document. Update it whenever a new rule is agreed, and record the change in the CHANGELOG.*
