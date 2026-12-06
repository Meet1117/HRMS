/**
 * roles.js – Setup → Roles: the Setup roles. Pick a role (or Add Role), set its name, whether it can
 * open Setup, and tick the pages of the software it may reach. Saved as one complete page list.
 * Administrator is shown read-only (always every page + Setup). Needs setup.access.
 */
import { can } from '../../core/auth.js';
import { pageSignal, guardLeave } from '../../core/page.js';
import { api } from '../../core/api.js';
import { el, toast, confirm, skeleton, noAccessState, setButtonLoading } from '../../core/ui.js';
import { buildField, fillForm, readForm, showFieldErrors, clearFieldErrors, setFieldError } from '../../core/form.js';

const FORM_ID = 'setup-role-form';

// Elements of the page now shown (set by mount – the router swaps the page's <main>)
let roleListEl;
let editorEl;
let actionBarEl;
let saveBtnEl;
let deleteBtnEl;

/**
 * Page state: page catalogue, role list, the open role (null id = a new, unsaved role), what was
 * saved and what is on screen now ({ name, description, setupAccess, pages: Set }).
 */
let state;

/** Called by app.js / router.js each time the page is shown. */
export async function mount({ user, main }) {
  if (!can(user, 'setup.access')) {
    main.replaceChildren(noAccessState());
    return;
  }
  roleListEl = main.querySelector('#role-list');
  editorEl = main.querySelector('#role-editor');
  actionBarEl = main.querySelector('#action-bar');
  saveBtnEl = main.querySelector('#save-btn');
  deleteBtnEl = main.querySelector('#delete-role-btn');
  state = { pages: [], roles: [], role: null, saved: null, edited: null };
  bindPageActions();
  await loadPage();
}

// ------------------------------------------------------------------ loading

async function loadPage(openId = null) {
  const loading = skeleton(editorEl, { lines: 8 });
  try {
    [state.pages, state.roles] = await Promise.all([api.get('/setup-roles/pages'), api.get('/setup-roles')]);
    loading.clear();
    await openRole(openId ?? state.roles[0].id);
  } catch (error) {
    loading.clear();
    editorEl.replaceChildren(el('p', { className: 'text-danger', text: `Couldn't load the Setup roles. ${error.message}` }));
  }
}

async function openRole(roleId) {
  const loading = skeleton(editorEl, { lines: 8 });
  const role = await api.get(`/setup-roles/${roleId}`);
  loading.clear();
  show(role);
}

function openNewRole() {
  show({ id: null, name: '', description: '', setupAccess: false, system: false, allPages: false, pages: [], userCount: 0 });
  document.getElementById(`${FORM_ID}-name`)?.focus();
}

function show(role) {
  state.role = role;
  state.saved = snapshot(role);
  state.edited = snapshot(role);
  renderRoleList();
  renderHeader();
  renderEditor();
  updateActionBar();
}

const snapshot = (role) => ({
  name: role.name ?? '', description: role.description ?? '', setupAccess: role.setupAccess, pages: new Set(role.pages),
});

// ------------------------------------------------------------------ rendering

function renderRoleList() {
  const items = state.roles.map((role) => {
    const isActive = state.role?.id === role.id;
    const button = el('button', {
      className: `app-role-list__item${isActive ? ' is-active' : ''}`,
      attrs: { type: 'button', role: 'listitem', 'aria-current': isActive ? 'true' : null, title: `${role.userCount} user(s)` },
    },
    el('span', { className: 'app-role-list__name', text: role.name }),
    el('span', { className: 'app-role-list__count', text: String(role.userCount), attrs: { 'aria-label': `${role.userCount} users` } }));
    button.addEventListener('click', () => switchTo(() => openRole(role.id), role.id));
    return button;
  });
  if (state.role && state.role.id === null) {
    items.push(el('div', { className: 'app-role-list__item is-active', attrs: { role: 'listitem', 'aria-current': 'true' } },
      el('span', { className: 'app-role-list__name', text: state.edited?.name || 'New role' }),
      el('span', { className: 'app-role-list__count', text: 'New' })));
  }
  roleListEl.replaceChildren(...items);
}

function renderHeader() {
  const role = state.role;
  document.getElementById('role-title').textContent = role.id === null ? 'New Setup role' : role.name;
  document.getElementById('role-subtitle').textContent = role.id === null
    ? 'Not saved yet'
    : `Held by ${role.userCount} ${role.userCount === 1 ? 'user' : 'users'}`;
  renderBadge();

  const notice = role.allPages
    ? 'Administrator always has every page and Setup – including pages added later – so it can’t be changed or deleted.'
    : (role.system ? 'Built-in role: new accounts get it by default. You can change its pages, but not delete it.' : null);
  document.getElementById('role-notice').hidden = !notice;
  document.getElementById('role-notice-text').textContent = notice ?? '';
  deleteBtnEl.hidden = role.id === null || role.system;
}

