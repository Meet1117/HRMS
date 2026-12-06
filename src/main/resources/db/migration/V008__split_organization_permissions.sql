-- Config menu: the old single pair organization.view / organization.manage covered the whole
-- Company Setup page. Each Config page (Branches, Departments, Designations, Grades, Employment
-- Types, Shifts, Weekly Offs) now has its own view / manage pair, so it can be granted on its own.
-- The old pair stays for the company profile only and is renamed company.view / company.manage.
-- Every role that held an old permission gets all of its new counterparts – nobody loses access.

-- 1. Old pair → company profile only (grants on it are kept as they are)
UPDATE permissions SET code = 'company.view',   module = 'company', description = 'View the company profile'
WHERE code = 'organization.view';
UPDATE permissions SET code = 'company.manage', module = 'company', description = 'Edit the company profile'
WHERE code = 'organization.manage';

-- 2. Make room in the display order (company 50–51, Config pages 52–65, then the rest)
UPDATE permissions SET sort_order = sort_order + 10 WHERE sort_order >= 60;

-- 3. One view / manage pair per Config page
INSERT INTO permissions (code, module, description, has_scope, sort_order) VALUES
    ('branch.view',             'branch',          'View branches',                              FALSE, 52),
    ('branch.manage',           'branch',          'Add, edit and deactivate branches',          FALSE, 53),
    ('department.view',         'department',      'View departments',                           FALSE, 54),
    ('department.manage',       'department',      'Add, edit and deactivate departments',       FALSE, 55),
    ('designation.view',        'designation',     'View designations',                          FALSE, 56),
    ('designation.manage',      'designation',     'Add, edit and deactivate designations',      FALSE, 57),
    ('grade.view',              'grade',           'View grades',                                FALSE, 58),
    ('grade.manage',            'grade',           'Add, edit and deactivate grades',            FALSE, 59),
    ('employment_type.view',    'employment_type', 'View employment types',                      FALSE, 60),
    ('employment_type.manage',  'employment_type', 'Add, edit and deactivate employment types',  FALSE, 61),
    ('shift.view',              'shift',           'View shifts',                                FALSE, 62),
    ('shift.manage',            'shift',           'Add, edit and deactivate shifts',            FALSE, 63),
    ('weekly_off.view',         'weekly_off',      'View weekly-off rules',                      FALSE, 64),
    ('weekly_off.manage',       'weekly_off',      'Add, edit and deactivate weekly-off rules',  FALSE, 65);

-- 4. Same access as before: holders of company.view get every *.view above, company.manage → *.manage
INSERT INTO role_permissions (role_id, permission_id)
SELECT rp.role_id, p.id
FROM role_permissions rp
JOIN permissions old ON old.id = rp.permission_id AND old.code = 'company.view'
JOIN permissions p ON p.code IN ('branch.view', 'department.view', 'designation.view', 'grade.view',
                                 'employment_type.view', 'shift.view', 'weekly_off.view')
WHERE rp.is_deleted = FALSE;

INSERT INTO role_permissions (role_id, permission_id)
SELECT rp.role_id, p.id
FROM role_permissions rp
JOIN permissions old ON old.id = rp.permission_id AND old.code = 'company.manage'
JOIN permissions p ON p.code IN ('branch.manage', 'department.manage', 'designation.manage', 'grade.manage',
                                 'employment_type.manage', 'shift.manage', 'weekly_off.manage')
WHERE rp.is_deleted = FALSE;
