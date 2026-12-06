/**
 * user-edit.js – Setup → Users → one account, on its own page (/setup/users/{id}, or /setup/users/new).
 *
 *   Left:  the details form – name, email, username, contact no., ONE Setup role, software roles.
 *   Right: (existing accounts) status, password email, unlock, deactivate / activate, delete for good;
 *          below: the account's latest sign-ins (Setup → User Logs).
 *
 * Everyone keeps the Employee role; nobody changes their own roles, deactivates or deletes themselves
 * (the API refuses as well). Needs setup.access.
 */
import { can } from '../../core/auth.js';
import { api } from '../../core/api.js';
import { el, icon, toast, confirm, badge, avatar, emptyState, noAccessState, skeleton, setButtonLoading } from '../../core/ui.js';
import {
  buildField, fillForm, readForm, setFieldError, showFieldErrors, validateRequired, bindRequiredValidation,
  clearFieldErrors,
} from '../../core/form.js';
import { formatDateTime, formatRelative, formatDevice, formatIp, EMPTY } from '../../core/format.js';
import { navigate } from '../../core/router.js';
import { pageSignal, guardLeave } from '../../core/page.js';

const EMPLOYEE_ROLE = 'EMPLOYEE';
const FORM_ID = 'user-form';
const RECENT_SIGN_INS = 8;

/** Called by app.js / router.js each time the page is shown. */
export async function mount({ user, main }) {
  if (!can(user, 'setup.access')) {
    main.replaceChildren(noAccessState());
    return;
  }
  const host = main.querySelector('#user-edit');
  const userId = main.dataset.userId === 'new' ? null : Number(main.dataset.userId);
  const loading = skeleton(host, { lines: 8 });

  let setupRoles;
  let softwareRoles;
  let record = null;
  try {
    [setupRoles, softwareRoles, record] = await Promise.all([
      api.get('/setup-roles/options'), api.get('/roles/options'),
      userId ? api.get(`/users/${userId}`, { silent: true }) : Promise.resolve(null),
    ]);
  } catch (error) {
    loading.clear();
    host.replaceChildren(error.status === 404
      ? emptyState({ iconName: 'user', title: 'User not found', text: 'It may have been deleted.', action: { label: 'All users', href: '/setup/users' } })
      : el('p', { className: 'text-danger', text: `Couldn't load the user. ${error.message}` }));
    return;
  }
  loading.clear();

  const page = { user, host, record, setupRoles, softwareRoles, dirty: () => false };
  render(page);

  // Unsaved changes: ask before leaving through the app, and when closing the tab
  guardLeave(async () => !page.dirty() || (await confirm({
    title: 'Discard changes?', message: "What you typed hasn't been saved.", confirmText: 'Discard Changes', variant: 'warning',
  })).confirmed);
  window.addEventListener('beforeunload', (event) => {
    if (page.dirty()) event.preventDefault();
  }, { signal: pageSignal() });
}

// ------------------------------------------------------------------ layout

function render(page) {
  const { record } = page;
  document.getElementById('user-title').textContent = record ? record.displayName : 'Add user';
  document.getElementById('user-crumb').textContent = record ? record.displayName : 'Add user';
  document.getElementById('user-subtitle').textContent = record
    ? `@${record.username}${record.id === page.user.id ? ' · this is you' : ''}`
    : 'They get an email with a link to choose their password.';

  const formCard = el('section', { className: 'app-card', attrs: { 'aria-labelledby': 'user-form-title' } },
    el('h2', { className: 'app-card__title mb-4', text: 'Details', attrs: { id: 'user-form-title' } }),
    detailsForm(page));
  const side = record ? sidePanel(page) : newUserHelp();
  page.host.replaceChildren(
    el('div', { className: 'app-grid app-grid--2-1 align-items-start' }, formCard, side),
    record ? recentSignIns(record) : null);
}

// ------------------------------------------------------------------ details form

