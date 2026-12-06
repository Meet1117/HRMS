-- Step 3 – Company setup / master data.
-- Masters are never deleted: is_active = FALSE hides them from new selections but keeps history.
-- Codes are stored upper-case and stay reserved even when a record is deactivated.

CREATE TABLE company (
    id              BIGINT GENERATED ALWAYS AS IDENTITY,
    singleton       BOOLEAN      NOT NULL DEFAULT TRUE,      -- one company only (not multi-tenant)
    name            VARCHAR(150) NOT NULL,
    legal_name      VARCHAR(200),
    address_line1   VARCHAR(200),
    address_line2   VARCHAR(200),
    city            VARCHAR(100),
    state           VARCHAR(40),
    pincode         VARCHAR(6),
    pan             VARCHAR(10),
    tan             VARCHAR(10),
    gstin           VARCHAR(15),
    pf_code         VARCHAR(30),                             -- EPFO establishment code
    esi_code        VARCHAR(30),                             -- ESIC employer code
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by      BIGINT,
    updated_at      TIMESTAMPTZ,
    updated_by      BIGINT,
    version         BIGINT       NOT NULL DEFAULT 0,
    is_deleted      BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_company PRIMARY KEY (id),
    CONSTRAINT uk_company_singleton UNIQUE (singleton),
    CONSTRAINT ck_company_singleton CHECK (singleton)
);

CREATE TABLE branches (
    id              BIGINT GENERATED ALWAYS AS IDENTITY,
    code            VARCHAR(20)  NOT NULL,
    name            VARCHAR(100) NOT NULL,
    address_line1   VARCHAR(200),
    address_line2   VARCHAR(200),
    city            VARCHAR(100),
    state           VARCHAR(40)  NOT NULL,                  -- needed for Professional Tax (Phase 2)
    pincode         VARCHAR(6),
    timezone        VARCHAR(40)  NOT NULL DEFAULT 'Asia/Kolkata',
    is_active       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by      BIGINT,
    updated_at      TIMESTAMPTZ,
    updated_by      BIGINT,
    version         BIGINT       NOT NULL DEFAULT 0,
    is_deleted      BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_branches PRIMARY KEY (id),
    CONSTRAINT uk_branches_code UNIQUE (code)
);

CREATE TABLE departments (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY,
    code                  VARCHAR(20)  NOT NULL,
    name                  VARCHAR(100) NOT NULL,
    parent_department_id  BIGINT,
    head_employee_id      BIGINT,                           -- FK to employees added in Step 4
    is_active             BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by            BIGINT,
    updated_at            TIMESTAMPTZ,
    updated_by            BIGINT,
    version               BIGINT       NOT NULL DEFAULT 0,
    is_deleted            BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_departments PRIMARY KEY (id),
    CONSTRAINT uk_departments_code UNIQUE (code),
    CONSTRAINT fk_departments_departments FOREIGN KEY (parent_department_id) REFERENCES departments (id),
    CONSTRAINT ck_departments_parent_department_id CHECK (parent_department_id IS NULL OR parent_department_id <> id)
);
CREATE INDEX idx_departments_parent_department_id ON departments (parent_department_id);
CREATE INDEX idx_departments_head_employee_id ON departments (head_employee_id);

CREATE TABLE designations (
    id          BIGINT GENERATED ALWAYS AS IDENTITY,
    code        VARCHAR(20)  NOT NULL,
    name        VARCHAR(100) NOT NULL,
    is_active   BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by  BIGINT,
    updated_at  TIMESTAMPTZ,
    updated_by  BIGINT,
    version     BIGINT       NOT NULL DEFAULT 0,
    is_deleted  BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_designations PRIMARY KEY (id),
    CONSTRAINT uk_designations_code UNIQUE (code)
);

CREATE TABLE grades (
    id          BIGINT GENERATED ALWAYS AS IDENTITY,
    code        VARCHAR(20)  NOT NULL,
    name        VARCHAR(100) NOT NULL,
    level       INTEGER      NOT NULL,                      -- for ordering (e.g. G1 = 1)
    is_active   BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by  BIGINT,
    updated_at  TIMESTAMPTZ,
    updated_by  BIGINT,
    version     BIGINT       NOT NULL DEFAULT 0,
    is_deleted  BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_grades PRIMARY KEY (id),
    CONSTRAINT uk_grades_code UNIQUE (code),
    CONSTRAINT ck_grades_level CHECK (level >= 0)
);

