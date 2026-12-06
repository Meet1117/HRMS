# HRMS

In-house Human Resource Management System for one company in India (~200 employees, day + night shifts).
Modular monolith: **Java 21 + Spring Boot 4**, **PostgreSQL**, plain **HTML/CSS/JS** frontend served by Spring Boot.

| Document | What it covers |
|---|---|
| [CLAUDE.md](CLAUDE.md) | Short project rules + progress |
| [HRMS_Development_Plan.md](HRMS_Development_Plan.md) | Modules, roadmap (Steps 0–12), DB tables |
| [HRMS_Coding_Standards.md](HRMS_Coding_Standards.md) | Coding rules (mandatory) |
| [HRMS_UI_UX_Design_System.md](HRMS_UI_UX_Design_System.md) | Design tokens, components, layouts (mandatory for UI) |

---

## 1. Prerequisites

- **JDK 21** (`java -version` must show 21 – if you have several JDKs, set `JAVA_HOME` to 21)
- **Docker Desktop** (running) – for PostgreSQL and for the Testcontainers tests
- Git

Maven is **not** needed – use the wrapper `./mvnw`.

## 2. First-time setup

```bash
git clone https://github.com/Meet1117/HRMS.git
cd HRMS
cp .env.example .env
```

Edit `.env` and fill in at least the database values, for example:

```properties
DB_NAME=hrms
DB_USERNAME=hrms
DB_PASSWORD=<choose a password>
DB_PORT=5432            # use 5433 if a local PostgreSQL already uses 5432
DB_URL=jdbc:postgresql://localhost:5432/hrms   # port must match DB_PORT

# Encryption key for bank account, PAN, Aadhaar, passport (generate once: openssl rand -base64 32)
HRMS_ENCRYPTION_KEY=<base64 key>

# First admin – created on startup only while no user exists (must change password at first login)
HRMS_ADMIN_EMAIL=it-admin@yourcompany.in
HRMS_ADMIN_INITIAL_PASSWORD=<8–64 chars, upper + lower + number + special>
```

> ⚠️ **Back up `HRMS_ENCRYPTION_KEY` somewhere safe.** Sensitive employee data is encrypted with it;
> if the key is lost, that data cannot be recovered. Never commit it, and use a different key per environment.

In dev, **delete the empty `MAIL_*` and `HRMS_BASE_URL` lines** – the dev profile then uses
Mailpit and `http://localhost:8080`. `.env` is git-ignored. Never commit it.

## 3. Run locally (dev)

```bash
docker compose up -d db mailpit                           # PostgreSQL + Mailpit (dev mail catcher)
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev     # start the app (Flyway migrates on startup)
```

Open:

| URL | What |
|---|---|
| http://localhost:8080/ | Redirects to the dashboard (or the login page when signed out) |
| http://localhost:8080/login | Sign in (username `admin`, or the `HRMS_ADMIN_EMAIL` address, + password) |
| http://localhost:8080/dashboard | App shell + component demos (needs sign-in) |
| http://localhost:8025 | Mailpit – every email the app sends in dev (e.g. password reset) |
| http://localhost:8080/actuator/health | Health check (`{"status":"UP"}`) |
| http://localhost:8080/swagger-ui.html | API docs (dev profile only) |

**No Docker Compose DB?** `TestHrmsApplication` (in `src/test`) starts the app with a throw-away
Testcontainers PostgreSQL: `./mvnw spring-boot:test-run`.

Pages have clean URLs (no `.html`): Thymeleaf templates in `src/main/resources/templates/`, served by
`*PageController` classes. Old `.html` URLs (bookmarks, already-sent email links) redirect permanently.

Stop the database: `docker compose down` (data is kept in the `hrms-db-data` volume;
`docker compose down -v` deletes it).

### Sign-in rules (Step 1)

