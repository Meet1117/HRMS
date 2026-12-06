-- Setup area – a second, separate layer of access on every user account.
--
--   Software roles (roles / role_permissions, unchanged) decide what a person may DO inside the HRMS
--   and on whose data (scope).
--   The Setup role (setup_roles, exactly ONE per account) decides which PAGES the account may reach
--   at all – the ceiling – and whether it may open Setup.
--
--   Effective permissions = software permissions whose page the Setup role allows,
--                           + 'setup.access' when the Setup role grants Setup.
--   ADMINISTRATOR always allows every page (including pages added later) and Setup (handled in code).

-- ---------------------------------------------------------------------------------------------
-- 1. Page catalogue – one row per page of the software menu. Every permission belongs to one page.
-- ---------------------------------------------------------------------------------------------
CREATE TABLE app_pages (
    id          BIGINT GENERATED ALWAYS AS IDENTITY,
    code        VARCHAR(40)  NOT NULL,
    name        VARCHAR(100) NOT NULL,
    menu_group  VARCHAR(40)  NOT NULL,                   -- sidebar group, for the Setup role editor
    sort_order  INTEGER      NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by  BIGINT,
    updated_at  TIMESTAMPTZ,
    updated_by  BIGINT,
    version     BIGINT       NOT NULL DEFAULT 0,
    is_deleted  BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_app_pages PRIMARY KEY (id),
    CONSTRAINT uk_app_pages_code UNIQUE (code)
);

INSERT INTO app_pages (code, name, menu_group, sort_order) VALUES
    ('dashboard',        'Dashboard',           'Main',           10),
    ('profile',          'My Profile',          'My Space',       20),
    ('attendance',       'Attendance',          'My Space',       21),
    ('leave',            'Leave',               'My Space',       22),
    ('directory',        'Directory',           'Organization',   30),
    ('org_chart',        'Org Chart',           'Organization',   31),
    ('holidays',         'Holidays',            'Organization',   32),
    ('policies',         'Policies',            'Organization',   33),
    ('announcements',    'Announcements',       'Organization',   34),
    ('employees',        'Employees',           'HR Management',  40),
    ('reports',          'Reports',             'HR Management',  41),
    ('branches',         'Branches',            'Config',         50),
    ('departments',      'Departments',         'Config',         51),
    ('designations',     'Designations',        'Config',         52),
    ('grades',           'Grades',              'Config',         53),
    ('employment_types', 'Employment Types',    'Config',         54),
    ('shifts',           'Shifts',              'Config',         55),
    ('weekly_offs',      'Weekly Offs',         'Config',         56),
    ('roles',            'Roles & Permissions', 'Admin',          60);

-- ---------------------------------------------------------------------------------------------
-- 2. Accounts and the company profile are managed only in Setup now: their software permissions
--    are retired (soft-deleted with their grants). Those APIs require 'setup.access' instead.
-- ---------------------------------------------------------------------------------------------
UPDATE role_permissions SET is_deleted = TRUE, updated_at = now()
WHERE is_deleted = FALSE
  AND permission_id IN (SELECT id FROM permissions
                        WHERE code IN ('user.view', 'user.manage', 'company.view', 'company.manage'));
UPDATE permissions SET is_deleted = TRUE, updated_at = now()
WHERE code IN ('user.view', 'user.manage', 'company.view', 'company.manage');

-- ---------------------------------------------------------------------------------------------
-- 3. Link every (active) permission to its page
-- ---------------------------------------------------------------------------------------------
ALTER TABLE permissions ADD COLUMN page_id BIGINT;
ALTER TABLE permissions ADD CONSTRAINT fk_permissions_app_pages FOREIGN KEY (page_id) REFERENCES app_pages (id);
CREATE INDEX idx_permissions_page_id ON permissions (page_id);

UPDATE permissions p SET page_id = ap.id
FROM (VALUES
    ('dashboard',       'dashboard'),
    ('profile',         'profile'),
    ('attendance',      'attendance'),
    ('leave',           'leave'),
    ('directory',       'directory'),
    ('holiday',         'holidays'),
    ('policy',          'policies'),
    ('announcement',    'announcements'),
    ('employee',        'employees'),
    ('report',          'reports'),
    ('branch',          'branches'),
    ('department',      'departments'),
    ('designation',     'designations'),
    ('grade',           'grades'),
    ('employment_type', 'employment_types'),
    ('shift',           'shifts'),
    ('weekly_off',      'weekly_offs'),
    ('role',            'roles')
) AS m (module, page_code)
JOIN app_pages ap ON ap.code = m.page_code
WHERE p.module = m.module AND p.is_deleted = FALSE;