function fieldDefs(page) {
  const self = page.record?.id === page.user.id;
  return [
    { name: 'firstName', label: 'First name', required: true, maxLength: 50, requiredMessage: 'Enter the first name.' },
    { name: 'lastName', label: 'Last name', maxLength: 50 },
    {
      name: 'email', label: 'Email', type: 'email', required: true, maxLength: 150, full: true,
      requiredMessage: 'Enter the email address.', help: 'The invitation and password links are sent here.',
    },
    {
      name: 'username', label: 'Username', required: true, maxLength: 50, requiredMessage: 'Enter a username.',
      help: 'Used to sign in, e.g. meet.patel or meet@gmail.com.',
    },
    { name: 'phone', label: 'Contact no.', type: 'tel', maxLength: 20, placeholder: '+91 98765 43210' },
    {
      name: 'setupRoleId', label: 'Setup role', type: 'select', numeric: true, required: true, full: true,
      emptyLabel: 'Select a Setup role', requiredMessage: 'Choose a Setup role.',
      options: page.setupRoles.map((role) => ({ value: role.id, label: role.setupAccess ? `${role.name} – can open Setup` : role.name })),
      help: self ? "You can't change your own roles." : 'Decides which pages of the software the account can reach, and whether it can open Setup.',
    },
    {
      name: 'roles', label: 'Software roles', type: 'checkboxes', full: true,
      options: page.softwareRoles.map((role) => ({ value: role.code, label: role.name })),
      help: self ? "You can't change your own roles." : 'What the person can do inside the pages, and on whose data. Everyone is an Employee.',
    },
  ];
}

function detailsForm(page) {
  const { record } = page;
  const self = record?.id === page.user.id;
  const form = el('form', { className: 'app-form-grid app-form-grid--2', attrs: { id: FORM_ID, novalidate: true } },
    ...fieldDefs(page).map((def) => buildField(def, { idPrefix: FORM_ID })));
  fillForm(form, record ?? { roles: [EMPLOYEE_ROLE] });
  form.querySelectorAll('input[name="roles"]').forEach((box) => {
    if (box.value === EMPLOYEE_ROLE) {
      box.checked = true;
      box.disabled = true;
    }
    if (self) box.disabled = true;
  });
  if (self) form.elements.namedItem('setupRoleId').disabled = true;
  bindRequiredValidation(form);

  let saved = JSON.stringify(readForm(form));
  page.dirty = () => JSON.stringify(readForm(form)) !== saved;

  const saveBtn = el('button', { className: 'btn btn-primary', attrs: { type: 'submit' } },
    icon('check'), document.createTextNode(record ? 'Save Changes' : 'Add User & Send Invite'));
  const cancelLink = el('a', { className: 'btn btn-secondary', text: 'Cancel', attrs: { href: '/setup/users' } });
  form.append(el('div', { className: 'app-form-actions app-field--full' }, cancelLink, saveBtn));

  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    clearFieldErrors(form);
    if (!validateRequired(form)) return;
    const values = readForm(form);
    const payload = {
      ...values,
      setupRoleId: values.setupRoleId ?? record?.setupRoleId ?? null,        // disabled controls aren't read
      roles: self ? record.roles : [...new Set([EMPLOYEE_ROLE, ...(values.roles ?? [])])],
      version: record?.version ?? null,
    };
    const restore = setButtonLoading(saveBtn, 'Saving…');
    try {
      if (record) {
        const updated = await api.put(`/users/${record.id}`, payload, { silent: true });
        saved = JSON.stringify(readForm(form));
        toast.success('User saved');
        page.record = updated;
        render(page);
      } else {
        const created = await api.post('/users', payload, { silent: true });
        saved = JSON.stringify(readForm(form));
        toast.success('User added', { description: `An invitation was emailed to ${created.email}.` });
        await navigate(`/setup/users/${created.id}`, { replace: true });
      }
    } catch (error) {
      restore();
      if (error.errorCode === 'CONCURRENT_MODIFICATION') {
        toast.error('Someone else changed this user', { description: 'Reload the page to see their changes.' });
      } else if (!showFieldErrors(form, error.fieldErrors)) {
        if (error.fieldErrors?.roles) setFieldError(form.querySelector('input[name="roles"]'), error.fieldErrors.roles);
        else toast.error("Couldn't save", { description: error.message });
      }
    }
  });
  return form;
}

