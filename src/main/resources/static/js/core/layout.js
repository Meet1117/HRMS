/**
 * layout.js – renders the app shell ONCE for every page: sidebar + header (§8).
 * Pages only fill <main id="page-content">.
 *
 *   const user = await requireUser();          // from auth.js
 *   initLayout({ active: 'dashboard', user });         // the HRMS software
 *   initSetupLayout({ active: 'setup-company', user }); // the Setup area (own menu, brand and header)
 *
 * The menu shows only what the user's permissions allow (from GET /api/v1/auth/me).
 */
import { el, icon, avatar, toast } from './ui.js';
import { formatRelative } from './format.js';
import { logout, can, canAny } from './auth.js';
import { openChangePasswordDialog } from '../components/change-password-form.js';
import { createThemeToggle } from './theme.js';

const COLLAPSE_KEY = 'hrms.sidebar.collapsed';   // UI preference only (§8.2) – no personal data
const BP_DRAWER = 992;   // below: sidebar is an off-canvas drawer
const BP_EXPANDED = 1200; // at/above: expanded by default; 992–1199: collapsed by default

const MOCK_NOTIFICATIONS = [
  { icon: 'circle-check', tone: 'success', title: 'Your leave was approved', text: 'Neha Verma approved CL for 15–16 Apr.', minutesAgo: 2 },
  { icon: 'speakerphone', tone: 'info', title: 'New announcement: Diwali celebrations', text: 'Friday, 4 PM in the cafeteria.', minutesAgo: 70 },
  { icon: 'cake', tone: 'holiday', title: "It's Priya Lal's birthday today 🎉", text: 'Send your wishes.', minutesAgo: 60 * 26 },
];

/**
 * Menu, grouped as in §8.2. `anyOf` = permission codes, one is enough to see the item (no anyOf =
 * every signed-in user). Hiding is only for a clean UI – the backend checks every API call.
 * `step` = roadmap step that builds the page; items without an `href` show a toast instead of a 404.
 * `children` = a dropdown (e.g. Config): shown when at least one child is visible, open while one
 * of its pages is active.
 */
const MENU = [
  { items: [{ id: 'dashboard', label: 'Dashboard', icon: 'layout-dashboard', href: '/dashboard', anyOf: ['dashboard.view'] }] },
  {
    label: 'My Space',
    items: [
      { id: 'profile', label: 'My Profile', icon: 'user-circle', step: 'Step 6', anyOf: ['profile.view'] },
      { id: 'attendance', label: 'Attendance', icon: 'fingerprint', step: 'Step 9', anyOf: ['attendance.view'] },
      { id: 'leave', label: 'Leave', icon: 'beach', step: 'Step 10', anyOf: ['leave.view'] },
      { id: 'payslips', label: 'Payslips', icon: 'file-invoice', step: 'Phase 2' },
      { id: 'approvals', label: 'Approvals', icon: 'checkbox', step: 'Step 7', anyOf: ['leave.approve', 'attendance.approve'] },
    ],
  },
  {
    label: 'Organization',
    items: [
      { id: 'directory', label: 'Directory', icon: 'address-book', step: 'Step 6', anyOf: ['directory.view'] },
      { id: 'org-chart', label: 'Org Chart', icon: 'hierarchy-2', step: 'Step 6', anyOf: ['orgchart.view'] },
      { id: 'holidays', label: 'Holidays', icon: 'calendar-event', step: 'Step 8', anyOf: ['holiday.view'] },
      { id: 'policies', label: 'Policies', icon: 'file-certificate', step: 'Step 11', anyOf: ['policy.view'] },
      { id: 'announcements', label: 'Announcements', icon: 'speakerphone', step: 'Step 11', anyOf: ['announcement.view'] },
    ],
  },
  {
    label: 'HR Management',
    items: [
      { id: 'employees', label: 'Employees', icon: 'users', href: '/employees', anyOf: ['employee.view'] },
      { id: 'reports', label: 'Reports', icon: 'chart-bar', step: 'Step 12', anyOf: ['report.export'] },
    ],
  },
  {
    label: 'Admin',
    items: [
      {
        id: 'config', label: 'Config', icon: 'adjustments-horizontal',
        children: [
          { id: 'config-branches', label: 'Branches', href: '/config/branches', anyOf: ['branch.view'] },
          { id: 'config-departments', label: 'Departments', href: '/config/departments', anyOf: ['department.view'] },
          { id: 'config-designations', label: 'Designations', href: '/config/designations', anyOf: ['designation.view'] },
          { id: 'config-grades', label: 'Grades', href: '/config/grades', anyOf: ['grade.view'] },
          { id: 'config-employment-types', label: 'Employment Types', href: '/config/employment-types', anyOf: ['employment_type.view'] },
          { id: 'config-shifts', label: 'Shifts', href: '/config/shifts', anyOf: ['shift.view'] },
          { id: 'config-weekly-offs', label: 'Weekly Offs', href: '/config/weekly-offs', anyOf: ['weekly_off.view'] },
        ],
      },
      { id: 'roles', label: 'Roles & Permissions', icon: 'shield-lock', href: '/settings/roles', anyOf: ['role.view'] },
    ],
  },
];