function renderBadge() {
  const role = state.role;
  const count = role.allPages ? state.pages.length : state.edited.pages.size;
  document.getElementById('role-badge').replaceChildren(role.allPages
    ? el('span', { className: 'app-badge app-badge--info', text: 'Every page + Setup' })
    : el('span', { className: 'app-badge app-badge--neutral', text: `${count} of ${state.pages.length} pages` }));
}

function renderEditor() {
  const readOnly = state.role.allPages;
  const form = el('form', { className: 'app-form-grid app-form-grid--2 mb-5', attrs: { id: FORM_ID, novalidate: true } },
    buildField({ name: 'name', label: 'Role name', required: true, maxLength: 100, requiredMessage: 'Enter a name.' }, { idPrefix: FORM_ID }),
    buildField({ name: 'description', label: 'Description', maxLength: 255 }, { idPrefix: FORM_ID }));
  fillForm(form, state.edited);
  form.addEventListener('submit', (event) => event.preventDefault());
  form.addEventListener('input', () => {
    const values = readForm(form);
    state.edited.name = values.name ?? '';
    state.edited.description = values.description ?? '';
    if (state.role.id === null) renderRoleList();
    updateActionBar();
  });

  const switchId = `${FORM_ID}-setup-access`;
  const setupSwitch = el('input', {
    className: 'form-check-input', attrs: { type: 'checkbox', role: 'switch', id: switchId, checked: state.edited.setupAccess },
  });
  setupSwitch.addEventListener('change', () => {
    state.edited.setupAccess = setupSwitch.checked;
    updateActionBar();
  });
  const setupField = el('div', { className: 'app-field app-field--full' },
    el('div', { className: 'form-check form-switch' }, setupSwitch,
      el('label', { className: 'form-check-label fw-medium', text: 'Can open Setup', attrs: { for: switchId } })),
    el('p', { className: 'form-text', text: 'Accounts with this role see the Setup button and can manage company details, users and roles.' }));
  form.append(setupField);

  const groups = new Map();
  state.pages.forEach((page) => {
    if (!groups.has(page.menuGroup)) groups.set(page.menuGroup, []);
    groups.get(page.menuGroup).push(page);
  });
  const sections = [...groups.entries()].map(([group, pages]) => pageGroup(group, pages, readOnly));

  if (readOnly) {
    form.querySelectorAll('input, textarea, select').forEach((control) => { control.disabled = true; });
  }
  editorEl.replaceChildren(form,
    el('h3', { className: 'app-card__title mb-1', text: 'Pages this role can reach' }),
    el('p', { className: 'text-sm text-secondary-color mb-4', text: 'Unticked pages are hidden and blocked, whatever the software roles allow.' }),
    ...sections);
}

function pageGroup(group, pages, readOnly) {
  const rows = pages.map((page) => {
    const id = `page-${page.code}`;
    const checked = state.role.allPages || state.edited.pages.has(page.code);
    const checkbox = el('input', { className: 'form-check-input', attrs: { type: 'checkbox', id, checked, disabled: readOnly } });
    const row = el('div', { className: `app-perm-row${checked ? ' is-granted' : ''}` }, checkbox,
      el('label', { className: 'app-perm-row__label', attrs: { for: id } },
        el('span', { className: 'app-perm-row__description', text: page.name })));
    checkbox.addEventListener('change', () => {
      if (checkbox.checked) state.edited.pages.add(page.code);
      else state.edited.pages.delete(page.code);
      row.classList.toggle('is-granted', checkbox.checked);
      renderBadge();
      updateActionBar();
    });
    return { row, checkbox, page };
  });

  const legend = el('legend', { className: 'app-perm-group__title d-flex align-items-center justify-content-between' },
    el('span', { text: group }));
  if (!readOnly) {
    const toggleAll = el('button', { className: 'btn btn-ghost btn-sm', attrs: { type: 'button' } });
    const sync = () => {
      const allOn = rows.every(({ checkbox }) => checkbox.checked);
      toggleAll.textContent = allOn ? 'Clear all' : 'Select all';
      toggleAll.setAttribute('aria-label', `${allOn ? 'Clear' : 'Select'} all ${group} pages`);
    };
    toggleAll.addEventListener('click', () => {
      const turnOn = !rows.every(({ checkbox }) => checkbox.checked);
      rows.forEach(({ checkbox }) => {
        if (checkbox.checked !== turnOn) {
          checkbox.checked = turnOn;
          checkbox.dispatchEvent(new Event('change'));
        }
      });
      sync();
    });
    rows.forEach(({ checkbox }) => checkbox.addEventListener('change', sync));
    sync();
    legend.append(toggleAll);
  }
  return el('fieldset', { className: 'app-perm-group' }, legend, ...rows.map(({ row }) => row));
}

