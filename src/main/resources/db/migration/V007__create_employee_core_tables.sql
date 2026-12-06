-- Step 4a – Employee master: core record, bank details, statutory IDs, job history.
-- Sensitive values (bank account, PAN, Aadhaar, passport) are stored ENCRYPTED (AES-256-GCM, done in
-- the application); *_hash columns are keyed HMACs used only to detect duplicates without decrypting.

CREATE TABLE employees (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY,
    employee_code        VARCHAR(20)  NOT NULL,          -- EMP0001 (generated) or the code from an import
    first_name           VARCHAR(100) NOT NULL,
    middle_name          VARCHAR(100),
    last_name            VARCHAR(100) NOT NULL,
    gender               VARCHAR(20)  NOT NULL,
    date_of_birth        DATE         NOT NULL,
    blood_group          VARCHAR(5),
    marital_status       VARCHAR(20),
    personal_email       VARCHAR(150),
    official_email       VARCHAR(150),
    mobile               VARCHAR(15),
    joining_date         DATE         NOT NULL,
    confirmation_date    DATE,
    status               VARCHAR(30)  NOT NULL,
    exit_date            DATE,
    -- Current job (the latest employee_job_history row; never edited directly)
    branch_id            BIGINT       NOT NULL,
    department_id        BIGINT       NOT NULL,
    designation_id       BIGINT       NOT NULL,
    grade_id             BIGINT,
    shift_id             BIGINT,
    employment_type_id   BIGINT       NOT NULL,
    reporting_manager_id BIGINT,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by           BIGINT,
    updated_at           TIMESTAMPTZ,
    updated_by           BIGINT,
    version              BIGINT       NOT NULL DEFAULT 0,
    is_deleted           BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_employees PRIMARY KEY (id),
    CONSTRAINT uk_employees_employee_code UNIQUE (employee_code),
    CONSTRAINT fk_employees_branches FOREIGN KEY (branch_id) REFERENCES branches (id),
    CONSTRAINT fk_employees_departments FOREIGN KEY (department_id) REFERENCES departments (id),
    CONSTRAINT fk_employees_designations FOREIGN KEY (designation_id) REFERENCES designations (id),
    CONSTRAINT fk_employees_grades FOREIGN KEY (grade_id) REFERENCES grades (id),
    CONSTRAINT fk_employees_shifts FOREIGN KEY (shift_id) REFERENCES shifts (id),
    CONSTRAINT fk_employees_employment_types FOREIGN KEY (employment_type_id) REFERENCES employment_types (id),
    CONSTRAINT fk_employees_employees FOREIGN KEY (reporting_manager_id) REFERENCES employees (id),
    CONSTRAINT ck_employees_gender CHECK (gender IN ('MALE', 'FEMALE', 'OTHER')),
    CONSTRAINT ck_employees_blood_group CHECK (blood_group IS NULL OR blood_group IN
        ('A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-')),
    CONSTRAINT ck_employees_marital_status CHECK (marital_status IS NULL OR marital_status IN
        ('SINGLE', 'MARRIED', 'DIVORCED', 'WIDOWED', 'SEPARATED')),
    CONSTRAINT ck_employees_status CHECK (status IN ('ACTIVE', 'PROBATION', 'NOTICE_PERIOD', 'EXITED')),
    CONSTRAINT ck_employees_reporting_manager_id CHECK (reporting_manager_id IS NULL OR reporting_manager_id <> id)
);
CREATE UNIQUE INDEX uk_employees_official_email ON employees (LOWER(official_email)) WHERE official_email IS NOT NULL;
CREATE INDEX idx_employees_branch_id ON employees (branch_id);
CREATE INDEX idx_employees_department_id ON employees (department_id);
CREATE INDEX idx_employees_designation_id ON employees (designation_id);
CREATE INDEX idx_employees_grade_id ON employees (grade_id);
CREATE INDEX idx_employees_shift_id ON employees (shift_id);
CREATE INDEX idx_employees_employment_type_id ON employees (employment_type_id);
CREATE INDEX idx_employees_reporting_manager_id ON employees (reporting_manager_id);
CREATE INDEX idx_employees_status ON employees (status);

