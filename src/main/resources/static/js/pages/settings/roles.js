/**
 * roles.js – Roles & Permissions (Super Admin). Pick a role, tick what it may do and, for scoped
 * permissions, how much data it covers. Saved as one complete list (PUT /roles/{id}/permissions).
 * Users with role.view but not role.manage see the same screen read-only.
 */
import { can } from '../../core/auth.js';
import { pageSignal, guardLeave } from '../../core/page.js';
import { api } from '../../core/api.js';
import { el, toast, confirm, skeleton, noAccessState, setButtonLoading } from '../../core/ui.js';

const MODULE_LABELS = {
  dashboard: 'Dashboard',
  profile: 'My Profile',
  directory: 'Directory & Org Chart',
  employee: 'Employees',
  branch: 'Config – Branches',
  department: 'Config – Departments',
  designation: 'Config – Designations',
  grade: 'Config – Grades',
  employment_type: 'Config – Employment Types',
  shift: 'Config – Shifts',
  weekly_off: 'Config – Weekly Offs',
  holiday: 'Holidays',
  attendance: 'Attendance',
  leave: 'Leave',
  announcement: 'Announcements',
  policy: 'Policies',
  report: 'Reports',
  role: 'Roles & Permissions',
};

const SCOPES = [
  ['SELF', 'Own only'],
  ['TEAM', 'Team'],
  ['DEPARTMENT', 'Department'],
  ['BRANCH', 'Branch'],
  ['ALL', 'Everyone'],
];
const DEFAULT_SCOPE = 'SELF'; // narrowest – the admin widens it on purpose

// Elements of the page now shown (set by mount – the router swaps the page's <main>)
let roleListEl;
let matrixEl;
let actionBarEl;
let saveBtnEl;
let canEdit;

/** Page state: the catalogue, the roles, the open role and the ticks currently on screen. */
let state;

/** Called by app.js / router.js each time the page is shown. */
export async function mount({ user, main }) {
  if (!can(user, 'role.view')) {
    main.replaceChildren(noAccessState());
    return;
  }
  roleListEl = main.querySelector('#role-list');
  matrixEl = main.querySelector('#permission-matrix');
  actionBarEl = main.querySelector('#action-bar');
  saveBtnEl = main.querySelector('#save-btn');
  canEdit = can(user, 'role.manage');
  state = { catalogue: [], roles: [], role: null, saved: new Map(), edited: new Map() };
  bindPageActions();
  await loadPage();
}

// ------------------------------------------------------------------ loading

async function loadPage() {
  const loading = skeleton(matrixEl, { lines: 8 });
  try {
    [state.catalogue, state.roles] = await Promise.all([api.get('/permissions'), api.get('/roles')]);
    loading.clear();
    renderRoleList();
    await openRole(state.roles[0].id);
  } catch (error) {
    loading.clear();
    matrixEl.replaceChildren(el('p', { className: 'text-danger', text: `Couldn't load roles. ${error.message}` }));
  }
}

async function openRole(roleId) {
  const loading = skeleton(matrixEl, { lines: 8 });
  const role = await api.get(`/roles/${roleId}`);
  loading.clear();
  state.role = role;
  state.saved = new Map(role.permissions.map((p) => [p.code, p.scope]));
  state.edited = new Map(state.saved);
  renderRoleList();
  renderRoleHeader();
  renderMatrix();
  updateActionBar();
}

// ------------------------------------------------------------------ rendering

function renderRoleList() {
  roleListEl.replaceChildren(...state.roles.map((role) => {
    const isActive = state.role?.id === role.id;
    const button = el('button', {
      className: `app-role-list__item${isActive ? ' is-active' : ''}`,
      attrs: { type: 'button', role: 'listitem', 'aria-current': isActive ? 'true' : null },
    },
    el('span', { className: 'app-role-list__name', text: role.name }),
    el('span', { className: 'app-role-list__count', text: role.allPermissions ? 'All' : String(role.permissionCount) }));
    button.addEventListener('click', () => switchRole(role.id));
    return button;
  }));
}

function renderRoleHeader() {
  const role = state.role;
  document.getElementById('role-title').textContent = role.name;
  document.getElementById('role-description').textContent = role.description ?? '';
  const badgeEl = document.getElementById('role-badge');
  badgeEl.replaceChildren(role.allPermissions
    ? el('span', { className: 'app-badge app-badge--info', text: 'All permissions' })
    : el('span', { className: 'app-badge app-badge--neutral', text: `${state.saved.size} of ${state.catalogue.length}` }));

  const noticeEl = document.getElementById('role-notice');
  const notice = role.allPermissions
    ? 'Super Admin always has every permission, including new ones, so the system can never lock its admins out. It can’t be edited.'
    : (!canEdit ? 'You can view these permissions but not change them.' : null);
  noticeEl.hidden = !notice;
  document.getElementById('role-notice-text').textContent = notice ?? '';
}