// ------------------------------------------------------------------ unsaved changes & saving

function isDirty() {
  if (!state.role || state.role.allPages) return false;
  if (state.role.id === null) return true;
  const a = state.saved;
  const b = state.edited;
  return a.name.trim() !== b.name.trim() || a.description.trim() !== b.description.trim()
    || a.setupAccess !== b.setupAccess || a.pages.size !== b.pages.size || [...b.pages].some((code) => !a.pages.has(code));
}

function updateActionBar() {
  actionBarEl.hidden = !isDirty();
  document.getElementById('action-bar-text').textContent = state.role?.id === null ? 'New role – not saved yet' : 'Unsaved changes';
}

/** Leaves the open role, asking first if it has unsaved changes. */
async function switchTo(open, targetId = undefined) {
  if (targetId !== undefined && targetId === state.role?.id) return;
  if (isDirty()) {
    const { confirmed } = await confirm({
      title: 'Discard unsaved changes?',
      message: state.role.id === null ? 'The new role hasn’t been saved.' : `Your changes to ${state.role.name} haven't been saved.`,
      confirmText: 'Discard Changes',
      variant: 'warning',
    });
    if (!confirmed) return;
  }
  await open();
}

function bindPageActions() {
  document.getElementById('add-role-btn').addEventListener('click', () => switchTo(async () => openNewRole()));
  document.getElementById('discard-btn').addEventListener('click', () => {
    if (state.role.id === null) {
      openRole(state.roles[0].id);
    } else {
      show(state.role);
    }
  });
  saveBtnEl.addEventListener('click', saveRole);
  deleteBtnEl.addEventListener('click', deleteRole);
  window.addEventListener('beforeunload', (event) => {
    if (isDirty()) event.preventDefault();
  }, { signal: pageSignal() });
  // Leaving through the app (menu, Back) – ask like switching roles does
  guardLeave(async () => !isDirty() || (await confirm({
    title: 'Discard unsaved changes?',
    message: state.role.id === null ? 'The new role hasn’t been saved.' : `Your changes to ${state.role.name} haven't been saved.`,
    confirmText: 'Discard Changes',
    variant: 'warning',
  })).confirmed);
}

async function saveRole() {
  const form = document.getElementById(FORM_ID);
  clearFieldErrors(form);
  const nameInput = form.elements.namedItem('name');
  if (!state.edited.name.trim()) {
    setFieldError(nameInput, 'Enter a name.');
    nameInput.focus();
    return;
  }
  const role = state.role;
  const isNew = role.id === null;
  if (!isNew && role.userCount > 0) {
    const { confirmed } = await confirm({
      title: `Save ${state.edited.name.trim()}?`,
      message: `${role.userCount} ${role.userCount === 1 ? 'user gets' : 'users get'} the change on their next click.`,
      confirmText: 'Save Role',
    });
    if (!confirmed) return;
  }

  const payload = {
    name: state.edited.name.trim(),
    description: state.edited.description.trim() || null,
    setupAccess: state.edited.setupAccess,
    pages: [...state.edited.pages],
    version: role.version ?? null,
  };
  const restore = setButtonLoading(saveBtnEl, 'Saving…');
  try {
    const saved = isNew
      ? await api.post('/setup-roles', payload, { silent: true })
      : await api.put(`/setup-roles/${role.id}`, payload, { silent: true });
    restore();
    toast.success(isNew ? 'Role created' : 'Role saved', { description: `${saved.name} allows ${saved.pages.length} pages.` });
    state.roles = await api.get('/setup-roles');
    show(saved);
  } catch (error) {
    restore();
    if (error.errorCode === 'CONCURRENT_MODIFICATION') {
      toast.error('Someone else changed this role', { description: 'We reloaded it – please make your changes again.' });
      await loadPage(role.id);
    } else if (!showFieldErrors(form, error.fieldErrors)) {
      toast.error("Couldn't save the role", { description: error.message });
    }
  }
}

async function deleteRole() {
  const role = state.role;
  const { confirmed } = await confirm({
    title: `Delete ${role.name}?`,
    message: role.userCount > 0
      ? `${role.userCount} ${role.userCount === 1 ? 'user has' : 'users have'} this role. Give them another Setup role first.`
      : 'The role is removed for good. No account uses it.',
    confirmText: 'Delete Role',
    variant: 'danger',
  });
  if (!confirmed) return;
  try {
    await api.delete(`/setup-roles/${role.id}`, { silent: true });
    toast.success('Role deleted');
    state.role = null;
    await loadPage();
  } catch (error) {
    toast.error("Couldn't delete the role", { description: error.message });
  }
}
