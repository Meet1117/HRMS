# HRMS – Product & Development Plan

**Project:** Human Resource Management System (HRMS)
**Built for:** A single company in India (~200 employees, 1 branch now with expansion planned, Day & Night shifts)
**Team:** 1 developer (Product Owner + Developer + Tester + DevOps + Project Manager)
**Tech Stack:** Java + Spring Boot (backend) · HTML, CSS, JavaScript (frontend) · PostgreSQL (database)

---

## Table of Contents

1. [Project Summary](#1-project-summary)
2. [Final Module List](#2-final-module-list)
3. [Roles & Permissions](#3-roles--permissions)
4. [Module Details – How Each Module Works](#4-module-details--how-each-module-works)
5. [Tech Stack](#5-tech-stack)
6. [Architecture & Project Structure](#6-architecture--project-structure)
7. [Key Design Decisions (Decide Before Coding)](#7-key-design-decisions-decide-before-coding)
8. [Database Conventions & First Tables](#8-database-conventions--first-tables)
9. [Development Roadmap – Step by Step](#9-development-roadmap--step-by-step)
10. [Testing, Deployment & Security](#10-testing-deployment--security)
11. [Tips for Working Solo](#11-tips-for-working-solo)
12. [Inputs Needed from HR](#12-inputs-needed-from-hr)

---

## 1. Project Summary

| Item | Decision |
|---|---|
| Type | Single company (not SaaS / not multi-tenant) |
| Country | India (Indian payroll, PF, ESI, PT, TDS, Indian leave laws) |
| Employees | ~200, expected to grow |
| Branches | 1 now, more planned → design for multiple branches from day 1 |
| Shifts | Day Shift and Night Shift (night shift crosses midnight) |
| Attendance | Manual (web clock-in, HR entry, Excel upload). Matrix biometric device integration later |
| Chat | No existing tool (no Slack/Teams) → Announcements first, own chat later |
| Hierarchy | Management → HR → Managers → Employees |
| Approach | Build the **base first**, then add modules phase by phase |

---

## 2. Final Module List

### 2.1 Your original modules (cleaned up)

| # | Module | Notes |
|---|---|---|
| 1 | **Core HR** (Employee Master + My Profile + Employee Directory) | Merged "Employee", "Employee Profile", "All Profiles" |
| 2 | **Organization Chart** | Auto-generated from reporting manager |
| 3 | **Holiday Management** | Branch-wise calendars, optional holidays |
| 4 | **Attendance Management** | Manual for now, shifts, regularization |
| 5 | **Leave Management** | Leave types, rules, balances, approvals |
| 6 | **Payroll** | Indian statutory rules |
| 7 | **Performance Management** (Goals + KPI + Appraisal) | Merged three related modules |
| 8 | **Asset Management** | Inventory, assignment, return |
| 9 | **Expense & Reimbursement** (incl. Petty Cash) | Widened from "Petty Cash" |
| 10 | **Onboarding** | Pre-boarding, checklists, probation |
| 11 | **Exit / Offboarding** | Resignation, clearance, Full & Final |
| 12 | **Policy Management** | Versions + acknowledgement |
| 13 | **Announcements & Chat** | Announcements first, chat later |
| 14 | **Help Desk** | Tickets with SLA |
| 15 | **HR Bot** | AI assistant (built last) |
| 16 | **Reports & Dashboards** | Weekly / Monthly / Yearly |

### 2.2 Modules that were missing (added)

| Module | Why it is needed |
|---|---|
| **Authentication (Login)** | Login, password reset, account lock |
| **Roles & Permissions** | Who can see/do what – foundation of everything |
| **Company Setup / Master Data** | Branches, departments, designations, grades, shifts |
| **Approval Workflow Engine** | One reusable approval system for leave, attendance, expenses, etc. |
| **Notifications** | Email + in-app (later mobile push) |
| **Audit Log** | Who changed what and when – critical for salary/bank data |
| **Shift & Roster Management** | Required because of Day/Night shifts |
| **Loans & Salary Advances** | Recovered via payroll |
| **Letters & Document Generation** | Offer, appointment, confirmation, increment, relieving, experience letters |
| **Recruitment (ATS)** | Job openings → candidates → interviews → offer → onboarding |
| **Training / LMS** | Courses, certifications, mandatory trainings (e.g., POSH) |
| **Employee Engagement** | Surveys, polls, kudos, birthdays, work anniversaries |
| **Grievance / POSH** | Anonymous complaints; POSH committee is a legal requirement in India |
| **Statutory Compliance** | PF, ESI, Professional Tax, TDS, Labour Welfare Fund, Gratuity |
| **Timesheet** (optional) | If employees log hours on projects |
| **Travel Management** (optional) | Travel requests and advances |

---

## 3. Roles & Permissions

### 3.1 Core idea
**Everyone is an employee first.** The CEO also applies for leave and receives a payslip. A role only **adds** extra powers.

Each user has:
1. **One Employee record** (HR data)
2. **One or more Roles** (Management / HR / Manager / Employee / Super Admin)
3. **A Data Scope** – what data the role can see

### 3.2 Roles

| Role | Data Scope | Typical Powers |
|---|---|---|
| **Employee** | Self + public directory | Apply leave, mark attendance, view payslip, raise tickets, read policies |
| **Manager** | Self + team (direct & indirect reports) | Approve team leave/attendance, set goals, rate appraisals, team reports |
| **HR** | All / assigned branches or departments | Manage employees, payroll, policies, onboarding/exit, all reports |
| **Management** (CEO, CTO, COO…) | Whole company | Dashboards, final approvals (appraisal, increments, big expenses), announcements |
| **Super Admin** | System settings | Configure the software (usually IT) |

### 3.3 Rules
- **Hierarchy ≠ reporting line.** "Management → HR → Managers → Employees" is about permission levels. **Approvals follow each person's reporting manager.**
- **Permissions must be configurable** (checkboxes per role), not hard-coded.
- **Field-level security for sensitive data** – e.g., not every HR user can see Management salaries.
- Permissions must be checked **in the backend**, not just by hiding buttons on the frontend.

### 3.4 Data scopes
`SELF` · `TEAM` (reporting tree) · `DEPARTMENT` · `BRANCH` · `ALL`

### 3.5 Setup roles – the second layer (built Dec 2026)
Every **user account** also has exactly **one Setup role** (Administrator, Standard User, or a custom role made in Setup → Roles):
- **Can open Setup** (a checkbox per Setup role) – Setup is the separate area for the highest authority / developers: Company, Users, Roles.
- **Which pages the account may reach** – the **ceiling**. Effective permissions = software-role permissions *whose page the Setup role allows* (+ `setup.access`). Setup has the higher priority: a page blocked there stays blocked whatever the software roles (incl. Super Admin) say.
- **Administrator** always has every page (incl. future ones) and Setup; it can't be edited. **Standard User** (default for new accounts) has every page, no Setup.
- Software roles (§3.2) still decide *actions and data scope* inside the allowed pages; they are edited in the software (Admin → Roles & Permissions) and assigned to accounts in Setup → Users.
- Lock-out guards: nobody changes their own roles or removes Setup from their own Setup role; the last active Super Admin and the last active account with Setup access are protected.

---

## 4. Module Details – How Each Module Works

### 4.1 Foundation Modules (invisible but essential)

**Setup area** (header button "Setup", only with `setup.access`; own dark sidebar)
- **Company** – company profile (name, logo, address, PAN, TAN, GSTIN, PF/ESI registration numbers)
- **Users** – every user account: first/last name, email (invitations & password links), username (sign-in), contact no., one Setup role, software roles; activate/deactivate, unlock, resend invitation
- **Roles** – Setup roles: name, "Can open Setup", allowed pages (see §3.5)

**Config menu** (software sidebar → Admin → Config; one page and one view/manage permission pair each)
- Branches, Departments (with sub-departments), Designations, Grades, Employment Types
- Shifts and Weekly-off rules
- Financial year (April–March)

**Approval Workflow Engine**
- Reusable approval chains per request type, e.g.:
  - Leave: Employee → Reporting Manager → (if > 5 days) HR
  - Expense: Employee → Manager → Finance → (if > ₹50,000) Management
- Multi-level, condition-based (amount/days), delegation when approver is on leave, auto-escalation after X days
- Actions: Approve / Reject / Send Back with comments

**Notifications**
- One central service: `notify(user, title, message, link)`
- Channels: In-app (bell icon) + Email (templates); mobile push later
- Users can choose which notifications they want (later)

**Audit Log**
- Every create/update/delete recorded: entity, record ID, old value, new value, user, time, IP

---

### 4.2 Core HR

**Employee Master (HR view)**
- HR adds/edits employees; auto employee code (e.g., `EMP0001`)
- Tabs: Personal · Job (branch, department, designation, grade, shift, reporting manager, joining date, probation end, employment type, status) · Contact & Address · Bank · Statutory IDs (PAN, Aadhaar, UAN, ESIC) · Education · Experience · Family/Nominee · Emergency Contacts · Documents · Skills
- Job history (promotions, transfers, manager changes) with **effective dates**
- Status: Active, Probation, Notice Period, Exited
- **Bulk import from Excel** with row-wise validation errors

**My Profile (Employee view)**
- Employee sees full own profile
- Edits create a **Change Request** → HR approves → data updated (protects payroll/bank data)

**Employee Directory (All Profiles)**
- Search by name, department, location, skill
- Shows **only public fields**: photo, name, designation, department, email, extension, manager, skills, birthday (optional)
- Never shows salary, bank, personal address, documents

---

### 4.3 Organization Chart
- Auto-generated from the **Reporting Manager** field
- Expand/collapse, search, click to open profile
- Optional: department view, vacant positions, dotted-line managers
- Export as PDF/image

---

### 4.4 Holiday Management
- Holiday calendar **per year per branch**
- **Mandatory** holidays and **Optional/Restricted** holidays ("choose any 2 of 8")
- Employees select optional holidays
- Linked to Leave (holidays not counted), Attendance (not absent), Payroll (paid days)

---

### 4.5 Attendance Management

**Methods (current phase – manual):**
1. **Web Clock In / Clock Out** by employee
2. **HR manual entry / correction** screen
3. **Excel/CSV upload** of punch reports exported from the Matrix device (bridge until real integration)

**Future:** Matrix device integration, mobile app with GPS geo-fencing and selfie.

**Rules (configured by HR):**
- Shift timings, grace minutes (e.g., 15 min)
- Late-mark policy (e.g., 3 late marks = ½ day deduction)
- Minimum hours for full day / half day
- Overtime rules, weekly offs

**Night Shift Rule:** Attendance belongs to the **date the shift started**. A punch-out at 6:00 AM on the 5th belongs to the night shift of the 4th.

**Flow:**
1. Daily status calculated: Present / Absent / Half-day / Late / On Leave / Holiday / Weekly Off
2. Missed punch → **Regularization request** (forgot punch, on duty, WFH) → Manager approves
3. Month-end → HR **locks** attendance → goes to Payroll

**Screens:** Employee monthly calendar · Manager team view · HR muster report · Shift roster (if rotating shifts)

---

### 4.6 Leave Management

**Setup (HR):**
- Leave types common in India: Casual (CL), Sick (SL), Earned/Privileged (EL/PL), Loss of Pay (LOP), Comp-Off, Maternity (26 weeks as per Maternity Benefit Act), Paternity, Bereavement
- Rules per type: yearly quota, monthly/yearly credit, carry-forward limit, encashment, half-day allowed, notice period, document required (e.g., medical cert for > 2 SL), allowed in probation, **sandwich rule**
- Rules can differ by branch, grade, gender

**Flow:**
1. Employee checks balance → applies (dates, type, reason)
2. Manager notified → approves/rejects (via Approval Engine)
3. Balance updated; attendance and team calendar updated automatically
4. Cancellation (approved leave cancellation needs approval)

**Extras:** Team leave calendar · Comp-off credit for working on holidays · Opening balance upload · Year-end processing (carry forward / lapse / encash)

---

### 4.7 Payroll (Phase 2)

**Setup:**
- Salary components – Earnings: Basic, HRA, Special Allowance, Conveyance, Bonus. Deductions: PF, ESI, Professional Tax, TDS, Labour Welfare Fund, Loan recovery
- Salary structures per grade using formulas (e.g., HRA = 40% / 50% of Basic)
- CTC assignment → automatic component breakup

**Monthly Payroll Run:**
1. Lock attendance & leave → paid days, LOP days
2. Add one-time inputs (bonus, incentive, arrears, reimbursements, loan EMIs)
3. **Calculate**
4. HR/Finance **review** (register + variance vs last month; big changes flagged)
5. **Management approval**
6. **Lock** payroll
7. **Payslips** generated (PDF) and emailed
8. **Bank transfer file** generated
9. **Statutory reports** – PF ECR, ESI, PT, TDS (24Q)

**Also:** Investment declarations & proof submission · Form 16 · Salary revision with arrears · **Full & Final Settlement** (last salary + leave encashment + gratuity − notice recovery − asset dues)

> Run new payroll **in parallel with the current method for 2–3 months** before going live.

---

### 4.8 Performance Management (Goals + KPI + Appraisal) – Phase 3

- **KPI** = standard measurement for a role (e.g., Sales: revenue closed)
- **Goal / OKR** = specific target for a period (e.g., close ₹50 lakh in Q1)
- **Appraisal** = review process rating performance against KPIs and goals

**Setup:** KPI library per designation · Rating scale (1–5) · Cycle (annual/half-yearly/quarterly) · Weightage (e.g., Goals 60% + KPI 20% + Competencies 20%)

**Flow:**
1. Goal setting (company → team → individual) → Manager approves
2. Periodic check-ins (progress %, feedback)
3. Self-review
4. Manager review
5. Optional 360° feedback
6. Calibration / normalization by HR & Management (optional bell curve)
7. Final approval by Management
8. Outcome → increment, promotion, PIP → auto-generated letters

---

### 4.9 Asset Management (Phase 2)
- Inventory: asset ID, type, serial no., purchase date, cost, vendor, warranty, condition
- Assign to employee → digital acknowledgement
- Asset requests → Manager approves → IT/Admin assigns
- Return, damage, loss, maintenance log
- **Linked to Exit clearance**; missing assets recovered in F&F
- Reports: assets per employee, free stock, warranty expiry, depreciation

---

### 4.10 Expense & Reimbursement incl. Petty Cash (Phase 2)

**Reimbursement:** Employee submits claim + bill photo → Manager approves → Finance verifies → paid with salary or separately. Limits per grade per category (travel, food, fuel, internet, client meeting).

**Petty Cash:**
- Each branch has a **custodian** with a cash float (e.g., ₹20,000)
- Custodian records each expense with bill, category, purpose
- Top-up request → Finance approves
- Monthly reconciliation: Opening + Top-ups − Expenses = Closing cash

**Advances:** Travel advance → settled against actual bills.

---

### 4.11 Onboarding (Phase 2)
1. **Pre-boarding:** candidate portal to fill details and upload documents (ID, education, previous payslips, bank, photo) → HR verifies
2. **Checklist tasks** auto-assigned: IT (email, laptop) · Admin (seat, ID card) · HR (appointment letter, policy acknowledgement, payroll setup) · Manager (buddy, first-week plan)
3. **Day 1:** welcome email, induction, welcome announcement, added to org chart
4. **Probation tracking:** reminder before end → manager review → **confirmation letter** or extension

---

### 4.12 Exit / Offboarding (Phase 2)
1. Employee submits resignation (reason, preferred last day)
2. Manager discusses and accepts
3. HR approves → notice period calculated (buyout / early release options)
4. **Clearance checklist**: IT, Admin, Finance, Manager (knowledge transfer)
5. Exit interview form → feeds attrition reports
6. **Full & Final Settlement** in Payroll
7. **Relieving & Experience letters** generated
8. Last day → login access disabled automatically, status = Exited (data retained)

Also supports Termination, Retirement, Absconding.

---

### 4.13 Policy Management
- Upload or write policies (Leave, Travel, Code of Conduct, IT Security, POSH…)
- **Version history**
- Target audience (all / branch / department)
- **Mandatory "I have read and agree"** acknowledgement + pending report + reminders
- Searchable; used later as knowledge source for HR Bot

---

### 4.14 Announcements & Chat

**Announcements (Phase 1):**
- Posted by HR/Management (configurable)
- Target: all / branch / department
- Attachments, pin, schedule, read count, reactions, optional comments
- Auto posts: new joiners, birthdays, work anniversaries, promotions

**Chat (Phase 4):**
- 1-to-1, group, auto department groups, file sharing, online status, read receipts
- Built with **Spring WebSocket (STOMP)**
- Building good chat is a big effort – keep it for later

---

### 4.15 Help Desk (Phase 2)
- Ticket: category (HR, Payroll, IT, Admin, Finance), subject, description, attachment
- Auto-assignment by category
- **SLA** (e.g., 48 hrs) → escalation if breached
- Status: Open → In Progress → Waiting for Employee → Resolved → Closed
- Satisfaction rating · Knowledge base / FAQ
- Reports: volume, resolution time, SLA breaches

---

### 4.16 HR Bot (Phase 4)
1. **Answer questions** from policies and FAQs using an AI model + your documents (RAG)
2. **Do actions** with the employee's own data ("What's my leave balance?", "Apply CL for tomorrow", "Download last payslip")
- Must follow the **same permissions** as the user
- If it can't answer → offer to create a Help Desk ticket
- Show the source policy for each answer

---

### 4.17 Reports & Dashboards

**Dashboards per role:**
- **Employee:** today's attendance, leave balance, holidays, announcements, birthdays, pending tasks
- **Manager:** team in/out today, pending approvals, team goals
- **HR:** headcount, joiners/leavers, pending onboarding/exit, tickets, payroll status
- **Management:** headcount trend, attrition %, payroll cost trend, department cost, performance distribution

**Reports (filter by date, branch, department, employee; Weekly / Monthly / Yearly):**

| Area | Reports |
|---|---|
| Attendance | Daily muster, late comers, absentees, overtime, monthly summary |
| Leave | Balance, leave taken by type, trends, LOP |
| Payroll | Salary register, bank statement, statutory reports, CTC, cost by department |
| Performance | Rating distribution, goal completion, pending reviews |
| Employee | Headcount, joiners/leavers, attrition, birthdays, probation due, documents expiring |
| Assets & Expense | Allocation, expense by category, petty cash reconciliation |
| Help Desk | Tickets by category, SLA breaches |

**Features:** Export to Excel/PDF · Scheduled email reports · Custom report builder (later)

---

## 5. Tech Stack

### 5.1 Backend – Java + Spring Boot

| Purpose | Technology |
|---|---|
| Language | **Java 21 LTS** (or newer LTS) |
| Framework | **Spring Boot** (latest stable version) |
| Build tool | **Maven** |
| REST APIs | Spring Web (Spring MVC) |
| Security / Login | **Spring Security** (session-based login with HttpOnly cookie + CSRF protection) |
| Database access | **Spring Data JPA** (Hibernate) |
| DB migrations | **Flyway** (all table changes as versioned SQL scripts) |
| Validation | Jakarta Bean Validation (`@NotNull`, `@Email`, etc.) |
| DTO mapping | **MapStruct** |
| Boilerplate reduction | **Lombok** |
| Excel import/export | **Apache POI** |
| PDF (payslips, letters) | **OpenPDF** or **Flying Saucer** (HTML → PDF) |
| Email | Spring Mail + **Thymeleaf** templates for emails |
| Scheduled jobs | Spring `@Scheduled` (leave credit, reminders, birthday posts) |
| Real-time (later chat) | Spring WebSocket (STOMP) |
| API documentation | **springdoc-openapi** (Swagger UI) |
| Logging | SLF4J + Logback |
| Testing | **JUnit 5**, Mockito, **Testcontainers** (real PostgreSQL in tests) |
| Monitoring | Spring Boot Actuator |

### 5.2 Frontend – HTML, CSS, JavaScript

| Purpose | Technology |
|---|---|
| Pages | Plain **HTML5** (one HTML page per screen – multi-page app) |
| Styling | **CSS3** (own design system using CSS variables). Optional: **Bootstrap 5** to save time on layout, forms, modals |
| Logic | **Vanilla JavaScript (ES6 modules)**, `fetch()` for API calls |
| Hosting | Served as static files by Spring Boot (`src/main/resources/static`) or by Nginx |

**Small helper libraries (optional, no framework needed):**

| Need | Library |
|---|---|
| Charts (dashboards) | Chart.js |
| Calendars (leave, holidays, attendance) | FullCalendar |
| Data tables (sort, filter, paginate) | Tabulator (no jQuery needed) |
| Org chart | d3-org-chart |
| Date picker | Flatpickr |
| Icons | Bootstrap Icons / Font Awesome |
| Alerts/toasts | SweetAlert2 or your own small component |

**Reusable frontend building blocks to create first** (so every page is fast to build):
- `api.js` – one wrapper around `fetch()` (base URL, JSON, CSRF token, error handling, redirect to login on 401)
- `auth.js` – current user, roles, permission check to show/hide menus
- `layout.js` – common sidebar, header, notification bell injected into every page
- `table.js` – generic list with search, sort, pagination
- `form.js` – read/fill form, show validation errors
- `ui.js` – modal, toast, loader, confirm dialog
- `utils.js` – date formatting (IST), currency (₹, Indian number format)

### 5.3 Database
- **PostgreSQL** (latest stable version)
- Schema managed only through **Flyway** migrations

### 5.4 DevOps / Tools

| Purpose | Tool |
|---|---|
| Version control | Git + GitHub |
| Task board | GitHub Projects or Trello |
| CI (build + tests) | GitHub Actions |
| Packaging | Docker (app + PostgreSQL via Docker Compose) |
| Server | One Linux VPS (Ubuntu) – AWS Lightsail / DigitalOcean / Indian cloud provider |
| Reverse proxy + HTTPS | Nginx + Let's Encrypt (free SSL) |
| Backups | Daily `pg_dump` + uploaded files, copied to off-server storage |
| IDE | IntelliJ IDEA (Community) / VS Code |
| API testing | Postman or Swagger UI |

### 5.5 Why session login (not JWT) for this project
Frontend and backend are served from the **same domain**, so Spring Security's session with an **HttpOnly cookie** is simpler and safer than storing JWT tokens in the browser's localStorage. Add CSRF protection (Spring Security sends a CSRF token; `api.js` attaches it to every POST/PUT/DELETE).

---

## 6. Architecture & Project Structure

### 6.1 Architecture: Modular Monolith
- **One** Spring Boot application, **one** PostgreSQL database, **one** server
- Each HR module is a separate **package** (folder) with its own controller, service, repository, entities
- Modules talk to each other only through **service classes**, not each other's repositories
- **No microservices** – too much overhead for a solo developer

```
Browser (HTML/CSS/JS)
        │  fetch() JSON over HTTPS
        ▼
Nginx (HTTPS) ──► Spring Boot App (REST APIs + static files)
                        │
                        ├── Spring Security (login, roles, permissions)
                        ├── Modules (auth, org, employee, attendance, leave, ...)
                        └── Common (audit, notifications, approvals, files)
                        │
                        ▼
                   PostgreSQL         File storage (documents, photos)
```

### 6.2 Backend package structure (package-by-module)

```
hrms/
├── pom.xml
├── Dockerfile
├── docker-compose.yml
└── src/
    ├── main/
    │   ├── java/com/company/hrms/
    │   │   ├── HrmsApplication.java
    │   │   ├── common/                 # shared code
    │   │   │   ├── config/             # security, web, jackson configs
    │   │   │   ├── entity/             # BaseEntity (id, audit columns, soft delete)
    │   │   │   ├── exception/          # global exception handler, error responses
    │   │   │   ├── security/           # permission checks, data scope
    │   │   │   ├── audit/              # audit log
    │   │   │   ├── notification/       # in-app + email
    │   │   │   ├── approval/           # approval workflow engine
    │   │   │   ├── file/               # upload/download
    │   │   │   └── util/
    │   │   ├── auth/                   # login, users, roles, permissions
    │   │   ├── organization/           # company, branch, department, designation, grade, shift
    │   │   ├── employee/               # employee master, profile, directory, org chart
    │   │   ├── holiday/
    │   │   ├── attendance/
    │   │   ├── leave/
    │   │   ├── announcement/
    │   │   ├── policy/
    │   │   ├── dashboard/
    │   │   ├── report/
    │   │   └── payroll/ ... (later modules)
    │   └── resources/
    │       ├── application.yml
    │       ├── application-dev.yml
    │       ├── application-prod.yml
    │       ├── db/migration/           # Flyway: V1__init.sql, V2__..., etc.
    │       ├── templates/              # Thymeleaf: pages (rendered by *PageController, clean URLs) + emails
    │       │   ├── fragments/          # layout.html – shared head, sidebar/header placeholders, toasts
    │       │   ├── auth/               # login.html, forgot-password.html, reset-password.html, change-password.html
    │       │   ├── dashboard/          # dashboard.html  →  /dashboard
    │       │   ├── employees/          # list.html, form.html, view.html  →  /employees, …
    │       │   ├── settings/           # company-setup.html, roles.html  →  /settings/…
    │       │   └── email/              # email templates
    │       └── static/                 # FRONTEND assets (no pages)
    │           ├── css/
    │           │   ├── variables.css   # colors, spacing, fonts
    │           │   ├── base.css
    │           │   ├── layout.css
    │           │   └── components.css
    │           ├── js/
    │           │   ├── core/           # api.js, auth.js, layout.js, table.js, form.js, ui.js, utils.js
    │           │   └── pages/          # one JS file per page
    │           ├── lib/                # third-party libs (Chart.js, FullCalendar, ...)
    │           └── images/
    └── test/java/com/company/hrms/     # unit + integration tests
```

**Inside each module package** (example: `leave/`):
```
leave/
├── controller/   LeaveController.java          # REST endpoints
│                 LeavePageController.java      # @Controller: renders the leave pages (no logic)
├── service/      LeaveService.java             # business logic
├── repository/   LeaveRequestRepository.java   # Spring Data JPA
├── entity/       LeaveType.java, LeaveRequest.java, LeaveBalance.java
├── dto/          LeaveApplyRequest.java, LeaveResponse.java
└── mapper/       LeaveMapper.java              # MapStruct
```

### 6.3 API conventions
- Base path: `/api/v1/...` e.g. `GET /api/v1/employees`, `POST /api/v1/leave/requests`
- JSON in/out, use DTOs (never return entities directly)
- Pagination: `?page=0&size=20&sort=name,asc`
- One standard error format: `{ "status": 400, "message": "...", "errors": { "field": "msg" } }`
- Permissions on endpoints: `@PreAuthorize("hasAuthority('employee.edit')")` + data-scope check in service

---

## 7. Key Design Decisions (Decide Before Coding)

| Decision | Rule |
|---|---|
| **User vs Employee** | Separate tables. `users` = login. `employees` = HR data. Linked 1-to-1 |
| **Multiple branches** | `branch_id` on employees, holidays, shifts, policies **from day one** |
| **Night shift** | Attendance date = **shift start date**. Shift has `crosses_midnight` flag |
| **Time zone** | Store timestamps in UTC (`TIMESTAMPTZ`), display in IST (Asia/Kolkata) |
| **Financial year** | April–March (leave year, payroll, tax) |
| **History** | Job changes (department, designation, manager, salary) stored with `effective_from` dates – never overwrite |
| **No hard delete** | Soft delete (`is_deleted` / status). HR data must be retained |
| **Employee code** | Fixed format, e.g., `EMP0001` |
| **Money** | `NUMERIC(12,2)` in DB, `BigDecimal` in Java – **never** `double` |
| **Sensitive data** | Encrypt bank account, Aadhaar, PAN at rest; mask on screen (e.g., `XXXX-XXXX-1234`) |
| **Permissions** | Always enforced in backend |

---

## 8. Database Conventions & First Tables

### 8.1 Conventions
- Table and column names in `snake_case`, plural table names (`employees`)
- Primary key: `id BIGSERIAL` (or `BIGINT GENERATED ALWAYS AS IDENTITY`)
- Every table has audit columns: `created_at`, `created_by`, `updated_at`, `updated_by`
- Soft delete: `is_deleted BOOLEAN DEFAULT FALSE` (or `status`)
- Foreign keys always defined; indexes on foreign keys and frequently searched columns
- Enums stored as `VARCHAR` with check constraints (easier than PostgreSQL enums to change)
- All changes via Flyway: `V1__auth_tables.sql`, `V2__organization_tables.sql`, ...

### 8.2 Tables for Steps 1–5 (base)

**Auth & Access**
- `users` – id, username/email, password_hash, employee_id, is_active, failed_attempts, locked_until, last_login_at
- `roles` – id, code (EMPLOYEE, MANAGER, HR, MANAGEMENT, SUPER_ADMIN), name
- `permissions` – id, code (`employee.view`, `leave.approve`…), module, description
- `role_permissions` – role_id, permission_id, data_scope (SELF/TEAM/DEPARTMENT/BRANCH/ALL)
- `user_roles` – user_id, role_id
- `password_reset_tokens` – user_id, token_hash, expires_at, used

**Organization**
- `company` – name, logo, address, PAN, TAN, GSTIN, PF/ESI codes
- `branches` – code, name, address, state (needed for Professional Tax), timezone
- `departments` – name, parent_department_id, head_employee_id
- `designations` – name
- `grades` – code, name, level
- `employment_types` – Permanent, Probation, Contract, Intern
- `shifts` – name, start_time, end_time, crosses_midnight, grace_minutes, full_day_minutes, half_day_minutes, branch_id
- `weekly_off_rules` – branch_id / shift_id, day_of_week, week_numbers (e.g., 2nd & 4th Saturday)

**Employee**
- `employees` – employee_code, first/middle/last name, gender, dob, personal & official email, phone, photo, joining_date, confirmation_date, status, branch_id, department_id, designation_id, grade_id, shift_id, employment_type_id, reporting_manager_id
- `employee_job_history` – employee_id, change_type, old/new values, effective_from
- `employee_addresses`, `employee_bank_details`, `employee_statutory_ids` (PAN, Aadhaar, UAN, ESIC)
- `employee_education`, `employee_experience`, `employee_family`, `employee_emergency_contacts`, `employee_documents`, `employee_skills`
- `profile_change_requests` – employee_id, section, old_data (JSONB), new_data (JSONB), status

**Common**
- `audit_logs` – entity_name, entity_id, action, old_value (JSONB), new_value (JSONB), user_id, ip, created_at
- `notifications` – user_id, title, message, link, is_read, created_at
- `email_queue` (optional) – to, subject, body, status, retries
- `files` – original_name, stored_path, content_type, size, uploaded_by
- `approval_workflows`, `approval_workflow_steps`, `approval_requests`, `approval_actions` (Step 7)

---

## 9. Development Roadmap – Step by Step

> Estimates are for **one developer**. Each step ends with something **working and deployed**.

### Dependency order
```
Login & Roles
     │
Company Setup (Branches, Departments, Designations, Shifts)
     │
Employee Records ──► Profile / Directory / Org Chart
     │
Approvals + Notifications (reusable)
     │
Holidays ──► Attendance ──► Leave
                   │          │
                   └────┬─────┘
                        ▼
                    Payroll (Phase 2)
```

---

### PHASE 1 – The Base (≈ 3.5–4.5 months)

#### Step 0 – Project Setup (1 week)
- Install Java 21, Maven, PostgreSQL, IntelliJ/VS Code, Docker, Git
- Create Spring Boot project (dependencies: Web, Security, Data JPA, Validation, PostgreSQL Driver, Flyway, Lombok, Mail, Thymeleaf, Actuator)
- `application-dev.yml` / `application-prod.yml` profiles
- Docker Compose for PostgreSQL
- `BaseEntity`, global exception handler, standard API response format
- Frontend base: `css/variables.css`, `layout.js`, `api.js`, `ui.js`; empty login + dashboard pages
- GitHub repo + GitHub Actions (build + test on every push)
- **Done when:** app runs locally, connects to PostgreSQL, Flyway runs, a blank dashboard page loads

#### Step 1 – Login & User Accounts (1–2 weeks)
- Login (**username** + password only, BCrypt hashing; exception: the first admin's email `HRMS_ADMIN_EMAIL` also signs in the built-in Super Admin). The email is only where invitations, password links and OTPs go – several accounts may share one email (one person can hold several accounts).
- Logout, session timeout, account lock after 5 failed attempts
- Forgot password → email reset link → reset password
- Change password, force change on first login
- **Done when:** user can log in/out and reset password via email

#### Step 2 – Roles & Permissions (1–2 weeks)
- Roles, permissions, role-permission mapping with data scope
- Super Admin screen to tick permissions per role
- Multiple roles per user
- Backend `@PreAuthorize` checks + data-scope filter
- Frontend menu shows only allowed items
- **Done when:** an Employee cannot access HR APIs even by calling the URL directly

#### Step 3 – Company Setup / Master Data (1–2 weeks)
- CRUD screens: Company, Branches, Departments, Designations, Grades, Employment Types, **Shifts (Day & Night)**, Weekly-off rules
- **Done when:** HR sets up full company structure from the UI

#### Setup & Config (inserted Dec 2026, before Step 4 finishes) ✔
- Config menu: 7 separate master pages with their own permissions (V008)
- Setup roles + page ceiling + Setup area with Company, Users, Roles (V009, V010)
- Employee "Assign User": employee records point at an existing account by username

#### Step 4 – Employee Master (2–3 weeks) ⭐ most important
- Add/Edit employee with tabs (Personal, Job, Contact, Bank, Statutory, Education, Experience, Family, Emergency, Documents)
- **Assign User** field: username of an account created in Setup → Users (no automatic login; the account's welcome email lets the person choose a password). An employee who exits has the account deactivated.
- **Bulk Excel import (Apache POI)** with row-wise errors
- Employee list: search, filters, Excel export
- Job history with effective dates
- **Done when:** all ~200 real employees are loaded with correct managers and shifts
- **Built (06-Dec-2026):** list + Add + employee page (Overview · Personal · Contact & Address · Job & history · Bank & IDs · Emergency · Background · HR notes), Exit / Re-join (switches the user account off / on), Excel export, Excel import (template with drop-downs; check report by row/column; nothing saved unless every row is valid; new employees only; managers by employee code, also within the file). Education / Experience / Family / Documents tabs: later (Documents needs the file module).

#### Step 5 – Audit Log & Notifications (1 week)
- Audit log via JPA entity listener / Hibernate Envers / AOP – automatic for all modules
- Notification service (in-app bell + email using Thymeleaf templates), async sending
- **Done when:** changes appear in audit log; notification arrives in bell + email

#### Step 6 – Self-Service: My Profile, Directory, Org Chart (1–2 weeks)
- My Profile (view + change requests)
- Employee Directory (public fields only)
- Org Chart (d3-org-chart) from reporting manager data
- **Done when:** employees log in, view profile, find colleagues, browse org chart
- 🎯 **First demo to HR & Management**

#### Step 7 – Approval Workflow Engine (1–2 weeks)
- Workflow definitions per request type, multi-level steps
- Approve / Reject / Send Back with comments
- "My Requests" and "Pending My Approvals" screens
- Profile change requests now use this engine
- **Done when:** profile change requests go through approvals with notifications

#### Step 8 – Holiday Management (3–5 days)
- Branch-wise yearly holiday calendar (FullCalendar)
- Mandatory + optional holidays with selection limit
- **Done when:** employees see holidays and pick optional ones

#### Step 9 – Attendance (Manual) (3–4 weeks)
- Web Clock In / Clock Out
- HR manual entry / correction
- **Excel/CSV upload of Matrix device punch export**
- Daily status calculation engine (shift rules, grace, late marks, half-day, weekly off, holidays)
- **Night-shift logic** (punch after midnight → previous day's shift)
- Regularization requests via Approval Engine
- Employee calendar, Manager team view, HR muster report
- Shift roster (if rotating Day/Night)
- Month-end lock
- **Unit tests for attendance calculation**
- **Done when:** a full month for 200 employees gives a correct muster report

#### Step 10 – Leave Management (3–4 weeks)
- Leave types + rules (quota, credit, carry forward, encashment, half-day, sandwich, documents)
- Opening balance Excel upload
- Apply / cancel / approve via Approval Engine
- Balance, history, team leave calendar
- Auto-update attendance on approval
- Scheduled jobs: monthly credit, year-end processing
- **Unit tests for leave balance logic**
- **Done when:** leave lifecycle works end-to-end with correct balances

#### Step 11 – Announcements & Policies (1–2 weeks)
- Announcements (targeted, pinned, read count), auto birthday/anniversary posts
- Policies with versions + "I have read and agree" + pending report
- **Done when:** HR posts announcements and tracks policy acknowledgements

#### Step 12 – Dashboards & Basic Reports (1–2 weeks)
- Role-based dashboards (Chart.js)
- Reports: Employee list, Attendance muster, Late comers, Leave balance, Leave taken, Headcount – all exportable to Excel
- **Done when:** each role sees a useful home page; HR downloads reports

#### 🚀 Phase 1 Go-Live
1. Pilot with one department (2–3 weeks)
2. Fix issues
3. Roll out to all employees
4. Run in parallel with old process for 1 month

---

### PHASE 2 – Money & Employee Lifecycle
- Payroll (PF, ESI, PT, TDS, LWF, payslips, bank file, statutory reports, Form 16)
- Loans & Salary Advances
- Expense & Reimbursement + Petty Cash
- Onboarding
- Exit + Full & Final Settlement
- Asset Management
- Letters & Document Generation
- Help Desk

### PHASE 3 – Growth & People
- Performance Management (Goals, KPI, Appraisal)
- Recruitment (ATS)
- Training / LMS
- Employee Engagement (surveys, kudos)
- Grievance / POSH
- Advanced Reports (scheduled, custom builder)

### PHASE 4 – Smart & Connected
- HR Bot (AI)
- Chat (Spring WebSocket)
- Matrix biometric device integration
- Mobile app / PWA (GPS attendance)
- Integrations (accounting software, Google/Microsoft login)

---

## 10. Testing, Deployment & Security

### 10.1 Testing
- **Unit tests (JUnit 5 + Mockito)** for calculation logic: attendance status, leave balances, (later) payroll
- **Integration tests (Testcontainers + PostgreSQL)** for critical APIs
- Manual testing checklist per step (you are the tester – write it down)
- Keep a **test dataset** (sample employees, shifts, holidays) loaded via script

### 10.2 Environments
| Environment | Purpose |
|---|---|
| **Local (dev)** | Your machine with Docker PostgreSQL |
| **Staging / UAT** | Same server or small VPS; HR tests here before release |
| **Production** | Live system |

### 10.3 Deployment
1. GitHub Actions builds the JAR / Docker image and runs tests
2. Deploy Docker container to VPS (Docker Compose: app + PostgreSQL, or managed PostgreSQL)
3. Nginx in front with HTTPS (Let's Encrypt)
4. Flyway runs migrations automatically on startup
5. Daily backups of database + uploaded files to off-server storage; **test restoring a backup** once a month

### 10.4 Security Checklist
- HTTPS only
- BCrypt password hashing, password policy, account lock
- Session timeout, HttpOnly + Secure cookies, CSRF protection
- Backend permission checks on every API + data-scope filtering
- Encrypt sensitive fields (bank account, Aadhaar, PAN); mask on screen
- Validate all inputs; escape output in HTML (avoid XSS – use `textContent` not `innerHTML` for user data)
- File upload checks (type, size), store outside web root
- Audit log for sensitive changes
- Follow **India's Digital Personal Data Protection (DPDP) Act, 2023** – collect only needed data, inform employees, restrict access
- Keep Aadhaar handling minimal (store masked where possible)

---

## 11. Tips for Working Solo

1. **Don't aim for perfect in version 1.** Build simple → release → improve.
2. **Build reusable pieces first** (api.js, table.js, form.js, approval engine, notification service). Every later module becomes faster.
3. **Use ready-made libraries** (Chart.js, FullCalendar, Tabulator, d3-org-chart, Apache POI) – don't reinvent.
4. **Automated tests only where the maths is** – attendance, leave, payroll.
5. **Weekly rhythm:** Monday plan → build → Friday deploy to staging + demo to an HR person.
6. **Backups before go-live.** Losing HR data is the worst outcome.
7. **Involve HR early** – they are your real customer and tester.
8. **Use an AI coding assistant** for repetitive CRUD screens, DTOs, and SQL migrations.
9. **Keep a simple backlog** (GitHub Projects): To Do → In Progress → Testing → Done.
10. **Write short notes** (README / docs folder) on decisions and setup – your future self is your team.

---

## 12. Inputs Needed from HR

Collect these **now** – they are needed in Steps 3, 4, 9 and 10:

- [ ] Employee master data in Excel (all ~200 employees, with reporting managers)
- [ ] List of departments, designations, grades
- [ ] Shift timings (Day & Night), grace period, late-mark rules, half-day rules, weekly offs
- [ ] Holiday list for the current year (mandatory + optional)
- [ ] Leave policy document (types, quotas, carry forward, encashment, sandwich rule)
- [ ] Current leave balances of all employees
- [ ] Sample Matrix device attendance export file (Excel/CSV)
- [ ] Existing policies (Code of Conduct, Travel, IT, POSH)
- [ ] Letter formats (offer, appointment, confirmation, relieving, experience) – for Phase 2
- [ ] Salary structure & sample payslip – for Phase 2

---

*Next step after this document: design the detailed database schema (Flyway SQL scripts) for Steps 1–4 and set up the Spring Boot starter project.*
