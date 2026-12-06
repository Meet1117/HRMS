-- Step 2 – Roles & permissions.
-- A user has one or more roles; a role grants permissions; scoped permissions carry a data scope
-- (SELF / TEAM / DEPARTMENT / BRANCH / ALL). Several roles → the widest scope wins (in code).

CREATE TABLE roles (
    id           BIGINT GENERATED ALWAYS AS IDENTITY,
    code         VARCHAR(30)  NOT NULL,                  -- EMPLOYEE, MANAGER, HR, MANAGEMENT, SUPER_ADMIN
    name         VARCHAR(100) NOT NULL,
    description  VARCHAR(255),
    sort_order   INTEGER      NOT NULL DEFAULT 0,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by   BIGINT,
    updated_at   TIMESTAMPTZ,
    updated_by   BIGINT,
    version      BIGINT       NOT NULL DEFAULT 0,
    is_deleted   BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_roles PRIMARY KEY (id),
    CONSTRAINT uk_roles_code UNIQUE (code)
);

CREATE TABLE permissions (
    id           BIGINT GENERATED ALWAYS AS IDENTITY,
    code         VARCHAR(60)  NOT NULL,                  -- <module>.<action>, e.g. leave.approve
    module       VARCHAR(30)  NOT NULL,
    description  VARCHAR(255) NOT NULL,
    has_scope    BOOLEAN      NOT NULL DEFAULT FALSE,    -- TRUE = granted with a data scope
    sort_order   INTEGER      NOT NULL DEFAULT 0,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by   BIGINT,
    updated_at   TIMESTAMPTZ,
    updated_by   BIGINT,
    version      BIGINT       NOT NULL DEFAULT 0,
    is_deleted   BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_permissions PRIMARY KEY (id),
    CONSTRAINT uk_permissions_code UNIQUE (code)
);

CREATE TABLE role_permissions (
    id             BIGINT GENERATED ALWAYS AS IDENTITY,
    role_id        BIGINT       NOT NULL,
    permission_id  BIGINT       NOT NULL,
    data_scope     VARCHAR(20),                          -- NULL for permissions without scope
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by     BIGINT,
    updated_at     TIMESTAMPTZ,
    updated_by     BIGINT,
    version        BIGINT       NOT NULL DEFAULT 0,
    is_deleted     BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_role_permissions PRIMARY KEY (id),
    CONSTRAINT fk_role_permissions_roles FOREIGN KEY (role_id) REFERENCES roles (id),
    CONSTRAINT fk_role_permissions_permissions FOREIGN KEY (permission_id) REFERENCES permissions (id),
    CONSTRAINT ck_role_permissions_data_scope
        CHECK (data_scope IS NULL OR data_scope IN ('SELF', 'TEAM', 'DEPARTMENT', 'BRANCH', 'ALL'))
);

-- Soft delete: only one *active* row per role + permission
CREATE UNIQUE INDEX uk_role_permissions_role_id_permission_id
    ON role_permissions (role_id, permission_id) WHERE is_deleted = FALSE;
CREATE INDEX idx_role_permissions_role_id ON role_permissions (role_id);
CREATE INDEX idx_role_permissions_permission_id ON role_permissions (permission_id);

CREATE TABLE user_roles (
    id          BIGINT GENERATED ALWAYS AS IDENTITY,
    user_id     BIGINT       NOT NULL,
    role_id     BIGINT       NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by  BIGINT,
    updated_at  TIMESTAMPTZ,
    updated_by  BIGINT,
    version     BIGINT       NOT NULL DEFAULT 0,
    is_deleted  BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_user_roles PRIMARY KEY (id),
    CONSTRAINT fk_user_roles_users FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_user_roles_roles FOREIGN KEY (role_id) REFERENCES roles (id)
);

CREATE UNIQUE INDEX uk_user_roles_user_id_role_id ON user_roles (user_id, role_id) WHERE is_deleted = FALSE;
CREATE INDEX idx_user_roles_user_id ON user_roles (user_id);
CREATE INDEX idx_user_roles_role_id ON user_roles (role_id);
