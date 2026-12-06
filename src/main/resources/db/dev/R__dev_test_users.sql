-- DEV PROFILE ONLY (spring.flyway.locations in application-dev.yml). Never loaded in prod or tests.
-- Test accounts to try menus and permissions as each role. Shared dev password: Dev#Pass2026
-- Repeatable + idempotent: safe to re-run; existing accounts are left as they are.

INSERT INTO users (username, email, display_name, password_hash, must_change_password)
SELECT v.username, v.email, v.display_name, '{bcrypt}$2y$10$3hawrPj.Nm5eO5qY9SKXQOpQCfAkU1H.7ixPLlL7aDni.VX5maxzW', FALSE
FROM (VALUES
    ('employee',   'employee@hrms.local',   'Esha Employee'),
    ('manager',    'manager@hrms.local',    'Manav Manager'),
    ('hr',         'hr@hrms.local',         'Harsha HR'),
    ('management', 'management@hrms.local', 'Mohan Management')
) AS v (username, email, display_name)
WHERE NOT EXISTS (SELECT 1 FROM users u WHERE LOWER(u.username) = v.username OR LOWER(u.email) = v.email);

-- Everyone is an employee first, plus their own role
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM (VALUES
    ('employee', 'EMPLOYEE'),
    ('manager', 'EMPLOYEE'),   ('manager', 'MANAGER'),
    ('hr', 'EMPLOYEE'),        ('hr', 'HR'),
    ('management', 'EMPLOYEE'), ('management', 'MANAGEMENT')
) AS v (username, role_code)
JOIN users u ON u.username = v.username AND u.is_deleted = FALSE
JOIN roles r ON r.code = v.role_code
WHERE NOT EXISTS (SELECT 1 FROM user_roles ur WHERE ur.user_id = u.id AND ur.role_id = r.id AND ur.is_deleted = FALSE);