function renderMatrix() {
  const readOnly = !canEdit || state.role.allPermissions;
  const byModule = new Map();
  for (const permission of state.catalogue) {
    if (!byModule.has(permission.module)) byModule.set(permission.module, []);
    byModule.get(permission.module).push(permission);
  }
  const sections = [...byModule.entries()].map(([module, permissions]) =>
    el('fieldset', { className: 'app-perm-group' },
      el('legend', { className: 'app-perm-group__title', text: MODULE_LABELS[module] ?? module }),
      ...permissions.map((permission) => permissionRow(permission, readOnly))));
  matrixEl.replaceChildren(...sections);
}

function permissionRow(permission, readOnly) {
  const id = `perm-${permission.code.replaceAll('.', '-')}`;
  const granted = state.role.allPermissions || state.edited.has(permission.code);
  const checkbox = el('input', {
    className: 'form-check-input',
    attrs: { type: 'checkbox', id, checked: granted, disabled: readOnly },
  });
  const label = el('label', { className: 'app-perm-row__label', attrs: { for: id } },
    el('span', { className: 'app-perm-row__description', text: permission.description }),
    el('code', { className: 'app-perm-row__code', text: permission.code }));
  const row = el('div', { className: `app-perm-row${granted ? ' is-granted' : ''}` }, checkbox, label);

  let scopeSelect = null;
  if (permission.hasScope) {
    const current = state.role.allPermissions ? 'ALL' : (state.edited.get(permission.code) ?? DEFAULT_SCOPE);
    scopeSelect = el('select', {
      className: 'form-select form-select-sm app-perm-row__scope',
      attrs: { 'aria-label': `Data scope for ${permission.description}`, disabled: readOnly || !granted },
    }, ...SCOPES.map(([value, text]) => el('option', { text, attrs: { value, selected: value === current } })));
    scopeSelect.addEventListener('change', () => {
      state.edited.set(permission.code, scopeSelect.value);
      updateActionBar();
    });
    row.append(scopeSelect);
  }

  checkbox.addEventListener('change', () => {
    if (checkbox.checked) {
      state.edited.set(permission.code, permission.hasScope ? scopeSelect.value : null);
    } else {
      state.edited.delete(permission.code);
    }
    row.classList.toggle('is-granted', checkbox.checked);
    if (scopeSelect) scopeSelect.disabled = !checkbox.checked;
    updateActionBar();
  });
  return row;
}

// ------------------------------------------------------------------ unsaved changes & saving

function isDirty() {
  if (state.edited.size !== state.saved.size) return true;
  for (const [code, scope] of state.edited) {
    if (!state.saved.has(code) || state.saved.get(code) !== scope) return true;
  }
  return false;
}

function updateActionBar() {
  actionBarEl.hidden = !isDirty();
}

async function switchRole(roleId) {
  if (roleId === state.role?.id) return;
  if (isDirty()) {
    const { confirmed } = await confirm({
      title: 'Discard unsaved changes?',
      message: `Your changes to ${state.role.name} haven't been saved.`,
      confirmText: 'Discard Changes',
      variant: 'warning',
    });
    if (!confirmed) return;
  }
  await openRole(roleId);
}

function bindPageActions() {
  document.getElementById('discard-btn').addEventListener('click', () => {
    state.edited = new Map(state.saved);
    renderMatrix();
    updateActionBar();
  });
  saveBtnEl.addEventListener('click', saveChanges);
  window.addEventListener('beforeunload', (event) => {
    if (isDirty()) event.preventDefault();
  }, { signal: pageSignal() });
  // Leaving through the app (menu, Back) – ask like switching roles does
  guardLeave(async () => !isDirty() || (await confirm({
    title: 'Discard unsaved changes?',
    message: `Your changes to ${state.role.name} haven't been saved.`,
    confirmText: 'Discard Changes',
    variant: 'warning',
  })).confirmed);
}

async function saveChanges() {
  const role = state.role;
  const { confirmed } = await confirm({
    title: `Save permissions for ${role.name}?`,
    message: 'Everyone with this role gets the change on their next click.',
    confirmText: 'Save Permissions',
  });
  if (!confirmed) return;

  const restore = setButtonLoading(saveBtnEl, 'Saving…');
  try {
    const permissions = [...state.edited].map(([code, scope]) => ({ code, scope }));
    await api.put(`/roles/${role.id}/permissions`, { version: role.version, permissions }, { silent: true });
    restore();
    toast.success('Permissions saved', { description: `${role.name} now has ${permissions.length} permissions.` });
    state.roles = await api.get('/roles');
    state.role = null;
    await openRole(role.id);
  } catch (error) {
    restore();
    if (error.errorCode === 'CONCURRENT_MODIFICATION') {
      toast.error('Someone else changed this role', { description: 'We reloaded it – please make your changes again.' });
      await openRole(role.id);
    } else {
      toast.error("Couldn't save permissions", { description: error.message });
    }
  }
}
