-- Step 4 – Employee master, full record.
--
-- Shown on the Employee page now: preferred name, alternate phone, current + permanent address,
-- work mode, probation / notice period, HR manager, emergency contact, background (qualification,
-- experience, bio, skills, languages, licence) and HR notes; the exit reason.
--
-- Stored for later modules – no screen uses them yet (agreed 06-Dec-2026, "all columns now"):
-- payroll (salary YTD, wage, hourly wage, advances, tax regime, deduction accounts), leave (PTO
-- remaining), attendance (absences YTD, fingerprint / card / face IDs), onboarding (has onboarded,
-- process status), appraisal dates and document references. Each module adds its logic when built.

ALTER TABLE employees
    -- Personal / contact
    ADD COLUMN pseudo_name                 VARCHAR(100),             -- preferred name, e.g. "Raj"
    ADD COLUMN alternate_phone             VARCHAR(15),
    -- Current address
    ADD COLUMN current_address_line1       VARCHAR(200),
    ADD COLUMN current_address_line2       VARCHAR(200),
    ADD COLUMN current_address_line3       VARCHAR(200),
    ADD COLUMN current_city                VARCHAR(100),
    ADD COLUMN current_state               VARCHAR(60),              -- IndianState code in India, else free text
    ADD COLUMN current_country             VARCHAR(60) NOT NULL DEFAULT 'India',
    ADD COLUMN current_postal_code         VARCHAR(10),
    -- Permanent address (ignored while permanent_same_as_current)
    ADD COLUMN permanent_same_as_current   BOOLEAN     NOT NULL DEFAULT TRUE,
    ADD COLUMN permanent_address_line1     VARCHAR(200),
    ADD COLUMN permanent_address_line2     VARCHAR(200),
    ADD COLUMN permanent_address_line3     VARCHAR(200),
    ADD COLUMN permanent_city              VARCHAR(100),
    ADD COLUMN permanent_state             VARCHAR(60),
    ADD COLUMN permanent_country           VARCHAR(60) NOT NULL DEFAULT 'India',
    ADD COLUMN permanent_postal_code       VARCHAR(10),
    -- Terms of employment (not job history: they change without a dated job change)
    ADD COLUMN work_mode                   VARCHAR(10),
    ADD COLUMN probation_months            SMALLINT,
    ADD COLUMN notice_period_days          SMALLINT,
    ADD COLUMN hr_manager_id               BIGINT,
    -- Emergency contact
    ADD COLUMN emergency_contact_name      VARCHAR(150),
    ADD COLUMN emergency_contact_relation  VARCHAR(50),
    ADD COLUMN emergency_contact_phone     VARCHAR(15),
    -- Background
    ADD COLUMN qualification               VARCHAR(150),
    ADD COLUMN experience_years            NUMERIC(4,1),            -- before joining, e.g. 3.5
    ADD COLUMN personal_bio                VARCHAR(2000),
    ADD COLUMN skills                      VARCHAR(1000),            -- comma-separated tags
    ADD COLUMN languages_spoken            VARCHAR(500),             -- comma-separated tags
    ADD COLUMN license_number              VARCHAR(50),
    ADD COLUMN license_issue_date          DATE,
    ADD COLUMN license_expiry_date         DATE,
    -- HR
    ADD COLUMN hr_remarks                  VARCHAR(2000),            -- internal HR notes
    ADD COLUMN exit_reason                 VARCHAR(500),
    -- ---- For later modules (no screen yet) ----
    ADD COLUMN previous_salary_ytd         NUMERIC(12,2),            -- payroll
    ADD COLUMN wage                        NUMERIC(12,2),
    ADD COLUMN hourly_wage                 NUMERIC(12,2),
    ADD COLUMN advances_ytd                NUMERIC(12,2),
    ADD COLUMN tax_regime                  VARCHAR(10),
    ADD COLUMN deduction_account_1         VARCHAR(50),
    ADD COLUMN deduction_account_2         VARCHAR(50),
    ADD COLUMN deduction_account_3         VARCHAR(50),
    ADD COLUMN pto_remaining               NUMERIC(6,2),             -- leave
    ADD COLUMN absences_ytd                NUMERIC(6,2),             -- attendance
    ADD COLUMN fingerprint_id              VARCHAR(50),              -- device enrolment id – never a biometric template
    ADD COLUMN card_id                     VARCHAR(50),
    ADD COLUMN face_id                     VARCHAR(100),
    ADD COLUMN face_enrolled               BOOLEAN     NOT NULL DEFAULT FALSE,
    ADD COLUMN has_onboarded               BOOLEAN     NOT NULL DEFAULT FALSE,   -- onboarding
    ADD COLUMN process_status              VARCHAR(30),
    ADD COLUMN last_appraisal_date         DATE,                     -- performance
    ADD COLUMN appraisal_due_date          DATE,
    ADD COLUMN sign_file_id                VARCHAR(100),             -- documents
    ADD COLUMN ext_folder_id               VARCHAR(100);

ALTER TABLE employees
    ADD CONSTRAINT fk_employees_hr_manager FOREIGN KEY (hr_manager_id) REFERENCES employees (id),
    ADD CONSTRAINT ck_employees_hr_manager_id CHECK (hr_manager_id IS NULL OR hr_manager_id <> id),
    ADD CONSTRAINT ck_employees_work_mode CHECK (work_mode IS NULL OR work_mode IN ('OFFICE', 'REMOTE', 'HYBRID')),
    ADD CONSTRAINT ck_employees_probation_months CHECK (probation_months IS NULL OR probation_months BETWEEN 0 AND 24),
    ADD CONSTRAINT ck_employees_notice_period_days CHECK (notice_period_days IS NULL OR notice_period_days BETWEEN 0 AND 365),
    ADD CONSTRAINT ck_employees_experience_years CHECK (experience_years IS NULL OR experience_years BETWEEN 0 AND 60),
    ADD CONSTRAINT ck_employees_license_dates CHECK (license_issue_date IS NULL OR license_expiry_date IS NULL
                                                     OR license_expiry_date >= license_issue_date),
    ADD CONSTRAINT ck_employees_tax_regime CHECK (tax_regime IS NULL OR tax_regime IN ('OLD', 'NEW'));

CREATE INDEX idx_employees_hr_manager_id ON employees (hr_manager_id);
CREATE INDEX idx_employees_mobile ON employees (mobile);