/**
 * Setup area menu (Highest authority / developers – needs setup.access, checked by every Setup API).
 */
const SETUP_MENU = [
  { items: [{ id: 'setup-company', label: 'Company', icon: 'building', href: '/setup/company' }] },
  {
    items: [{
      id: 'setup-access', label: 'Users & Roles', icon: 'users-group',
      children: [
        { id: 'setup-users', label: 'Users', href: '/setup/users' },
        { id: 'setup-roles', label: 'Roles', href: '/setup/roles' },
        { id: 'setup-user-logs', label: 'User Logs', href: '/setup/user-logs' },
      ],
    }],
  },
];

/** Shown under the name in the sidebar: the user's most senior role. */
const ROLE_LABELS = [
  ['SUPER_ADMIN', 'Super Admin'], ['MANAGEMENT', 'Management'], ['HR', 'HR'], ['MANAGER', 'Manager'], ['EMPLOYEE', 'Employee'],
];

function mainRoleLabel(user) {
  return ROLE_LABELS.find(([code]) => user.roles?.includes(code))?.[1] ?? user.username;
}

// ------------------------------------------------------------------ helpers

/** Unread-count prefix of the tab title, e.g. "(3) " – kept when the router changes the title. */
let titlePrefix = '';
/** The shell drawn by initLayout / initSetupLayout (sidebar behaviour). */
let activeShell = null;

/** Sets the tab title for a page shown by the router, keeping the unread-count prefix. */
export function setPageTitle(title) {
  document.title = `${titlePrefix}${title}`;
}

/** Closes the mobile sidebar drawer (after the router opened another page). */
export function closeMobileNav() {
  activeShell?.closeDrawer();
}

/**
 * Marks the menu item of the page now shown (the router changes pages without redrawing the
 * sidebar). A dropdown (Config) containing it is marked and opened.
 */
export function setActiveNav(activeId) {
  const sidebar = document.getElementById('app-sidebar');
  if (!sidebar) return;
  sidebar.querySelectorAll('[data-nav-id]').forEach((link) => {
    const active = link.dataset.navId === activeId;
    link.classList.toggle('app-sidebar__item--active', active);
    if (active) link.setAttribute('aria-current', 'page');
    else link.removeAttribute('aria-current');
  });
  sidebar.querySelectorAll('[data-nav-group]').forEach((toggle) => {
    const list = document.getElementById(toggle.getAttribute('aria-controls'));
    const current = Boolean(list?.querySelector(`[data-nav-id="${CSS.escape(activeId ?? '')}"]`));
    toggle.classList.toggle('app-sidebar__parent--current', current);
    if (current && list) {
      toggle.setAttribute('aria-expanded', 'true');
      list.hidden = false;
    }
  });
}


function readCollapsedPreference() {
  try {
    const value = localStorage.getItem(COLLAPSE_KEY);
    return value === null ? null : value === 'true';
  } catch {
    return null;
  }
}

function saveCollapsedPreference(collapsed) {
  try {
    localStorage.setItem(COLLAPSE_KEY, String(collapsed));
  } catch {
    // storage unavailable (private mode) – preference simply isn't remembered
  }
}

const isDrawerMode = () => window.innerWidth < BP_DRAWER;