-- orgchart.view sits in the 'directory' module but has its own menu page
UPDATE permissions SET page_id = (SELECT id FROM app_pages WHERE code = 'org_chart') WHERE code = 'orgchart.view';

-- A new permission must name its page (retired ones may not have one)
ALTER TABLE permissions ADD CONSTRAINT ck_permissions_page_id CHECK (is_deleted OR page_id IS NOT NULL);

-- ---------------------------------------------------------------------------------------------
-- 4. Setup roles
-- ---------------------------------------------------------------------------------------------
CREATE TABLE setup_roles (
    id            BIGINT GENERATED ALWAYS AS IDENTITY,
    code          VARCHAR(40)  NOT NULL,
    name          VARCHAR(100) NOT NULL,
    description   VARCHAR(255),
    setup_access  BOOLEAN      NOT NULL DEFAULT FALSE,   -- may open Setup
    is_system     BOOLEAN      NOT NULL DEFAULT FALSE,   -- built-in: cannot be deleted
    sort_order    INTEGER      NOT NULL DEFAULT 0,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by    BIGINT,
    updated_at    TIMESTAMPTZ,
    updated_by    BIGINT,
    version       BIGINT       NOT NULL DEFAULT 0,
    is_deleted    BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_setup_roles PRIMARY KEY (id)
);

CREATE UNIQUE INDEX uk_setup_roles_code ON setup_roles (code) WHERE is_deleted = FALSE;
CREATE UNIQUE INDEX uk_setup_roles_name ON setup_roles (LOWER(name)) WHERE is_deleted = FALSE;

INSERT INTO setup_roles (code, name, description, setup_access, is_system, sort_order) VALUES
    ('ADMINISTRATOR', 'Administrator', 'Full access: every page and Setup. Cannot be changed.',          TRUE,  TRUE, 1),
    ('STANDARD_USER', 'Standard User', 'Default for new accounts: every page of the software, no Setup.', FALSE, TRUE, 2);

-- Pages a Setup role allows (not used for ADMINISTRATOR, which always allows every page)
CREATE TABLE setup_role_pages (
    id             BIGINT GENERATED ALWAYS AS IDENTITY,
    setup_role_id  BIGINT       NOT NULL,
    page_id        BIGINT       NOT NULL,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by     BIGINT,
    updated_at     TIMESTAMPTZ,
    updated_by     BIGINT,
    version        BIGINT       NOT NULL DEFAULT 0,
    is_deleted     BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_setup_role_pages PRIMARY KEY (id),
    CONSTRAINT fk_setup_role_pages_setup_roles FOREIGN KEY (setup_role_id) REFERENCES setup_roles (id),
    CONSTRAINT fk_setup_role_pages_app_pages FOREIGN KEY (page_id) REFERENCES app_pages (id)
);

CREATE UNIQUE INDEX uk_setup_role_pages_setup_role_id_page_id
    ON setup_role_pages (setup_role_id, page_id) WHERE is_deleted = FALSE;
CREATE INDEX idx_setup_role_pages_setup_role_id ON setup_role_pages (setup_role_id);
CREATE INDEX idx_setup_role_pages_page_id ON setup_role_pages (page_id);

-- Standard User starts with every page, so nobody loses anything today
INSERT INTO setup_role_pages (setup_role_id, page_id)
SELECT sr.id, ap.id FROM setup_roles sr CROSS JOIN app_pages ap WHERE sr.code = 'STANDARD_USER';

-- ---------------------------------------------------------------------------------------------
-- 5. Every account gets exactly one Setup role: the bootstrapped admin and every Super Admin become
--    Administrators (they configure the system today); everyone else is a Standard User.
-- ---------------------------------------------------------------------------------------------
ALTER TABLE users ADD COLUMN setup_role_id BIGINT;

UPDATE users SET setup_role_id = (SELECT id FROM setup_roles WHERE code = 'STANDARD_USER');
UPDATE users u SET setup_role_id = (SELECT id FROM setup_roles WHERE code = 'ADMINISTRATOR')
WHERE u.username = 'admin'
   OR EXISTS (SELECT 1 FROM user_roles ur JOIN roles r ON r.id = ur.role_id
              WHERE ur.user_id = u.id AND ur.is_deleted = FALSE AND r.code = 'SUPER_ADMIN');

ALTER TABLE users ALTER COLUMN setup_role_id SET NOT NULL;
ALTER TABLE users ADD CONSTRAINT fk_users_setup_roles FOREIGN KEY (setup_role_id) REFERENCES setup_roles (id);
CREATE INDEX idx_users_setup_role_id ON users (setup_role_id);

COMMENT ON COLUMN users.setup_role_id IS 'The account''s one Setup role: page ceiling + Setup access.';
