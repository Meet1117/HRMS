-- Step 2 – default roles, permission catalogue (Phase 1) and default role → permission matrix.
-- These are starting values; the Super Admin changes them on the Roles & Permissions screen.
-- SUPER_ADMIN has no rows here on purpose: it always has every permission (handled in code).

INSERT INTO roles (code, name, description, sort_order) VALUES
    ('EMPLOYEE',    'Employee',    'Every user. Self-service: own attendance, leave, profile.',          1),
    ('MANAGER',     'Manager',     'Adds team powers: approve and view the reporting team.',              2),
    ('HR',          'HR',          'Manages employees, attendance, leave, policies and company setup.',   3),
    ('MANAGEMENT',  'Management',  'Company-wide view, final approvals, reports and announcements.',       4),
    ('SUPER_ADMIN', 'Super Admin', 'Configures the system. Always has every permission.',                  5);

INSERT INTO permissions (code, module, description, has_scope, sort_order) VALUES
    ('dashboard.view',          'dashboard',    'View the dashboard',                                     FALSE,  10),
    ('profile.view',            'profile',      'View own profile',                                       FALSE,  20),
    ('profile.edit',            'profile',      'Request changes to own profile',                         FALSE,  21),
    ('directory.view',          'directory',    'View the employee directory',                            FALSE,  30),
    ('orgchart.view',           'directory',    'View the org chart',                                     FALSE,  31),
    ('employee.view',           'employee',     'View employee records',                                  TRUE,   40),
    ('employee.create',         'employee',     'Add employees',                                          FALSE,  41),
    ('employee.edit',           'employee',     'Edit employee records',                                  TRUE,   42),
    ('employee.import',         'employee',     'Import employees from Excel',                            FALSE,  43),
    ('employee.bank.view',      'employee',     'See full bank details (otherwise masked)',               TRUE,   44),
    ('employee.statutory.view', 'employee',     'See full PAN / Aadhaar / UAN (otherwise masked)',        TRUE,   45),
    ('organization.view',       'organization', 'View company setup',                                     FALSE,  50),
    ('organization.manage',     'organization', 'Manage branches, departments, designations, shifts…',   FALSE,  51),
    ('holiday.view',            'holiday',      'View holidays',                                          FALSE,  60),
    ('holiday.manage',          'holiday',      'Manage holiday calendars',                               FALSE,  61),
    ('attendance.view',         'attendance',   'View attendance',                                        TRUE,   70),
    ('attendance.mark',         'attendance',   'Clock in / clock out',                                   FALSE,  71),
    ('attendance.regularize',   'attendance',   'Request attendance corrections',                         FALSE,  72),
    ('attendance.approve',      'attendance',   'Approve attendance corrections',                         TRUE,   73),
    ('attendance.manage',       'attendance',   'Enter or upload attendance',                             TRUE,   74),
    ('attendance.lock',         'attendance',   'Lock / unlock an attendance month',                      FALSE,  75),
    ('leave.view',              'leave',        'View leave requests and balances',                       TRUE,   80),
    ('leave.apply',             'leave',        'Apply for leave',                                        FALSE,  81),
    ('leave.approve',           'leave',        'Approve or reject leave',                                TRUE,   82),
    ('leave.manage',            'leave',        'Manage leave types and balances',                        FALSE,  83),
    ('announcement.view',       'announcement', 'View announcements',                                     FALSE,  90),
    ('announcement.manage',     'announcement', 'Publish announcements',                                  FALSE,  91),
    ('policy.view',             'policy',       'View company policies',                                  FALSE, 100),
    ('policy.manage',           'policy',       'Publish and update policies',                            FALSE, 101),
    ('report.view',             'report',       'View reports',                                           TRUE,  110),
    ('report.export',           'report',       'Export reports to Excel',                                TRUE,  111),
    ('user.view',               'user',         'View user accounts',                                     FALSE, 120),
    ('user.manage',             'user',         'Manage user accounts (unlock, assign roles)',            FALSE, 121),
    ('role.view',               'role',         'View roles and permissions',                             FALSE, 130),
    ('role.manage',             'role',         'Change what each role can do',                           FALSE, 131);