function notBuiltYet(label, step) {
  toast.info(`${label} is coming soon`, { description: `This is built in ${step} of the roadmap.` });
}

function navLink(item, activeId) {
  const isActive = item.id === activeId;
  const link = el('a', {
    className: `app-sidebar__item${isActive ? ' app-sidebar__item--active' : ''}`,
    attrs: {
      href: item.href ?? '#', 'aria-current': isActive ? 'page' : null, 'data-label': item.label, 'data-nav-id': item.id,
    },
  }, icon(item.icon), el('span', { className: 'app-sidebar__label', text: item.label }));
  if (item.counter) {
    link.append(el('span', {
      className: 'app-sidebar__counter', text: item.counter, attrs: { 'aria-label': `${item.counter} pending` },
    }));
  }
  if (!item.href) {
    link.addEventListener('click', (event) => {
      event.preventDefault();
      notBuiltYet(item.label, item.step);
    });
  }
  return link;
}

/** Menu entries this user may see; a dropdown keeps only its visible children (or disappears). */
function visibleItems(items, user) {
  return items.flatMap((item) => {
    if (item.children) {
      const children = visibleItems(item.children, user);
      return children.length ? [{ ...item, children }] : [];
    }
    return !item.anyOf || canAny(user, item.anyOf) ? [item] : [];
  });
}

/**
 * A dropdown entry (e.g. Config): a toggle button + its sub-pages. In the collapsed (icons-only)
 * sidebar, clicking it expands the sidebar first so the sub-pages can be read.
 */
function navGroup(item, activeId, shell) {
  const current = item.children.some((child) => child.id === activeId);
  const listId = `app-sidebar-sub-${item.id}`;
  const toggle = el('button', {
    className: `app-sidebar__item app-sidebar__parent${current ? ' app-sidebar__parent--current' : ''}`,
    attrs: {
      type: 'button', 'aria-expanded': String(current), 'aria-controls': listId, 'data-label': item.label,
      'data-nav-group': item.id,
    },
  }, icon(item.icon), el('span', { className: 'app-sidebar__label', text: item.label }),
  icon('chevron-down', 'app-sidebar__chevron'));

  const list = el('ul', { className: 'app-sidebar__sublist', attrs: { id: listId, hidden: !current } });
  item.children.forEach((child) => {
    const link = navLink(child, activeId);
    link.classList.add('app-sidebar__subitem');
    link.replaceChildren(el('span', { className: 'app-sidebar__label', text: child.label }));
    list.append(el('li', {}, link));
  });

  const setOpen = (open) => {
    toggle.setAttribute('aria-expanded', String(open));
    list.hidden = !open;
  };
  toggle.addEventListener('click', () => {
    if (shell.expandIfCollapsed()) {
      setOpen(true);
      return;
    }
    setOpen(toggle.getAttribute('aria-expanded') !== 'true');
  });
  return el('li', {}, toggle, list);
}

// ------------------------------------------------------------------ sidebar

/** What differs between the software shell and the Setup shell. */
const VARIANTS = {
  app: { menu: MENU, logo: 'hexagon-letter-h', product: 'HRMS', home: '/dashboard', navLabel: 'Main', helpLink: true },
  setup: { menu: SETUP_MENU, logo: 'tool', product: 'Setup', home: '/setup', navLabel: 'Setup', helpLink: false },
};