// ------------------------------------------------------------------ right column

function newUserHelp() {
  return el('aside', { className: 'app-card' },
    el('h2', { className: 'app-card__title mb-2', text: 'What happens next' }),
    el('p', { className: 'text-sm text-secondary-color', text: 'The person gets an email with a link to choose their password (valid for 72 hours). They then sign in with the username above.' }),
    el('p', { className: 'text-sm text-secondary-color mt-2', text: 'To connect the account to an employee record, enter this username in the employee\'s "Assign User" field.' }));
}

function sidePanel(page) {
  const { record } = page;
  const self = record.id === page.user.id;

  const status = el('section', { className: 'app-card', attrs: { 'aria-label': 'Account' } },
    el('div', { className: 'd-flex align-items-center gap-3 mb-4' },
      avatar(record.displayName, 'md'),
      el('div', { className: 'min-w-0' },
        el('p', { className: 'fw-semibold text-primary-strong text-truncate', text: record.displayName }),
        badge(record.status))),
    el('dl', { className: 'app-desc-list text-sm' },
      el('dt', { text: 'Setup role' }), el('dd', { text: record.setupRoleName ?? EMPTY }),
      el('dt', { text: 'Employee' }), el('dd', { text: record.employeeLabel ?? 'Not assigned' }),
      el('dt', { text: 'Last sign-in' }),
      el('dd', { text: record.lastLoginAt ? formatRelative(record.lastLoginAt) : 'Never', attrs: { title: record.lastLoginAt ? formatDateTime(record.lastLoginAt) : null } })));

  const actions = el('div', { className: 'app-account-actions' });
  if (record.active) {
    actions.append(actionButton(record.status === 'INVITED' ? 'Resend invitation' : 'Send password reset link', 'mail',
      () => sendPasswordEmail(page)));
  }
  if (record.status === 'LOCKED') {
    actions.append(actionButton('Unlock account', 'lock', () => runAction(page, `/users/${record.id}/unlock`, 'Account unlocked')));
  }
  if (!self) {
    actions.append(record.active
      ? actionButton('Deactivate account', 'circle-off', () => deactivate(page))
      : actionButton('Activate account', 'circle-check', () => runAction(page, `/users/${record.id}/activate`, 'Account activated')));
  }
  const actionsCard = el('section', { className: 'app-card', attrs: { 'aria-label': 'Account actions' } },
    el('h2', { className: 'app-card__title mb-3', text: 'Account' }),
    actions.childElementCount ? actions : el('p', { className: 'text-sm text-secondary-color', text: 'Nothing to do for your own account here.' }));

  const column = el('div', { className: 'd-flex flex-column gap-4' }, status, actionsCard);
  if (!self) {
    const deleteBtn = el('button', { className: 'btn btn-danger', attrs: { type: 'button' } },
      icon('trash'), document.createTextNode('Delete user'));
    deleteBtn.addEventListener('click', () => deleteUser(page));
    column.append(el('section', { className: 'app-card app-card--danger', attrs: { 'aria-label': 'Danger zone' } },
      el('h2', { className: 'app-card__title mb-1', text: 'Delete user' }),
      el('p', { className: 'text-sm text-secondary-color mb-3', text: 'Removes the account for good – it can’t be undone. Its sign-in logs are kept.' }),
      deleteBtn));
  }
  return column;
}

function actionButton(label, iconName, onClick) {
  const button = el('button', { className: 'btn btn-secondary', attrs: { type: 'button' } },
    icon(iconName), document.createTextNode(label));
  button.addEventListener('click', () => onClick(button));
  return button;
}

