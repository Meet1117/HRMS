/**
 * user-logs.js – Setup → User Logs: every sign-in attempt (successful or refused), newest first, with
 * time, account, result, IP address and browser. ?userId=… shows one account's attempts only (link
 * "View all in User Logs" on the account's page). Needs setup.access.
 */
import { can } from '../../core/auth.js';
import { api } from '../../core/api.js';
import { el, badge, noAccessState } from '../../core/ui.js';
import { createTable } from '../../core/table.js';
import { formatDateTime, formatRelative, formatDevice, formatIp, EMPTY } from '../../core/format.js';

const OUTCOMES = [
  ['', 'All results'], ['SUCCESS', 'Signed in'], ['WRONG_PASSWORD', 'Wrong password'], ['LOCKED', 'Locked'],
  ['INACTIVE', 'Inactive account'], ['UNKNOWN_ACCOUNT', 'Unknown account'],
];

/** Called by app.js / router.js each time the page is shown. */
export async function mount({ user, main }) {
  if (!can(user, 'setup.access')) {
    main.replaceChildren(noAccessState());
    return;
  }
  const userId = Number(new URLSearchParams(window.location.search).get('userId')) || null;
  if (userId) await showUserFilter(main, userId);

  createTable(main.querySelector('#logs-table'), {
    endpoint: '/sign-in-logs',
    activeFilter: false,
    params: userId ? { userId } : {},
    searchPlaceholder: 'Search by name or username…',
    initialSort: [{ column: 'occurredAt', dir: 'desc' }],
    extraFilters: [{ param: 'outcome', label: 'Result', options: OUTCOMES }],
    emptyState: { iconName: 'fingerprint', title: 'No sign-ins yet', text: 'Every sign-in attempt will appear here.' },
    columns: [
      {
        title: 'When', field: 'occurredAt', sortField: 'createdAt', minWidth: 190, responsive: 0,
        formatter: (cell) => el('span', { className: 'app-cell-stack' },
          el('span', { className: 'tabular-nums', text: formatDateTime(cell.getValue()) }),
          el('small', { text: formatRelative(cell.getValue()) })),
      },
      { title: 'User', field: 'username', formatter: userCell, minWidth: 210, responsive: 0 },
      { title: 'Result', field: 'outcome', formatter: (cell) => badge(cell.getValue()), width: 170, responsive: 1 },
      {
        title: 'IP address', field: 'ipAddress', minWidth: 160, responsive: 2,
        formatter: (cell) => el('code', { className: 'font-mono text-sm', text: formatIp(cell.getValue()) }),
      },
      {
        title: 'Browser / device', field: 'userAgent', headerSort: false, minWidth: 170, responsive: 3,
        formatter: (cell) => el('span', { className: 'app-cell-muted', text: formatDevice(cell.getValue()), attrs: { title: cell.getValue() ?? '' } }),
      },
    ],
  });
}

/** Account name (a link to the account while it exists) + username. */
function userCell(cell) {
  const row = cell.getRow().getData();
  const name = row.displayName ?? (row.outcome === 'UNKNOWN_ACCOUNT' ? 'No such account' : 'Deleted account');
  const nameEl = row.userId
    ? el('a', { className: 'app-cell-link', text: name, attrs: { href: `/setup/users/${row.userId}` } })
    : el('span', { className: 'app-cell-muted', text: name });
  return el('span', { className: 'app-cell-stack' }, nameEl, el('small', { text: row.username ?? EMPTY }));
}

/** "Showing sign-ins of Meet Patel only · Show everyone" above the table. */
async function showUserFilter(main, userId) {
  let label = `account #${userId}`;
  try {
    label = (await api.get(`/users/${userId}`, { silent: true })).displayName;
  } catch {
    // deleted account – keep the id
  }
  const text = main.querySelector('#logs-filter-text');
  text.replaceChildren(document.createTextNode(`Showing the sign-ins of ${label} only. `),
    el('a', { text: 'Show everyone', attrs: { href: '/setup/user-logs' } }));
  main.querySelector('#logs-filter').hidden = false;
}