function renderSidebar(sidebarEl, activeId, shell, user, variant) {
  const collapseBtn = el('button', {
    className: 'app-icon-btn app-icon-btn--sm app-sidebar__collapse',
    attrs: { type: 'button', 'aria-label': 'Collapse sidebar' },
  }, icon('layout-sidebar-left-collapse'));
  collapseBtn.addEventListener('click', () => shell.toggle());

  const brand = el('div', { className: 'app-sidebar__brand' },
    el('span', { className: 'app-sidebar__logo' }, icon(variant.logo, 'app-icon--md')),
    el('a', { className: 'app-sidebar__product', text: variant.product, attrs: { href: variant.home } }),
    collapseBtn);

  const nav = el('nav', { className: 'app-sidebar__nav', attrs: { 'aria-label': variant.navLabel } });
  for (const group of variant.menu) {
    const visible = visibleItems(group.items, user);
    if (visible.length === 0) continue;
    if (group.label) nav.append(el('p', { className: 'app-sidebar__group-label', text: group.label }));
    const list = el('ul', { className: 'app-sidebar__list' });
    visible.forEach((item) => list.append(item.children ? navGroup(item, activeId, shell) : el('li', {}, navLink(item, activeId))));
    nav.append(list);
  }

  const footer = el('div', { className: 'app-sidebar__footer' },
    variant.helpLink ? navLink({ id: 'help', label: 'Help Desk', icon: 'lifebuoy', step: 'Phase 2' }, activeId) : null,
    el('div', { className: 'app-sidebar__user' },
      avatar(user.displayName, 'sm'),
      el('div', { className: 'app-sidebar__user-text' },
        el('p', { className: 'app-sidebar__user-name', text: user.displayName }),
        // TODO(employee): show the designation once the employee record exists - Step 4
        el('p', { className: 'app-sidebar__user-role', text: mainRoleLabel(user) }))));

  sidebarEl.replaceChildren(brand, nav, footer);
}

// ------------------------------------------------------------------ header parts

const TONE_CLASS = { success: 'app-avatar--c6', info: 'app-avatar--c4', holiday: 'app-avatar--c5' };

function notificationItem(notification) {
  const when = new Date(Date.now() - notification.minutesAgo * 60 * 1000);
  return el('li', { className: 'dropdown-item align-items-start gap-3 py-2' },
    el('span', { className: `app-avatar ${TONE_CLASS[notification.tone]}` }, icon(notification.icon)),
    el('div', { className: 'flex-grow-1 min-w-0' },
      el('p', { className: 'fw-medium text-primary-strong text-wrap', text: notification.title }),
      el('p', { className: 'text-sm text-secondary-color text-wrap', text: notification.text })),
    el('span', { className: 'text-xs text-secondary-color text-nowrap', text: formatRelative(when) }));
}

function renderBell() {
  const count = el('span', { className: 'app-bell__count', text: String(MOCK_NOTIFICATIONS.length) });
  const bellIcon = icon('bell');
  const trigger = el('button', {
    className: 'app-icon-btn',
    attrs: { type: 'button', 'data-bs-toggle': 'dropdown', 'data-bs-auto-close': 'outside', 'aria-expanded': 'false',
      'aria-label': `Notifications, ${MOCK_NOTIFICATIONS.length} unread` },
  }, bellIcon, count);

  const list = el('ul', { className: 'list-unstyled m-0 py-2' });
  MOCK_NOTIFICATIONS.forEach((n) => list.append(notificationItem(n)));

  const markAll = el('button', { className: 'btn btn-ghost btn-sm', text: 'Mark all as read', attrs: { type: 'button' } });
  markAll.addEventListener('click', () => {
    count.hidden = true;
    trigger.setAttribute('aria-label', 'Notifications, none unread');
    titlePrefix = '';
    document.title = document.title.replace(/^\(\d+\+?\)\s/, '');
    toast.success('All notifications marked as read');
  });

  const panel = el('div', { className: 'dropdown-menu dropdown-menu-end app-bell__panel' },
    el('div', { className: 'app-bell__header' }, el('h3', { text: 'Notifications' }), markAll),
    list,
    el('a', { className: 'app-bell__footer', text: 'View all notifications →', attrs: { href: '#' } }));
  panel.querySelector('.app-bell__footer').addEventListener('click', (event) => {
    event.preventDefault();
    notBuiltYet('Notifications page', 'Step 5');
  });

  titlePrefix = `(${MOCK_NOTIFICATIONS.length}) `;
  document.title = `${titlePrefix}${document.title}`;
  // New-notification animation (§14.1) – real polling arrives in Step 5
  setTimeout(() => bellIcon.classList.add('is-shaking'), 800);
  bellIcon.addEventListener('animationend', () => bellIcon.classList.remove('is-shaking'));

  return el('div', { className: 'app-bell dropdown' }, trigger, panel);
}

function menuItem(label, iconName, onClick, extraClass = '') {
  const item = el('button', { className: `dropdown-item ${extraClass}`.trim(), attrs: { type: 'button' } },
    icon(iconName), document.createTextNode(label));
  item.addEventListener('click', onClick);
  return el('li', {}, item);
}