-- Default matrix: (role, permission, scope). Roles add up – every user also holds EMPLOYEE.
INSERT INTO role_permissions (role_id, permission_id, data_scope)
SELECT r.id, p.id, m.data_scope
FROM (VALUES
    -- Employee: self-service
    ('EMPLOYEE',   'dashboard.view',          NULL),
    ('EMPLOYEE',   'profile.view',            NULL),
    ('EMPLOYEE',   'profile.edit',            NULL),
    ('EMPLOYEE',   'directory.view',          NULL),
    ('EMPLOYEE',   'orgchart.view',           NULL),
    ('EMPLOYEE',   'holiday.view',            NULL),
    ('EMPLOYEE',   'announcement.view',       NULL),
    ('EMPLOYEE',   'policy.view',             NULL),
    ('EMPLOYEE',   'attendance.view',         'SELF'),
    ('EMPLOYEE',   'attendance.mark',         NULL),
    ('EMPLOYEE',   'attendance.regularize',   NULL),
    ('EMPLOYEE',   'leave.view',              'SELF'),
    ('EMPLOYEE',   'leave.apply',             NULL),
    -- Manager: the reporting team
    ('MANAGER',    'employee.view',           'TEAM'),
    ('MANAGER',    'attendance.view',         'TEAM'),
    ('MANAGER',    'attendance.approve',      'TEAM'),
    ('MANAGER',    'leave.view',              'TEAM'),
    ('MANAGER',    'leave.approve',           'TEAM'),
    ('MANAGER',    'report.view',             'TEAM'),
    -- HR: whole company (one branch today)
    ('HR',         'employee.view',           'ALL'),
    ('HR',         'employee.create',         NULL),
    ('HR',         'employee.edit',           'ALL'),
    ('HR',         'employee.import',         NULL),
    ('HR',         'employee.bank.view',      'ALL'),
    ('HR',         'employee.statutory.view', 'ALL'),
    ('HR',         'organization.view',       NULL),
    ('HR',         'organization.manage',     NULL),
    ('HR',         'holiday.manage',          NULL),
    ('HR',         'attendance.view',         'ALL'),
    ('HR',         'attendance.approve',      'ALL'),
    ('HR',         'attendance.manage',       'ALL'),
    ('HR',         'attendance.lock',         NULL),
    ('HR',         'leave.view',              'ALL'),
    ('HR',         'leave.approve',           'ALL'),
    ('HR',         'leave.manage',            NULL),
    ('HR',         'announcement.manage',     NULL),
    ('HR',         'policy.manage',           NULL),
    ('HR',         'report.view',             'ALL'),
    ('HR',         'report.export',           'ALL'),
    ('HR',         'user.view',               NULL),
    ('HR',         'user.manage',             NULL),
    -- Management: company-wide view, final approvals, reports, announcements
    ('MANAGEMENT', 'employee.view',           'ALL'),
    ('MANAGEMENT', 'organization.view',       NULL),
    ('MANAGEMENT', 'attendance.view',         'ALL'),
    ('MANAGEMENT', 'leave.view',              'ALL'),
    ('MANAGEMENT', 'leave.approve',           'ALL'),
    ('MANAGEMENT', 'announcement.manage',     NULL),
    ('MANAGEMENT', 'report.view',             'ALL'),
    ('MANAGEMENT', 'report.export',           'ALL')
) AS m (role_code, permission_code, data_scope)
JOIN roles r ON r.code = m.role_code
JOIN permissions p ON p.code = m.permission_code;

-- Existing accounts (created before roles existed): everyone is an employee; the bootstrapped
-- admin is the Super Admin. New accounts get their roles in code.
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u JOIN roles r ON r.code = 'EMPLOYEE' WHERE u.is_deleted = FALSE;

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u JOIN roles r ON r.code = 'SUPER_ADMIN' WHERE u.username = 'admin' AND u.is_deleted = FALSE;