- Sign in with the **username** only (case-insensitive) – the one exception is `HRMS_ADMIN_EMAIL`, which also signs in the built-in Super Admin (`admin`); "Forgot password" also asks for the username. Several accounts may share one email. Session ends after 30 minutes idle.
- 5 wrong passwords in a row → account locked for 15 minutes (or until a password reset).
- Passwords: 8–64 characters with upper, lower, number and special character; not one of the last 3.
- First sign-in (and the bootstrapped admin) must change the password before using the app.
- Forgot password emails a single-use link valid for 30 minutes; changing/resetting a password signs out other sessions.

### Roles & permissions (Step 2)

- Roles: **Employee, Manager, HR, Management, Super Admin**. Everyone has Employee; other roles add to it.
- Permission codes (`leave.approve`, `employee.view`…) are seeded in `V004__seed_roles_and_permissions.sql`;
  change what each role can do at **Admin → Roles & Permissions** (`/settings/roles`).
  Changes apply on each user's next click. Super Admin always has every permission.
- Scoped permissions carry a data scope: `SELF < TEAM < DEPARTMENT < BRANCH < ALL` (widest role wins).

**Dev-only test users** (created by `db/dev/R__dev_test_users.sql`, loaded only with the `dev` profile),
all with password `Dev#Pass2026`:

| Username | Roles |
|---|---|
| `employee` | Employee |
| `manager` | Employee + Manager |
| `hr` | Employee + HR |
| `management` | Employee + Management |

The Super Admin is the `admin` account from `HRMS_ADMIN_*` in `.env`.

### Company setup (Step 3)

**Admin → Company Setup** (`/settings/company-setup`) has one tab per master: Company,
Branches, Departments, Designations, Grades, Employment Types, Shifts, Weekly Offs.
HR (`organization.manage`) can add, edit and deactivate; Management (`organization.view`) sees it read-only.

- Masters are never deleted – **Deactivate** hides them from new selections and keeps history.
- Codes are stored upper-case and must be unique (also among inactive records).
- **Shifts:** a shift that ends before it starts is a night shift (`crosses_midnight` is worked out
  automatically). Its attendance date is the date it starts (`ShiftTimeResolver`).
- **Weekly offs:** per branch, optionally per shift, every week or e.g. the 2nd & 4th Saturday.
  When a shift has its own rules they **replace** the branch rules for that shift.

## 4. Tests

```bash
./mvnw test           # unit tests (*Test) + Testcontainers integration tests (*IT) – Docker must be running
./mvnw clean verify   # full build, same as CI
```

Integration tests use a real PostgreSQL in Docker (never H2).

## 5. Run as a container (prod profile)

```bash
# needs all values in .env, including MAIL_* and HRMS_BASE_URL
docker compose --profile app up -d --build
```

In production the app runs behind **Nginx with HTTPS** (session cookies are `Secure`).

## 6. Profiles & configuration

| File | Used for |
|---|---|
| `application.yml` | Shared settings (Flyway, JPA `validate`, session, actuator, logging) |
| `application-dev.yml` | Local dev: reads `.env`, Swagger on, debug logging |
| `application-prod.yml` | Production: everything from env vars, JSON logs, secure cookies |

All secrets come from **environment variables** – see `.env.example` for the names.

## 7. Project layout

```
src/main/java/com/meetech/hrms/
  common/      config, entity (BaseEntity), exception, security, web, setting, util, …
  auth/ organization/ employee/ holiday/ attendance/ leave/ … (one package per module)
src/main/resources/
  db/migration/        Flyway scripts – never edit an applied one, add a new one
  templates/email/     Thymeleaf email templates
  static/              Frontend: css/, js/core/, js/pages/, icons/, lib/ (pinned 3rd-party libs)
scripts/build-icon-sprite.py   Regenerates static/icons/tabler-sprite.svg
```

### Adding an icon

Icons come from a small sprite with only the icons we use. Add the name to `ICONS` in
`scripts/build-icon-sprite.py`, then follow the usage notes at the top of that script.

## 8. CI

GitHub Actions (`.github/workflows/ci.yml`) runs `./mvnw -B verify` on every push and pull request.