-- One row per change, never edited: the job as it is FROM effective_from (a full snapshot).
CREATE TABLE employee_job_history (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY,
    employee_id          BIGINT       NOT NULL,
    effective_from       DATE         NOT NULL,
    change_type          VARCHAR(30)  NOT NULL,
    reason               VARCHAR(500),
    branch_id            BIGINT       NOT NULL,
    department_id        BIGINT       NOT NULL,
    designation_id       BIGINT       NOT NULL,
    grade_id             BIGINT,
    shift_id             BIGINT,
    employment_type_id   BIGINT       NOT NULL,
    reporting_manager_id BIGINT,
    status               VARCHAR(30)  NOT NULL,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by           BIGINT,
    updated_at           TIMESTAMPTZ,
    updated_by           BIGINT,
    version              BIGINT       NOT NULL DEFAULT 0,
    is_deleted           BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_employee_job_history PRIMARY KEY (id),
    CONSTRAINT fk_employee_job_history_employees FOREIGN KEY (employee_id) REFERENCES employees (id),
    CONSTRAINT fk_employee_job_history_branches FOREIGN KEY (branch_id) REFERENCES branches (id),
    CONSTRAINT fk_employee_job_history_departments FOREIGN KEY (department_id) REFERENCES departments (id),
    CONSTRAINT fk_employee_job_history_designations FOREIGN KEY (designation_id) REFERENCES designations (id),
    CONSTRAINT fk_employee_job_history_grades FOREIGN KEY (grade_id) REFERENCES grades (id),
    CONSTRAINT fk_employee_job_history_shifts FOREIGN KEY (shift_id) REFERENCES shifts (id),
    CONSTRAINT fk_employee_job_history_employment_types FOREIGN KEY (employment_type_id) REFERENCES employment_types (id),
    CONSTRAINT fk_employee_job_history_managers FOREIGN KEY (reporting_manager_id) REFERENCES employees (id),
    CONSTRAINT ck_employee_job_history_change_type CHECK (change_type IN
        ('JOINING', 'TRANSFER', 'PROMOTION', 'REDESIGNATION', 'MANAGER_CHANGE', 'SHIFT_CHANGE',
         'EMPLOYMENT_TYPE_CHANGE', 'STATUS_CHANGE', 'CORRECTION')),
    CONSTRAINT ck_employee_job_history_status CHECK (status IN ('ACTIVE', 'PROBATION', 'NOTICE_PERIOD', 'EXITED'))
);
CREATE INDEX idx_employee_job_history_employee_id_effective_from ON employee_job_history (employee_id, effective_from);
CREATE INDEX idx_employee_job_history_branch_id ON employee_job_history (branch_id);
CREATE INDEX idx_employee_job_history_department_id ON employee_job_history (department_id);
CREATE INDEX idx_employee_job_history_designation_id ON employee_job_history (designation_id);
CREATE INDEX idx_employee_job_history_grade_id ON employee_job_history (grade_id);
CREATE INDEX idx_employee_job_history_shift_id ON employee_job_history (shift_id);
CREATE INDEX idx_employee_job_history_employment_type_id ON employee_job_history (employment_type_id);
CREATE INDEX idx_employee_job_history_reporting_manager_id ON employee_job_history (reporting_manager_id);

CREATE TABLE employee_bank_details (
    id                      BIGINT GENERATED ALWAYS AS IDENTITY,
    employee_id             BIGINT       NOT NULL,
    bank_name               VARCHAR(100) NOT NULL,
    account_holder_name     VARCHAR(150) NOT NULL,
    account_number_enc      TEXT         NOT NULL,           -- encrypted
    ifsc                    VARCHAR(11)  NOT NULL,
    bank_branch             VARCHAR(100),
    created_at              TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by              BIGINT,
    updated_at              TIMESTAMPTZ,
    updated_by              BIGINT,
    version                 BIGINT       NOT NULL DEFAULT 0,
    is_deleted              BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_employee_bank_details PRIMARY KEY (id),
    CONSTRAINT fk_employee_bank_details_employees FOREIGN KEY (employee_id) REFERENCES employees (id)
);
CREATE UNIQUE INDEX uk_employee_bank_details_employee_id ON employee_bank_details (employee_id) WHERE NOT is_deleted;

CREATE TABLE employee_statutory_ids (
    id              BIGINT GENERATED ALWAYS AS IDENTITY,
    employee_id     BIGINT       NOT NULL,
    pan_enc         TEXT,                                    -- encrypted
    pan_hash        VARCHAR(64),                             -- keyed HMAC, duplicate detection only
    aadhaar_enc     TEXT,                                    -- encrypted
    aadhaar_hash    VARCHAR(64),
    passport_enc    TEXT,                                    -- encrypted
    passport_expiry DATE,
    uan             VARCHAR(12),
    esic_number     VARCHAR(17),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by      BIGINT,
    updated_at      TIMESTAMPTZ,
    updated_by      BIGINT,
    version         BIGINT       NOT NULL DEFAULT 0,
    is_deleted      BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_employee_statutory_ids PRIMARY KEY (id),
    CONSTRAINT fk_employee_statutory_ids_employees FOREIGN KEY (employee_id) REFERENCES employees (id)
);
CREATE UNIQUE INDEX uk_employee_statutory_ids_employee_id ON employee_statutory_ids (employee_id) WHERE NOT is_deleted;
CREATE UNIQUE INDEX uk_employee_statutory_ids_pan_hash ON employee_statutory_ids (pan_hash) WHERE pan_hash IS NOT NULL AND NOT is_deleted;
CREATE UNIQUE INDEX uk_employee_statutory_ids_aadhaar_hash ON employee_statutory_ids (aadhaar_hash) WHERE aadhaar_hash IS NOT NULL AND NOT is_deleted;
CREATE UNIQUE INDEX uk_employee_statutory_ids_uan ON employee_statutory_ids (uan) WHERE uan IS NOT NULL AND NOT is_deleted;

-- Links that waited for the employees table (Steps 1 and 3)
ALTER TABLE users ADD CONSTRAINT fk_users_employees FOREIGN KEY (employee_id) REFERENCES employees (id);
CREATE UNIQUE INDEX uk_users_employee_id ON users (employee_id) WHERE employee_id IS NOT NULL AND NOT is_deleted;
ALTER TABLE departments ADD CONSTRAINT fk_departments_employees FOREIGN KEY (head_employee_id) REFERENCES employees (id);

-- Welcome invitations reuse the single-use token table (longer validity, set in code)
ALTER TABLE password_reset_tokens ADD COLUMN purpose VARCHAR(20) NOT NULL DEFAULT 'PASSWORD_RESET';
ALTER TABLE password_reset_tokens ADD CONSTRAINT ck_password_reset_tokens_purpose
    CHECK (purpose IN ('PASSWORD_RESET', 'WELCOME'));