CREATE TABLE employment_types (
    id          BIGINT GENERATED ALWAYS AS IDENTITY,
    code        VARCHAR(20)  NOT NULL,
    name        VARCHAR(100) NOT NULL,
    is_active   BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by  BIGINT,
    updated_at  TIMESTAMPTZ,
    updated_by  BIGINT,
    version     BIGINT       NOT NULL DEFAULT 0,
    is_deleted  BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_employment_types PRIMARY KEY (id),
    CONSTRAINT uk_employment_types_code UNIQUE (code)
);

CREATE TABLE shifts (
    id                BIGINT GENERATED ALWAYS AS IDENTITY,
    code              VARCHAR(20)  NOT NULL,
    name              VARCHAR(100) NOT NULL,
    branch_id         BIGINT,                               -- NULL = usable in every branch
    start_time        TIME         NOT NULL,
    end_time          TIME         NOT NULL,
    crosses_midnight  BOOLEAN      NOT NULL,                -- derived from the times (end before start)
    grace_minutes     INTEGER      NOT NULL DEFAULT 0,
    full_day_minutes  INTEGER      NOT NULL,                -- minimum worked minutes for a full day
    half_day_minutes  INTEGER      NOT NULL,                -- minimum worked minutes for a half day
    is_active         BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by        BIGINT,
    updated_at        TIMESTAMPTZ,
    updated_by        BIGINT,
    version           BIGINT       NOT NULL DEFAULT 0,
    is_deleted        BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_shifts PRIMARY KEY (id),
    CONSTRAINT uk_shifts_code UNIQUE (code),
    CONSTRAINT fk_shifts_branches FOREIGN KEY (branch_id) REFERENCES branches (id),
    CONSTRAINT ck_shifts_times CHECK (start_time <> end_time),
    CONSTRAINT ck_shifts_crosses_midnight CHECK (crosses_midnight = (end_time < start_time)),
    CONSTRAINT ck_shifts_minutes CHECK (grace_minutes >= 0 AND half_day_minutes > 0
                                        AND half_day_minutes < full_day_minutes)
);
CREATE INDEX idx_shifts_branch_id ON shifts (branch_id);

-- Weekly offs per branch, optionally per shift. When a shift has its own active rules, they REPLACE
-- the branch-level rules for that shift's employees (decided in Step 3).
CREATE TABLE weekly_off_rules (
    id            BIGINT GENERATED ALWAYS AS IDENTITY,
    branch_id     BIGINT       NOT NULL,
    shift_id      BIGINT,                                   -- NULL = branch-level rule
    day_of_week   VARCHAR(10)  NOT NULL,
    week_numbers  VARCHAR(15),                              -- NULL = every week; e.g. '2,4' = 2nd & 4th
    is_active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by    BIGINT,
    updated_at    TIMESTAMPTZ,
    updated_by    BIGINT,
    version       BIGINT       NOT NULL DEFAULT 0,
    is_deleted    BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_weekly_off_rules PRIMARY KEY (id),
    CONSTRAINT fk_weekly_off_rules_branches FOREIGN KEY (branch_id) REFERENCES branches (id),
    CONSTRAINT fk_weekly_off_rules_shifts FOREIGN KEY (shift_id) REFERENCES shifts (id),
    CONSTRAINT ck_weekly_off_rules_day_of_week CHECK (day_of_week IN
        ('MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY')),
    CONSTRAINT ck_weekly_off_rules_week_numbers CHECK (week_numbers IS NULL OR week_numbers ~ '^[1-5](,[1-5]){0,4}$')
);
CREATE INDEX idx_weekly_off_rules_branch_id ON weekly_off_rules (branch_id);
CREATE INDEX idx_weekly_off_rules_shift_id ON weekly_off_rules (shift_id);
-- One active rule per branch + shift (or branch-level) + weekday
CREATE UNIQUE INDEX uk_weekly_off_rules_branch_shift_day
    ON weekly_off_rules (branch_id, COALESCE(shift_id, 0), day_of_week)
    WHERE is_active AND NOT is_deleted;
