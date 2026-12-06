/**
 * users.js – Setup → Users: every account that can sign in. A click on a row (or the name) opens the
 * account's own page (/setup/users/{id}) to edit it, send a password email, deactivate or delete it.
 * "Add User" opens the same page empty (/setup/users/new). Every API needs setup.access.
 */
import { can } from '../../core/auth.js';
import { api } from '../../core/api.js';
import { el, icon, toast, badge, avatar, noAccessState } from '../../core/ui.js';
import { createTable } from '../../core/table.js';
import { navigate } from '../../core/router.js';
import { EMPTY } from '../../core/format.js';

/** Called by app.js / router.js each time the page is shown. */
export async function mount({ user, main }) {
  if (!can(user, 'setup.access')) {
    main.replaceChildren(noAccessState());
    return;
  }
  let setupRoles;
  let softwareRoles;
  try {
    [setupRoles, softwareRoles] = await Promise.all([api.get('/setup-roles/options'), api.get('/roles/options')]);
  } catch (error) {
    toast.error("Couldn't load the roles", { description: error.message });
    return;
  }
  const roleNames = new Map(softwareRoles.map((role) => [role.code, role.name]));
  const userPage = (id) => `/setup/users/${id}`;

  const addLink = el('a', { className: 'btn btn-primary', attrs: { href: '/setup/users/new' } },
    icon('user-plus'), document.createTextNode('Add User'));

  createTable(main.querySelector('#users-table'), {
    endpoint: '/users',
    activeFilter: false,
    searchPlaceholder: 'Search by name, username or email…',
    initialSort: [{ column: 'displayName', dir: 'asc' }],
    toolbarActions: [addLink],
    onRowClick: (row) => navigate(userPage(row.id)),
    extraFilters: [
      {
        param: 'status', label: 'Status',
        options: [['', 'All statuses'], ['ACTIVE', 'Active'], ['INVITED', 'Invite pending'], ['LOCKED', 'Locked'], ['INACTIVE', 'Inactive']],
      },
      {
        param: 'setupRoleId', label: 'Setup role',
        options: [['', 'All Setup roles'], ...setupRoles.map((role) => [String(role.id), role.name])],
      },
    ],
    emptyState: {
      iconName: 'users-group', title: 'No users yet', text: 'Add the people who will sign in to the HRMS.',
      action: { label: 'Add User', icon: 'user-plus', onClick: () => navigate('/setup/users/new') },
    },
    columns: [
      { title: 'Name', field: 'displayName', formatter: nameCell, minWidth: 240, responsive: 0 },
      { title: 'Username', field: 'username', formatter: 'mono', minWidth: 140, responsive: 2 },
      {
        title: 'Employee', field: 'employeeLabel', headerSort: false, minWidth: 170, responsive: 3,
        formatter: (cell) => el('span', { className: 'app-cell-muted', text: cell.getValue() ?? 'Not assigned' }),
      },
      { title: 'Setup role', field: 'setupRoleName', formatter: setupRoleCell, headerSort: false, minWidth: 150, responsive: 1 },
      {
        title: 'Software roles', field: 'roles', headerSort: false, minWidth: 180, responsive: 3,
        formatter: (cell) => el('span', { className: 'app-cell-muted', text: (cell.getValue() ?? []).map((code) => roleNames.get(code) ?? code).join(', ') }),
      },
      { title: 'Status', field: 'status', formatter: (cell) => badge(cell.getValue()), headerSort: false, width: 140, responsive: 1 },
    ],
  });

  /** Avatar + name (a real link, so keyboard and Ctrl/⌘-click work) + email. */
  function nameCell(cell) {
    const row = cell.getRow().getData();
    const name = el('a', { className: 'app-cell-link', text: row.displayName, attrs: { href: userPage(row.id) } });
    const title = el('span', {}, name);
    if (row.id === user.id) title.append(el('span', { className: 'app-cell-muted', text: ' (you)' }));
    return el('div', { className: 'd-flex align-items-center gap-3 min-w-0' }, avatar(row.displayName, 'sm'),
      el('div', { className: 'app-cell-stack min-w-0' }, title, el('small', { text: row.email })));
  }

  function setupRoleCell(cell) {
    const row = cell.getRow().getData();
    const wrapper = el('span', { className: 'd-inline-flex align-items-center gap-2' },
      el('span', { text: row.setupRoleName ?? EMPTY }));
    if (row.setupAccess) wrapper.append(badge('SETUP', 'Setup'));
    return wrapper;
  }
}
