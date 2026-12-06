/**
 * list.js – Employees: the employee master list (your data scope). Search by name, code, email or
 * mobile; filter by status (default: current employees), department, branch, designation and type.
 * A click on a row – or the name – opens the employee's page. Add / Import / Export by permission.
 */
import { can, canAny } from '../../core/auth.js';
import { api } from '../../core/api.js';
import { el, icon, toast, badge, avatar, noAccessState, setButtonLoading } from '../../core/ui.js';
import { createTable } from '../../core/table.js';
import { navigate } from '../../core/router.js';
import { formatDate, EMPTY } from '../../core/format.js';

const STATUS_FILTER = [
  ['CURRENT', 'Current employees'], ['ACTIVE', 'Active'], ['PROBATION', 'Probation'],
  ['NOTICE_PERIOD', 'Notice period'], ['EXITED', 'Exited'], ['', 'Everyone'],
];
const ACCOUNT_BADGE = {
  ACTIVE: ['ACTIVE', 'Can sign in'], INACTIVE: ['INACTIVE', 'Account off'], NONE: ['DRAFT', 'No account'],
};

/** Called by app.js / router.js each time the page is shown. */
export async function mount({ user, main }) {
  if (!can(user, 'employee.view')) {
    main.replaceChildren(noAccessState());
    return;
  }
  let masters;
  try {
    masters = await Promise.all(['/departments/options', '/branches/options', '/designations/options', '/employment-types/options']
      .map((path) => api.get(path)));
  } catch (error) {
    toast.error("Couldn't load the filters", { description: error.message });
    return;
  }
  const asFilter = (list, all) => [['', all], ...list.map((m) => [String(m.id), m.name])];
  const employeePage = (id) => `/employees/${id}`;

  const table = createTable(main.querySelector('#employees-table'), {
    endpoint: '/employees',
    activeFilter: false,
    searchPlaceholder: 'Search by name, code, email or mobile…',
    initialSort: [{ column: 'fullName', dir: 'asc' }],
    onRowClick: (row) => navigate(employeePage(row.id)),
    extraFilters: [
      { param: 'status', label: 'Status', options: STATUS_FILTER, initial: 'CURRENT' },
      { param: 'departmentId', label: 'Department', options: asFilter(masters[0], 'All departments') },
      { param: 'branchId', label: 'Branch', options: asFilter(masters[1], 'All branches') },
      { param: 'designationId', label: 'Designation', options: asFilter(masters[2], 'All designations') },
      { param: 'employmentTypeId', label: 'Type', options: asFilter(masters[3], 'All types') },
    ],
    emptyState: {
      iconName: 'users', title: 'No employees yet',
      text: 'Add employees one by one, or import them all from Excel.',
      action: can(user, 'employee.create') ? { label: 'Add Employee', icon: 'user-plus', onClick: () => navigate('/employees/new') } : null,
    },
    columns: [
      { title: 'Employee', field: 'fullName', sortField: 'firstName', formatter: nameCell, minWidth: 240, responsive: 0 },
      { title: 'Designation', field: 'designationName', sortField: 'designation.name', minWidth: 150, responsive: 1 },
      { title: 'Department', field: 'departmentName', sortField: 'department.name', minWidth: 140, responsive: 2 },
      { title: 'Branch', field: 'branchName', sortField: 'branch.name', minWidth: 110, responsive: 4 },
      { title: 'Reporting to', field: 'reportingManagerName', headerSort: false, formatter: 'muted', minWidth: 150, responsive: 4 },
      { title: 'Joined', field: 'joiningDate', formatter: 'date', width: 130, responsive: 3 },
      { title: 'Status', field: 'status', formatter: (cell) => badge(cell.getValue()), width: 140, responsive: 1 },
      {
        title: 'Account', field: 'accountStatus', headerSort: false, width: 140, responsive: 3,
        formatter: (cell) => badge(...(ACCOUNT_BADGE[cell.getValue()] ?? ACCOUNT_BADGE.NONE)),
      },
    ],
  });

  // ---------- page header buttons
  const actions = main.querySelector('#employee-actions');
  if (can(user, 'employee.view')) {
    const exportBtn = el('button', { className: 'btn btn-secondary', attrs: { type: 'button' } },
      icon('download'), document.createTextNode('Export to Excel'));
    exportBtn.addEventListener('click', () => exportList(exportBtn, table));
    actions.append(exportBtn);
  }
  if (canAny(user, ['employee.import']) && can(user, 'employee.create')) {
    actions.append(el('a', { className: 'btn btn-secondary', attrs: { href: '/employees/import' } },
      icon('upload'), document.createTextNode('Import from Excel')));
  }
  if (can(user, 'employee.create')) {
    actions.append(el('a', { className: 'btn btn-primary', attrs: { href: '/employees/new' } },
      icon('user-plus'), document.createTextNode('Add Employee')));
  }

  /** Initials, name (a real link – keyboard / Ctrl-click work), code and preferred name. */
  function nameCell(cell) {
    const row = cell.getRow().getData();
    const name = el('a', { className: 'app-cell-link', text: row.fullName, attrs: { href: employeePage(row.id) } });
    const sub = [row.employeeCode, row.pseudoName ? `"${row.pseudoName}"` : null, row.officialEmail].filter(Boolean).join(' · ');
    return el('div', { className: 'd-flex align-items-center gap-3 min-w-0' }, avatar(row.fullName, 'sm'),
      el('div', { className: 'app-cell-stack min-w-0' }, name, el('small', { text: sub || EMPTY })));
  }
}

/** Downloads exactly what the table shows (search + filters) as Excel. */
async function exportList(button, table) {
  const query = new URLSearchParams();
  Object.entries(table.params()).forEach(([key, value]) => {
    if (value !== null && value !== '' && key !== 'active') query.set(key, value);
  });
  const restore = setButtonLoading(button, 'Preparing…');
  try {
    await api.download(`/employees/export?${query}`, 'employees.xlsx');
    toast.success('Excel file downloaded', { description: `Exported on ${formatDate(new Date())}.` });
  } catch (error) {
    toast.error("Couldn't export", { description: error.message });
  } finally {
    restore();
  }
}