function renderUserMenu(user) {
  const trigger = el('button', {
    className: 'app-header__user',
    attrs: { type: 'button', 'data-bs-toggle': 'dropdown', 'aria-expanded': 'false', 'aria-label': 'Account menu' },
  }, avatar(user.displayName, 'sm'),
  el('span', { className: 'app-header__user-name', text: user.displayName.split(' ')[0] }),
  icon('chevron-down'));

  const menu = el('ul', { className: 'dropdown-menu dropdown-menu-end' },
    el('li', { className: 'px-3 py-2' },
      el('p', { className: 'fw-semibold text-primary-strong', text: user.displayName }),
      el('p', { className: 'text-sm text-secondary-color', text: user.email })),
    el('li', {}, el('hr', { className: 'dropdown-divider' })),
    menuItem('My Profile', 'user', () => notBuiltYet('My Profile', 'Step 6')),
    menuItem('Preferences', 'palette', () => notBuiltYet('Preferences (theme)', 'Phase 2')),
    menuItem('Change Password', 'key', () => openChangePasswordDialog()),
    menuItem('Help', 'help', () => notBuiltYet('Help Desk', 'Phase 2')),
    el('li', {}, el('hr', { className: 'dropdown-divider' })),
    menuItem('Logout', 'logout', () => logout(), 'dropdown-item--danger'));

  return el('div', { className: 'dropdown' }, trigger, menu);
}

function renderHeader(headerEl, shell, user) {
  const toggle = el('button', {
    className: 'app-icon-btn', attrs: { type: 'button', 'aria-label': 'Toggle menu', 'aria-controls': 'app-sidebar' },
  }, icon('menu-2'));
  toggle.addEventListener('click', () => shell.toggle());

  const isMac = /Mac|iPhone|iPad/.test(navigator.platform);
  const searchInput = el('input', {
    className: 'form-control',
    attrs: { type: 'search', id: 'global-search', placeholder: 'Search employees, pages…', 'aria-label': 'Search' },
  });
  const search = el('div', { className: 'app-header__search' },
    icon('search'), searchInput, el('kbd', { text: isMac ? '⌘ K' : 'Ctrl K' }));
  searchInput.addEventListener('keydown', (event) => {
    if (event.key === 'Enter') notBuiltYet('Global search', 'Step 6');
  });
  // Ctrl/⌘ + K focuses search (command palette comes later – §8.4)
  document.addEventListener('keydown', (event) => {
    if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') {
      event.preventDefault();
      if (isDrawerMode() || window.innerWidth < 768) notBuiltYet('Global search', 'Step 6');
      else searchInput.focus();
    }
  });
  const clockBtn = el('button', {
    className: 'btn btn-primary btn-sm app-clock-btn anim-pulse-ring', attrs: { type: 'button', 'aria-label': 'Clock in' },
  }, icon('fingerprint'), el('span', { className: 'app-header__clock-label', text: 'Clock In' }));
  clockBtn.addEventListener('click', () => notBuiltYet('Clock in / out', 'Step 9'));

  headerEl.replaceChildren(
    toggle, search,
    el('div', { className: 'app-header__spacer' }),
    el('div', { className: 'app-header__actions' },
      createThemeToggle(), can(user, 'setup.access') ? setupLink() : null, clockBtn, renderBell(), renderUserMenu(user)));
}

/** Header button into the Setup area – only for accounts whose Setup role grants Setup. */
function setupLink() {
  return el('a', {
    className: 'btn btn-secondary btn-sm app-header__setup', attrs: { href: '/setup', 'aria-label': 'Setup' },
  }, icon('tool'), el('span', { className: 'app-header__setup-label', text: 'Setup' }));
}

function renderSetupHeader(headerEl, shell, user) {
  const toggle = el('button', {
    className: 'app-icon-btn', attrs: { type: 'button', 'aria-label': 'Toggle menu', 'aria-controls': 'app-sidebar' },
  }, icon('menu-2'));
  toggle.addEventListener('click', () => shell.toggle());

  const back = el('a', {
    className: 'btn btn-secondary btn-sm app-header__back', attrs: { href: '/dashboard', 'aria-label': 'Back to HRMS' },
  }, icon('arrow-left'), el('span', { className: 'app-header__back-label', text: 'Back to HRMS' }));

  headerEl.replaceChildren(
    toggle,
    el('div', { className: 'app-header__area' },
      el('span', { className: 'app-header__area-title', text: 'Setup' }),
      el('span', { className: 'app-header__area-note', text: 'System configuration' })),
    el('div', { className: 'app-header__spacer' }),
    el('div', { className: 'app-header__actions' }, createThemeToggle(), back, renderUserMenu(user)));
}

