-- Step 1 – Login & user accounts.
-- users = login accounts (separate from employees, which arrive in Step 4 and link 1-to-1 via employee_id).

CREATE TABLE users (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY,
    username              VARCHAR(50)  NOT NULL,           -- employee code (e.g. EMP0001) or 'admin'
    email                 VARCHAR(150) NOT NULL,
    display_name          VARCHAR(100) NOT NULL,           -- shown until an employee record is linked
    password_hash         VARCHAR(100) NOT NULL,           -- {bcrypt}… – never the plain password
    employee_id           BIGINT,                          -- FK to employees added in Step 4
    is_active             BOOLEAN      NOT NULL DEFAULT TRUE,
    must_change_password  BOOLEAN      NOT NULL DEFAULT TRUE,
    failed_attempts       INTEGER      NOT NULL DEFAULT 0,
    locked_until          TIMESTAMPTZ,
    last_login_at         TIMESTAMPTZ,
    password_changed_at   TIMESTAMPTZ,
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by            BIGINT,
    updated_at            TIMESTAMPTZ,
    updated_by            BIGINT,
    version               BIGINT       NOT NULL DEFAULT 0,
    is_deleted            BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT ck_users_failed_attempts CHECK (failed_attempts >= 0)
);

-- Login is case-insensitive: values are stored lower-case and must be unique.
CREATE UNIQUE INDEX uk_users_username ON users (LOWER(username));
CREATE UNIQUE INDEX uk_users_email ON users (LOWER(email));
CREATE INDEX idx_users_employee_id ON users (employee_id);

COMMENT ON TABLE users IS 'Login accounts. HR data lives in employees (Step 4).';


-- Forgot-password tokens. Only a SHA-256 hash of the token is stored; the raw token exists
-- only in the email link. Single use, short expiry.
CREATE TABLE password_reset_tokens (
    id          BIGINT GENERATED ALWAYS AS IDENTITY,
    user_id     BIGINT       NOT NULL,
    token_hash  VARCHAR(64)  NOT NULL,                     -- hex SHA-256
    expires_at  TIMESTAMPTZ  NOT NULL,
    used_at     TIMESTAMPTZ,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by  BIGINT,
    updated_at  TIMESTAMPTZ,
    updated_by  BIGINT,
    version     BIGINT       NOT NULL DEFAULT 0,
    is_deleted  BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_password_reset_tokens PRIMARY KEY (id),
    CONSTRAINT fk_password_reset_tokens_users FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT uk_password_reset_tokens_token_hash UNIQUE (token_hash)
);

CREATE INDEX idx_password_reset_tokens_user_id ON password_reset_tokens (user_id);


-- Previous password hashes, so a user cannot reuse any of their last 3 passwords.
CREATE TABLE password_history (
    id             BIGINT GENERATED ALWAYS AS IDENTITY,
    user_id        BIGINT       NOT NULL,
    password_hash  VARCHAR(100) NOT NULL,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by     BIGINT,
    updated_at     TIMESTAMPTZ,
    updated_by     BIGINT,
    version        BIGINT       NOT NULL DEFAULT 0,
    is_deleted     BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_password_history PRIMARY KEY (id),
    CONSTRAINT fk_password_history_users FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE INDEX idx_password_history_user_id ON password_history (user_id);