// ------------------------------------------------------------------ actions

async function runAction(page, path, successText) {
  try {
    page.record = await api.post(path, undefined, { silent: true });
    toast.success(successText);
    render(page);
  } catch (error) {
    toast.error("Couldn't do that", { description: error.message });
  }
}

async function sendPasswordEmail(page) {
  const { record } = page;
  const invitation = record.status === 'INVITED';
  const { confirmed } = await confirm({
    title: invitation ? 'Send a new invitation?' : 'Send a password reset link?',
    message: `${record.email} gets a link to ${invitation ? 'choose' : 'set a new'} password. Older links stop working.`,
    confirmText: invitation ? 'Send Invitation' : 'Send Link',
  });
  if (!confirmed) return;
  try {
    const sent = await api.post(`/users/${record.id}/password-email`, undefined, { silent: true });
    toast.success(sent.kind === 'INVITATION' ? 'Invitation sent' : 'Password reset link sent', { description: `Emailed to ${sent.email}.` });
  } catch (error) {
    toast.error("Couldn't send the email", { description: error.message });
  }
}

async function deactivate(page) {
  const { confirmed } = await confirm({
    title: `Deactivate ${page.record.displayName}?`,
    message: "They can't sign in and are signed out everywhere right away. You can activate the account again later.",
    confirmText: 'Deactivate Account',
    variant: 'danger',
  });
  if (confirmed) await runAction(page, `/users/${page.record.id}/deactivate`, 'Account deactivated');
}

async function deleteUser(page) {
  const { record } = page;
  const { confirmed } = await confirm({
    title: `Delete ${record.displayName}?`,
    message: 'The account, its roles and password links are removed for good and they are signed out. '
      + 'An employee record it was assigned to is kept, without an account. This can’t be undone.',
    confirmText: 'Delete User',
    variant: 'danger',
    requireText: record.username,
  });
  if (!confirmed) return;
  try {
    await api.delete(`/users/${record.id}`, { silent: true });
    toast.success('User deleted', { description: `${record.displayName}'s account was removed.` });
    page.dirty = () => false;
    await navigate('/setup/users', { replace: true });
  } catch (error) {
    toast.error("Couldn't delete the user", { description: error.message });
  }
}

// ------------------------------------------------------------------ recent sign-ins

function recentSignIns(record) {
  const list = el('div');
  const card = el('section', { className: 'app-card mt-4', attrs: { 'aria-labelledby': 'recent-sign-ins' } },
    el('div', { className: 'app-card__header' },
      el('h2', { className: 'app-card__title', text: 'Recent sign-ins', attrs: { id: 'recent-sign-ins' } }),
      el('a', { className: 'btn btn-ghost btn-sm', text: 'View all in User Logs', attrs: { href: `/setup/user-logs?userId=${record.id}` } })),
    list);
  const loading = skeleton(list, { lines: 3, title: false });
  api.getPage(`/sign-in-logs?userId=${record.id}&size=${RECENT_SIGN_INS}&sort=createdAt,desc`)
    .then(({ data }) => {
      loading.clear();
      list.replaceChildren(data.length === 0
        ? el('p', { className: 'text-sm text-secondary-color', text: 'No sign-ins yet.' })
        : el('ul', { className: 'app-sign-in-list' }, ...data.map((entry) => el('li', {},
          el('span', { className: 'tabular-nums', text: formatDateTime(entry.occurredAt) }),
          badge(entry.outcome),
          el('span', { className: 'app-cell-muted', text: formatIp(entry.ipAddress) }),
          el('span', { className: 'app-cell-muted', text: formatDevice(entry.userAgent), attrs: { title: entry.userAgent ?? '' } })))));
    })
    .catch((error) => {
      loading.clear();
      list.replaceChildren(el('p', { className: 'text-danger text-sm', text: `Couldn't load sign-ins. ${error.message}` }));
    });
  return card;
}