// ------------------------------------------------------------------ shell behaviour

function createShell(body, sidebarEl) {
  let backdrop = null;
  const tooltips = [];

  const syncTooltips = () => {
    const show = body.classList.contains('app--sidebar-collapsed') && !isDrawerMode();
    tooltips.forEach((tip) => (show ? tip.enable() : tip.disable()));
  };

  const closeDrawer = () => {
    body.classList.remove('app--sidebar-open');
    backdrop?.remove();
    backdrop = null;
  };

  const openDrawer = () => {
    body.classList.add('app--sidebar-open');
    backdrop = el('div', { className: 'app-sidebar-backdrop' });
    backdrop.addEventListener('click', closeDrawer);
    body.append(backdrop);
    sidebarEl.querySelector('.app-sidebar__item')?.focus();
  };

  const setCollapsed = (collapsed, remember) => {
    body.classList.toggle('app--sidebar-collapsed', collapsed);
    if (remember) saveCollapsedPreference(collapsed);
    syncTooltips();
  };

  return {
    closeDrawer,
    init() {
      const saved = readCollapsedPreference();
      setCollapsed(saved ?? (window.innerWidth >= BP_DRAWER && window.innerWidth < BP_EXPANDED), false);
      if (window.bootstrap?.Tooltip) {
        sidebarEl.querySelectorAll('.app-sidebar__item:not(.app-sidebar__subitem)').forEach((item) => {
          tooltips.push(new window.bootstrap.Tooltip(item, {
            title: item.dataset.label, placement: 'right', trigger: 'hover focus', delay: { show: 300, hide: 0 },
          }));
        });
        syncTooltips();
      }
      document.addEventListener('keydown', (event) => {
        if (event.key === 'Escape' && body.classList.contains('app--sidebar-open')) closeDrawer();
      });
      window.addEventListener('resize', () => {
        if (!isDrawerMode()) closeDrawer();
        syncTooltips();
      });
    },
    /** Icons-only sidebar → expand it (remembered) and return true; otherwise false. */
    expandIfCollapsed() {
      if (isDrawerMode() || !body.classList.contains('app--sidebar-collapsed')) return false;
      setCollapsed(false, true);
      return true;
    },
    toggle() {
      if (isDrawerMode()) {
        if (body.classList.contains('app--sidebar-open')) closeDrawer();
        else openDrawer();
      } else {
        setCollapsed(!body.classList.contains('app--sidebar-collapsed'), true);
      }
    },
  };
}

/**
 * Renders the shell into a page that has the §8.5 skeleton:
 * <aside id="app-sidebar">, <header id="app-header">, <main id="page-content">, <div id="toast-stack">.
 */
export function initLayout({ active, user } = {}) {
  mountShell('app', active, user);
}

/**
 * The Setup area shell: own menu (Company, Users & Roles), Setup brand, "Back to HRMS" header and a
 * distinct look (body class app--setup). Pages still check setup.access via the APIs.
 */
export function initSetupLayout({ active, user } = {}) {
  mountShell('setup', active, user);
}

function mountShell(variantName, active, user) {
  if (!user) throw new Error('layout.js: pass the signed-in user (await requireUser() first)');
  const body = document.body;
  const sidebarEl = document.getElementById('app-sidebar');
  const headerEl = document.getElementById('app-header');
  if (!sidebarEl || !headerEl) throw new Error('layout.js: page is missing #app-sidebar or #app-header');

  body.classList.toggle('app--setup', variantName === 'setup');
  const shell = createShell(body, sidebarEl);
  activeShell = shell;
  renderSidebar(sidebarEl, active, shell, user, VARIANTS[variantName]);
  if (variantName === 'setup') renderSetupHeader(headerEl, shell, user);
  else renderHeader(headerEl, shell, user);
  shell.init();
}
