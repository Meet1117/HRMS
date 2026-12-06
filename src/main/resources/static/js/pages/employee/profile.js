/**
 * profile.js – one employee's page (/employees/{id}).
 *
 *   Header: name, code, job, status, account – and Record job change / Exit / Re-join (employee.edit).
 *   Tabs:   Overview · Personal · Contact & Address · Job (+ history) · Bank & IDs · Emergency ·
 *           Background · HR notes. Each section has its own Edit → Save (PUT with the rest of the
 *           loaded record, so one tab never overwrites another's changes made on this page).
 *
 * The job itself (designation, department, manager, status…) changes only through a dated job change,
 * so the history stays complete. Exit deactivates the user account; Re-join activates it again.
 */
import { can } from '../../core/auth.js';
import { api } from '../../core/api.js';
import { el, icon, toast, confirm, modal, drawer, badge, avatar, emptyState, noAccessState, skeleton, setButtonLoading } from '../../core/ui.js';
import { buildField, fillForm, readForm, showFieldErrors, validateRequired, bindRequiredValidation, clearFieldErrors } from '../../core/form.js';
import { formatDate, EMPTY } from '../../core/format.js';
import { setPageTitle } from '../../core/layout.js';
import { pageSignal, guardLeave } from '../../core/page.js';
import {
  loadOptions, personalFields, contactFields, jobFields, termsFields, emergencyFields, backgroundFields,
  addressFields, bindAddress, addressValues, readAddress, formatAddress, updatePayload, splitTags, label,
  todayIso, lastSegments, attachAccountSearch, JOB_STATUSES, NEW_STATUSES, CHANGE_TYPES, HISTORY_LABELS, GENDERS, MARITAL,
} from './shared.js';

const TABS = [
  ['overview', 'Overview'], ['personal', 'Personal'], ['contact', 'Contact & Address'], ['job', 'Job'],
  ['ids', 'Bank & IDs'], ['emergency', 'Emergency'], ['background', 'Background'], ['notes', 'HR notes'],
];

/** Called by app.js / router.js each time the page is shown. */
export async function mount({ user, main }) {
  if (!can(user, 'employee.view')) {
    main.replaceChildren(noAccessState());
    return;
  }
  const host = main.querySelector('#employee-profile');
  const id = Number(main.dataset.employeeId);
  const loading = skeleton(host, { lines: 10 });
  const canEdit = can(user, 'employee.edit');
  let record;
  let options;
  try {
    record = await api.get(`/employees/${id}`, { silent: true });
    options = canEdit
      ? await loadOptions({ employees: true, record })
      : { states: await api.get('/reference/indian-states') };
  } catch (error) {
    loading.clear();
    host.replaceChildren(error.status === 404
      ? emptyState({ iconName: 'users', title: 'Employee not found', text: 'They may not exist, or be outside the employees you can see.', action: { label: 'All employees', href: '/employees' } })
      : el('p', { className: 'text-danger', text: `Couldn't load the employee. ${error.message}` }));
    return;
  }
  loading.clear();

  const hash = window.location.hash.slice(1);
  const ctx = {
    user, host, id, record, options, canEdit,
    tab: TABS.some(([key]) => key === hash) ? hash : 'overview',
    dirty: new Set(),
  };
  render(ctx);

  guardLeave(async () => ctx.dirty.size === 0 || (await confirm({
    title: 'Discard changes?', message: "Some changes on this page haven't been saved.", confirmText: 'Discard Changes', variant: 'warning',
  })).confirmed);
  window.addEventListener('beforeunload', (event) => {
    if (ctx.dirty.size) event.preventDefault();
  }, { signal: pageSignal() });
}

// ------------------------------------------------------------------ layout

function render(ctx) {
  const r = ctx.record;
  document.getElementById('employee-crumb').textContent = r.fullName;
  setPageTitle(`${r.fullName} | HRMS`);
  ctx.dirty.clear();

  const tabList = el('div', { className: 'app-tabs mb-4', attrs: { role: 'tablist', 'aria-label': 'Employee sections' } });
  const panels = el('div');
  const visibleTabs = TABS.filter(([key]) => key !== 'notes' || ctx.canEdit);
  const built = new Map();
  const buttons = visibleTabs.map(([key, text]) => {
    const button = el('button', {
      className: 'app-tabs__tab', text,
      attrs: { type: 'button', role: 'tab', id: `tab-${key}`, 'aria-controls': `panel-${key}` },
    });
    button.addEventListener('click', () => show(key));
    return button;
  });
  tabList.replaceChildren(...buttons);
  tabList.addEventListener('keydown', (event) => {
    const index = buttons.indexOf(document.activeElement);
    if (index < 0 || !['ArrowLeft', 'ArrowRight'].includes(event.key)) return;
    const next = buttons[(index + (event.key === 'ArrowRight' ? 1 : buttons.length - 1)) % buttons.length];
    next.focus();
    next.click();
  });

  function show(key) {
    ctx.tab = key;
    history.replaceState(history.state, '', `#${key}`);       // keeps the tab on reload (not a navigation)
    visibleTabs.forEach(([k], i) => {
      buttons[i].setAttribute('aria-selected', String(k === key));
      buttons[i].tabIndex = k === key ? 0 : -1;
    });
    if (!built.has(key)) {
      const panel = el('section', { className: 'app-tab-panel', attrs: { id: `panel-${key}`, role: 'tabpanel', 'aria-labelledby': `tab-${key}` } },
        ...TAB_CONTENT[key](ctx));
      built.set(key, panel);
      panels.append(panel);
    }
    built.forEach((panel, k) => { panel.hidden = k !== key; });
  }

  ctx.host.replaceChildren(header(ctx), tabList, panels);
  show(visibleTabs.some(([key]) => key === ctx.tab) ? ctx.tab : 'overview');
}

function header(ctx) {
  const r = ctx.record;
  const job = [r.designation?.name, r.department?.name, r.branch?.name].filter(Boolean).join(' · ');
  const account = r.assignedUser
    ? badge(r.assignedUser.active ? 'ACTIVE' : 'INACTIVE', r.assignedUser.active ? `Signs in as ${r.assignedUser.username}` : 'Account off')
    : badge('DRAFT', 'No user account');
  const title = el('h1', { className: 'app-page-header__title', text: r.fullName });
  if (r.pseudoName) title.append(el('span', { className: 'text-secondary-color fw-normal', text: ` "${r.pseudoName}"` }));

  const actions = el('div', { className: 'app-page-header__actions' });
  if (ctx.canEdit) {
    if (r.status === 'EXITED') {
      actions.append(button('Re-join', 'user-check', 'btn-primary', () => rejoinDialog(ctx)));
    } else {
      actions.append(
        button('Record job change', 'pencil', 'btn-secondary', () => jobChangeDrawer(ctx)),
        button('Exit employee', 'door-exit', 'btn-secondary text-danger', () => exitDialog(ctx)));
    }
  }
  return el('header', { className: 'app-card mb-4 d-flex flex-wrap align-items-center gap-4' },
    avatar(r.fullName, 'lg'),
    el('div', { className: 'flex-grow-1 min-w-0' },
      title,
      el('p', { className: 'text-secondary-color mt-1' },
        el('code', { className: 'font-mono text-sm', text: r.employeeCode }), document.createTextNode(job ? `  ·  ${job}` : '')),
      el('div', { className: 'd-flex flex-wrap gap-2 mt-2' }, badge(r.status),
        r.exitDate ? badge('EXITED', `Left ${formatDate(r.exitDate)}`) : null, account)),
    actions);
}

function button(text, iconName, variant, onClick) {
  const b = el('button', { className: `btn ${variant}`, attrs: { type: 'button' } }, icon(iconName), document.createTextNode(text));
  b.addEventListener('click', onClick);
  return b;
}

// ------------------------------------------------------------------ building blocks

/** A label → value list. Values may be text or nodes; empty values show "—". */
function details(rows) {
  return el('dl', { className: 'app-desc-list' }, ...rows.flatMap(([term, value]) => [
    el('dt', { text: term }),
    el('dd', {}, value instanceof Node ? value : document.createTextNode(value === null || value === undefined || value === '' ? EMPTY : String(value))),
  ]));
}

function card(title, ...children) {
  return el('section', { className: 'app-card' }, el('h2', { className: 'app-card__title mb-3', text: title }), ...children);
}

/**
 * An editable section: shows `view()`; Edit swaps in a form (`defs`, filled with `values()`), Save
 * sends `toChanges(formValues)` laid over the loaded record.
 */
function section(ctx, { key, title, view, defs, values, toChanges, build = null, afterBuild = null, mapErrors = lastSegments }) {
  const body = el('div');
  const editBtn = ctx.canEdit && defs ? el('button', { className: 'btn btn-secondary btn-sm', attrs: { type: 'button' } }, icon('pencil'), document.createTextNode('Edit')) : null;
  const root = el('section', { className: 'app-card' },
    el('div', { className: 'app-card__header' }, el('h2', { className: 'app-card__title', text: title }), editBtn),
    body);
  const showView = () => {
    ctx.dirty.delete(key);
    body.replaceChildren(view());
    if (editBtn) editBtn.hidden = false;
  };
  editBtn?.addEventListener('click', () => {
    editBtn.hidden = true;
    const formId = `form-${key}`;
    const form = build ? build(formId) : el('form', { className: 'app-form-grid app-form-grid--2' },
      ...defs().map((def) => buildField(def, { idPrefix: formId })));
    form.id = formId;
    form.noValidate = true;
    fillForm(form, values());
    form.dispatchEvent(new Event('app:filled'));
    bindRequiredValidation(form);
    afterBuild?.(form);
    const initial = JSON.stringify(readForm(form));
    form.addEventListener('input', () => {
      if (JSON.stringify(readForm(form)) !== initial) ctx.dirty.add(key);
      else ctx.dirty.delete(key);
    });
    const cancel = el('button', { className: 'btn btn-secondary', text: 'Cancel', attrs: { type: 'button' } });
    const save = el('button', { className: 'btn btn-primary', attrs: { type: 'submit' } }, icon('check'), document.createTextNode('Save'));
    cancel.addEventListener('click', showView);
    form.append(el('div', { className: 'app-form-actions app-field--full' }, cancel, save));
    form.addEventListener('submit', async (event) => {
      event.preventDefault();
      clearFieldErrors(form);
      if (!validateRequired(form)) return;
      const restore = setButtonLoading(save, 'Saving…');
      try {
        ctx.record = await api.put(`/employees/${ctx.id}`, updatePayload(ctx.record, toChanges(readForm(form))), { silent: true });
        toast.success(`${title} saved`);
        render(ctx);
      } catch (error) {
        restore();
        if (error.errorCode === 'CONCURRENT_MODIFICATION') {
          toast.error('Someone else changed this employee', { description: 'Reload the page to see their changes, then edit again.' });
        } else if (!showFieldErrors(form, mapErrors(error.fieldErrors))) {
          toast.error("Couldn't save", { description: error.message });
        }
      }
    });
    body.replaceChildren(form);
    form.querySelector('input, select, textarea')?.focus();
  });
  showView();
  return root;
}

const nameOf = (ref) => ref?.name ?? null;
const genderLabel = (value) => GENDERS.find((g) => g.value === value)?.label;
const maritalLabel = (value) => MARITAL.find((m) => m.value === value)?.label;

function employeeLink(ref) {
  return ref ? el('a', { text: `${ref.name} · ${ref.code}`, attrs: { href: `/employees/${ref.id}` } }) : null;
}

function tagList(tags) {
  if (!tags?.length) return null;
  return el('span', { className: 'd-inline-flex flex-wrap gap-1' }, ...tags.map((tag) => badge('TAG', tag)));
}

function tenure(joiningDate) {
  if (!joiningDate) return '';
  const months = Math.max(0, Math.floor((Date.now() - new Date(joiningDate).getTime()) / (30.44 * 86_400_000)));
  const years = Math.floor(months / 12);
  const parts = [years ? `${years} yr` : null, months % 12 ? `${months % 12} mo` : null].filter(Boolean);
  return parts.length ? ` (${parts.join(' ')})` : ' (new)';
}

// ------------------------------------------------------------------ tabs

const TAB_CONTENT = {
  overview: (ctx) => {
    const r = ctx.record;
    const account = r.assignedUser
      ? details([
        ['Username', el('code', { className: 'font-mono', text: r.assignedUser.username })],
        ['Status', badge(r.assignedUser.active ? 'ACTIVE' : 'INACTIVE', r.assignedUser.active ? 'Can sign in' : 'Deactivated')],
        ['Roles', r.assignedUser.roles?.join(', ')],
      ])
      : el('p', { className: 'text-sm text-secondary-color', text: 'No user account yet. Create one in Setup → Users, then enter its username on the Job tab (Employment).' });
    return [el('div', { className: 'app-grid app-grid--2' },
      card('Contact', details([
        ['Work email', r.officialEmail ? el('a', { text: r.officialEmail, attrs: { href: `mailto:${r.officialEmail}` } }) : null],
        ['Mobile', r.mobile ? el('a', { text: r.mobile, attrs: { href: `tel:${r.mobile}` } }) : null],
        ['Personal email', r.personalEmail],
      ])),
      card('Job', details([
        ['Designation', nameOf(r.designation)], ['Department', nameOf(r.department)], ['Branch', nameOf(r.branch)],
        ['Reporting to', employeeLink(r.reportingManager)], ['Shift', nameOf(r.shift)],
        ['Joined', r.joiningDate ? formatDate(r.joiningDate) + tenure(r.joiningDate) : null],
      ])),
      card('User account', account),
      card('Key dates', details([
        ['Joined', formatDate(r.joiningDate)],
        ['Probation ends', r.terms?.probationEndDate ? formatDate(r.terms.probationEndDate) : null],
        ['Confirmed', r.confirmationDate ? formatDate(r.confirmationDate) : null],
        ['Licence expires', r.background?.licenseExpiryDate ? formatDate(r.background.licenseExpiryDate) : null],
        ...(r.exitDate ? [['Left', formatDate(r.exitDate)], ['Reason', r.exitReason]] : []),
      ])))];
  },

  personal: (ctx) => [section(ctx, {
    key: 'personal', title: 'Personal details',
    view: () => {
      const r = ctx.record;
      return details([
        ['First name', r.firstName], ['Middle name', r.middleName], ['Last name', r.lastName], ['Preferred name', r.pseudoName],
        ['Gender', genderLabel(r.gender)], ['Date of birth', r.dateOfBirth ? formatDate(r.dateOfBirth) : null],
        ['Blood group', r.bloodGroup], ['Marital status', maritalLabel(r.maritalStatus)],
      ]);
    },
    defs: personalFields,
    values: () => ctx.record,
    toChanges: (v) => ({ personal: pick(v, ['firstName', 'middleName', 'lastName', 'pseudoName', 'gender', 'dateOfBirth', 'bloodGroup', 'maritalStatus']) }),
  })],

  contact: (ctx) => [
    section(ctx, {
      key: 'contact', title: 'Contact',
      view: () => details([
        ['Work email', ctx.record.officialEmail], ['Personal email', ctx.record.personalEmail],
        ['Mobile', ctx.record.mobile], ['Alternate phone', ctx.record.alternatePhone],
      ]),
      defs: contactFields,
      values: () => ctx.record,
      toChanges: (v) => ({ personal: pick(v, ['officialEmail', 'personalEmail', 'mobile', 'alternatePhone']) }),
    }),
    el('div', { className: 'mt-4' }, section(ctx, {
      key: 'address', title: 'Address',
      view: () => details([
        ['Current address', formatAddress(ctx.record.address?.current, ctx.options.states)],
        ['Permanent address', ctx.record.address?.permanentSameAsCurrent
          ? 'Same as current' : formatAddress(ctx.record.address?.permanent, ctx.options.states)],
      ]),
      defs: () => [],
      build: (formId) => addressForm(formId, ctx.options.states),
      values: () => ({
        ...addressValues('cur_', ctx.record.address?.current),
        ...addressValues('per_', ctx.record.address?.permanentSameAsCurrent ? null : ctx.record.address?.permanent),
        sameAsCurrent: (ctx.record.address?.permanentSameAsCurrent ?? true) ? ['true'] : [],
      }),
      toChanges: (v) => {
        const same = (v.sameAsCurrent ?? []).length > 0;          // a checkbox reads as a list
        return { address: { current: readAddress('cur_', v), permanentSameAsCurrent: same, permanent: same ? null : readAddress('per_', v) } };
      },
      mapErrors: (errors = {}) => Object.fromEntries(Object.entries(errors).map(([path, message]) => {
        const [, which, field] = path.split('.');
        return [`${which === 'permanent' ? 'per_' : 'cur_'}${field}`, message];
      })),
    })),
  ],

  job: (ctx) => {
    const r = ctx.record;
    const historyHost = el('div');
    loadHistory(ctx, historyHost);
    const current = card('Current job', details([
      ['Designation', nameOf(r.designation)], ['Department', nameOf(r.department)],
      ['Work location', nameOf(r.branch)], ['Employment type', nameOf(r.employmentType)],
      ['Level (grade)', nameOf(r.grade)], ['Shift', nameOf(r.shift)],
      ['Reporting manager', employeeLink(r.reportingManager)], ['Status', badge(r.status)],
    ]), el('p', { className: 'text-sm text-secondary-color mt-3', text: 'These change through "Record job change" (top right) so the history stays complete.' }));
    const employment = section(ctx, {
      key: 'employment', title: 'Employment',
      view: () => details([
        ['Joining date', formatDate(r.joiningDate)],
        ['Probation', r.terms?.probationMonths != null ? `${r.terms.probationMonths} months${r.terms.probationEndDate ? ` (ends ${formatDate(r.terms.probationEndDate)})` : ''}` : null],
        ['Confirmation date', r.confirmationDate ? formatDate(r.confirmationDate) : null],
        ['Notice period', r.terms?.noticePeriodDays != null ? `${r.terms.noticePeriodDays} days` : null],
        ['Work mode', label(r.terms?.workMode)],
        ['HR manager', employeeLink(r.terms?.hrManager)],
        ['User account', r.assignedUser ? r.assignedUser.username : 'None'],
      ]),
      defs: () => [
        { name: 'joiningDate', label: 'Joining date', type: 'date', required: true, requiredMessage: 'Enter the joining date.', help: "Can't change once job changes exist." },
        { name: 'confirmationDate', label: 'Confirmation date', type: 'date' },
        ...termsFields(ctx.options),
        { name: 'assignedUsername', label: 'User account (username)', maxLength: 50, full: true,
          help: 'Type 3+ letters of a name, username or email to find an account from Setup → Users. Clear it to unassign. The account is signed out when this changes.' },
      ],
      afterBuild: (form) => attachAccountSearch(form.elements.namedItem('assignedUsername'), ctx.id),
      values: () => ({
        joiningDate: r.joiningDate, confirmationDate: r.confirmationDate, assignedUsername: r.assignedUser?.username,
        workMode: r.terms?.workMode, hrManagerId: r.terms?.hrManager?.id,
        probationMonths: r.terms?.probationMonths, noticePeriodDays: r.terms?.noticePeriodDays,
      }),
      toChanges: (v) => ({
        joiningDate: v.joiningDate, confirmationDate: v.confirmationDate, assignedUsername: v.assignedUsername,
        terms: pick(v, ['workMode', 'hrManagerId', 'probationMonths', 'noticePeriodDays']),
      }),
    });
    return [el('div', { className: 'app-grid app-grid--2 align-items-start' }, current, employment),
      el('section', { className: 'app-card mt-4' }, el('h2', { className: 'app-card__title mb-3', text: 'Job history' }), historyHost)];
  },

  ids: (ctx) => {
    const bank = el('div');
    const ids = el('div');
    loadBank(ctx, bank);
    loadStatutory(ctx, ids);
    return [el('div', { className: 'app-grid app-grid--2 align-items-start' }, bank, ids),
      el('p', { className: 'text-sm text-secondary-color mt-3', text: 'Account numbers and IDs are stored encrypted and shown masked. "Show" is recorded.' })];
  },

  emergency: (ctx) => [section(ctx, {
    key: 'emergency', title: 'Emergency contact',
    view: () => details([
      ['Name', ctx.record.emergency?.name], ['Relation', ctx.record.emergency?.relation],
      ['Phone', ctx.record.emergency?.phone ? el('a', { text: ctx.record.emergency.phone, attrs: { href: `tel:${ctx.record.emergency.phone}` } }) : null],
    ]),
    defs: emergencyFields,
    values: () => ({ emergencyName: ctx.record.emergency?.name, emergencyRelation: ctx.record.emergency?.relation, emergencyPhone: ctx.record.emergency?.phone }),
    toChanges: (v) => ({ emergency: { name: v.emergencyName, relation: v.emergencyRelation, phone: v.emergencyPhone } }),
    mapErrors: (errors = {}) => Object.fromEntries(Object.entries(errors).map(([path, m]) => [`emergency${capitalize(path.split('.').pop())}`, m])),
  })],

  background: (ctx) => [section(ctx, {
    key: 'background', title: 'Background',
    view: () => {
      const b = ctx.record.background ?? {};
      return details([
        ['Qualification', b.qualification],
        ['Experience before joining', b.experienceYears != null ? `${b.experienceYears} years` : null],
        ['Skills', tagList(b.skills)], ['Languages', tagList(b.languages)], ['Bio', b.personalBio],
        ['Licence', b.licenseNumber ? `${b.licenseNumber}${b.licenseExpiryDate ? ` (expires ${formatDate(b.licenseExpiryDate)})` : ''}` : null],
      ]);
    },
    defs: backgroundFields,
    values: () => {
      const b = ctx.record.background ?? {};
      return { ...b, skills: (b.skills ?? []).join(', '), languages: (b.languages ?? []).join(', ') };
    },
    toChanges: (v) => ({
      background: {
        qualification: v.qualification, experienceYears: v.experienceYears, personalBio: v.personalBio,
        skills: splitTags(v.skills), languages: splitTags(v.languages), licenseNumber: v.licenseNumber,
        licenseIssueDate: v.licenseIssueDate, licenseExpiryDate: v.licenseExpiryDate,
      },
    }),
  })],

  notes: (ctx) => [section(ctx, {
    key: 'notes', title: 'HR notes',
    view: () => (ctx.record.hrRemarks
      ? el('p', { className: 'text-body-color app-prewrap', text: ctx.record.hrRemarks })
      : el('p', { className: 'text-sm text-secondary-color', text: 'No notes. Only people who can edit employees see this tab.' })),
    defs: () => [{ name: 'hrRemarks', label: 'Notes', type: 'textarea', rows: 6, maxLength: 2000, full: true, help: 'Internal – never shown to the employee or their manager.' }],
    values: () => ({ hrRemarks: ctx.record.hrRemarks }),
    toChanges: (v) => ({ hrRemarks: v.hrRemarks ?? '' }),
  })],
};

function pick(values, keys) {
  return Object.fromEntries(keys.map((key) => [key, values[key] ?? null]));
}

function capitalize(text) {
  return text.charAt(0).toUpperCase() + text.slice(1);
}

/** Current address, a "same as current" switch, and the permanent address (hidden while same). */
function addressForm(formId, states) {
  const current = el('div', { className: 'app-form-grid app-form-grid--2 app-field--full' },
    ...addressFields('cur_', states).map((def) => buildField(def, { idPrefix: formId })));
  const permanent = el('div', { className: 'app-form-grid app-form-grid--2 app-field--full' },
    ...addressFields('per_', states).map((def) => buildField(def, { idPrefix: formId })));
  const switchId = `${formId}-same`;
  const same = el('input', { className: 'form-check-input', attrs: { type: 'checkbox', role: 'switch', id: switchId, name: 'sameAsCurrent', value: 'true' } });
  const form = el('form', { className: 'app-form-grid app-form-grid--2' },
    el('h3', { className: 'app-form-section__title app-field--full', text: 'Current address' }), current,
    el('div', { className: 'form-check form-switch app-field--full' }, same,
      el('label', { className: 'form-check-label', text: 'Permanent address is the same as current', attrs: { for: switchId } })),
    el('h3', { className: 'app-form-section__title app-field--full', text: 'Permanent address' }), permanent);
  const permanentTitle = form.querySelectorAll('h3')[1];
  const sync = () => {
    permanent.hidden = same.checked;
    permanentTitle.hidden = same.checked;
  };
  same.addEventListener('change', sync);
  form.addEventListener('app:filled', () => {
    bindAddress(form, 'cur_');
    bindAddress(form, 'per_');
    sync();
  });
  return form;
}

// ------------------------------------------------------------------ job history

async function loadHistory(ctx, host) {
  const loading = skeleton(host, { lines: 4, title: false });
  try {
    const rows = await api.get(`/employees/${ctx.id}/job-history`);
    loading.clear();
    host.replaceChildren(el('ol', { className: 'app-timeline' }, ...rows.map((h) => el('li', { className: 'app-timeline__item' },
      el('div', { className: 'app-timeline__date', text: formatDate(h.effectiveFrom) }),
      el('div', { className: 'app-timeline__body' },
        el('p', { className: 'fw-semibold text-primary-strong' }, document.createTextNode(HISTORY_LABELS[h.changeType] ?? label(h.changeType)), document.createTextNode(' '), badge(h.status)),
        el('p', { className: 'text-sm text-secondary-color', text: [h.designationName, h.departmentName, h.branchName, h.reportingManagerName ? `reports to ${h.reportingManagerName}` : null].filter(Boolean).join(' · ') }),
        h.reason ? el('p', { className: 'text-sm', text: h.reason }) : null)))));
  } catch (error) {
    loading.clear();
    host.replaceChildren(el('p', { className: 'text-danger text-sm', text: `Couldn't load the history. ${error.message}` }));
  }
}

// ------------------------------------------------------------------ bank & statutory IDs

async function loadBank(ctx, host) {
  const loading = skeleton(host, { lines: 4 });
  let bank;
  try {
    bank = await api.get(`/employees/${ctx.id}/bank`, { silent: true });
  } catch (error) {
    loading.clear();
    host.replaceChildren(card('Bank account', el('p', { className: 'text-danger text-sm', text: error.message })));
    return;
  }
  loading.clear();
  const canReveal = can(ctx.user, 'employee.bank.view');
  const view = () => {
    if (!bank) return el('p', { className: 'text-sm text-secondary-color', text: 'No bank account yet.' });
    const account = el('span', { className: 'd-inline-flex align-items-center gap-2' }, el('code', { className: 'font-mono', text: bank.accountNumberMasked }));
    if (canReveal) account.append(revealButton(account.firstChild, () => api.get(`/employees/${ctx.id}/bank/reveal`)));
    return details([['Bank', bank.bankName], ['Account holder', bank.accountHolderName], ['Account number', account],
      ['IFSC', bank.ifsc], ['Bank branch', bank.bankBranch]]);
  };
  host.replaceChildren(sensitiveCard(ctx, {
    title: 'Bank account', view,
    defs: () => [
      { name: 'bankName', label: 'Bank', required: true, maxLength: 100, requiredMessage: 'Enter the bank name.' },
      { name: 'accountHolderName', label: 'Account holder', required: true, maxLength: 150, requiredMessage: 'Enter the account holder.' },
      { name: 'accountNumber', label: 'Account number', required: true, maxLength: 18, requiredMessage: 'Enter the full account number.', help: bank ? 'Enter the full number again to save changes.' : '9–18 digits.' },
      { name: 'ifsc', label: 'IFSC', required: true, maxLength: 11, uppercase: true, placeholder: 'SBIN0001234', requiredMessage: 'Enter the IFSC.' },
      { name: 'bankBranch', label: 'Bank branch', maxLength: 100 },
    ],
    values: () => ({ ...bank, accountNumber: '' }),
    save: async (v) => {
      bank = await api.put(`/employees/${ctx.id}/bank`, { ...v, version: bank?.version ?? null }, { silent: true });
    },
  }));
}

async function loadStatutory(ctx, host) {
  const loading = skeleton(host, { lines: 4 });
  let ids;
  try {
    ids = await api.get(`/employees/${ctx.id}/statutory`, { silent: true });
  } catch (error) {
    loading.clear();
    host.replaceChildren(card('Government IDs', el('p', { className: 'text-danger text-sm', text: error.message })));
    return;
  }
  loading.clear();
  const canReveal = can(ctx.user, 'employee.statutory.view');
  const masked = (value, field) => {
    if (!value) return null;
    const wrap = el('span', { className: 'd-inline-flex align-items-center gap-2' }, el('code', { className: 'font-mono', text: value }));
    if (canReveal) wrap.append(revealButton(wrap.firstChild, () => api.get(`/employees/${ctx.id}/statutory/reveal?field=${field}`)));
    return wrap;
  };
  const view = () => details([
    ['PAN', masked(ids?.panMasked, 'PAN')], ['Aadhaar', masked(ids?.aadhaarMasked, 'AADHAAR')],
    ['Passport', masked(ids?.passportMasked, 'PASSPORT')], ['Passport expiry', ids?.passportExpiry ? formatDate(ids.passportExpiry) : null],
    ['UAN (PF)', ids?.uan], ['ESIC number', ids?.esicNumber],
  ]);
  host.replaceChildren(sensitiveCard(ctx, {
    title: 'Government IDs', view,
    defs: () => [
      { name: 'pan', label: 'PAN', maxLength: 10, uppercase: true, placeholder: ids?.panMasked ? `Leave empty to keep ${ids.panMasked}` : 'ABCDE1234F' },
      { name: 'aadhaar', label: 'Aadhaar', maxLength: 12, placeholder: ids?.aadhaarMasked ? `Leave empty to keep ${ids.aadhaarMasked}` : '12 digits' },
      { name: 'passport', label: 'Passport', maxLength: 8, uppercase: true, placeholder: ids?.passportMasked ? `Leave empty to keep ${ids.passportMasked}` : 'A1234567' },
      { name: 'passportExpiry', label: 'Passport expiry', type: 'date' },
      { name: 'uan', label: 'UAN (PF)', maxLength: 12 },
      { name: 'esicNumber', label: 'ESIC number', maxLength: 17 },
    ],
    values: () => ({ passportExpiry: ids?.passportExpiry, uan: ids?.uan, esicNumber: ids?.esicNumber }),
    save: async (v) => {
      // Empty PAN / Aadhaar / passport = keep what is stored (null); the rest is replaced
      ids = await api.put(`/employees/${ctx.id}/statutory`, {
        pan: v.pan || null, aadhaar: v.aadhaar || null, passport: v.passport || null,
        passportExpiry: v.passportExpiry, uan: v.uan ?? '', esicNumber: v.esicNumber ?? '', version: ids?.version ?? null,
      }, { silent: true });
    },
  }));
}

/** Card with Edit → form → Save for the bank / ID endpoints (they have their own PUT). */
function sensitiveCard(ctx, { title, view, defs, values, save }) {
  const body = el('div');
  const editBtn = ctx.canEdit ? el('button', { className: 'btn btn-secondary btn-sm', attrs: { type: 'button' } }, icon('pencil'), document.createTextNode('Edit')) : null;
  const key = `sensitive-${title}`;
  const showView = () => {
    ctx.dirty.delete(key);
    body.replaceChildren(view());
    if (editBtn) editBtn.hidden = false;
  };
  editBtn?.addEventListener('click', () => {
    editBtn.hidden = true;
    const formId = `form-${title.replace(/\W+/g, '-').toLowerCase()}`;
    const form = el('form', { className: 'app-form-grid app-form-grid--2', attrs: { id: formId, novalidate: true } },
      ...defs().map((def) => buildField(def, { idPrefix: formId })));
    fillForm(form, values());
    bindRequiredValidation(form);
    form.addEventListener('input', () => ctx.dirty.add(key));
    const cancel = el('button', { className: 'btn btn-secondary', text: 'Cancel', attrs: { type: 'button' } });
    const submit = el('button', { className: 'btn btn-primary', attrs: { type: 'submit' } }, icon('check'), document.createTextNode('Save'));
    cancel.addEventListener('click', showView);
    form.append(el('div', { className: 'app-form-actions app-field--full' }, cancel, submit));
    form.addEventListener('submit', async (event) => {
      event.preventDefault();
      clearFieldErrors(form);
      if (!validateRequired(form)) return;
      const restore = setButtonLoading(submit, 'Saving…');
      try {
        await save(readForm(form));
        toast.success(`${title} saved`);
        showView();
      } catch (error) {
        restore();
        if (!showFieldErrors(form, error.fieldErrors)) toast.error("Couldn't save", { description: error.message });
      }
    });
    body.replaceChildren(form);
  });
  showView();
  return el('section', { className: 'app-card' },
    el('div', { className: 'app-card__header' }, el('h2', { className: 'app-card__title', text: title }), editBtn), body);
}

/** "Show" next to a masked value: fetches the full value (logged on the server) and puts it in place. */
function revealButton(target, fetchValue) {
  const b = el('button', { className: 'btn btn-ghost btn-sm', text: 'Show', attrs: { type: 'button' } });
  b.addEventListener('click', async () => {
    try {
      const revealed = await fetchValue();
      target.textContent = revealed.value;
      b.remove();
    } catch (error) {
      toast.error("Couldn't show it", { description: error.message });
    }
  });
  return b;
}

// ------------------------------------------------------------------ job change / exit / re-join

function jobChangeDrawer(ctx) {
  const r = ctx.record;
  const formId = 'job-change-form';
  const form = el('form', { className: 'app-form-grid app-form-grid--2', attrs: { id: formId, novalidate: true } },
    ...[
      { name: 'changeType', label: 'What changed', type: 'select', required: true, emptyLabel: 'Select', options: CHANGE_TYPES, requiredMessage: 'Choose what changed.' },
      { name: 'effectiveFrom', label: 'Effective from', type: 'date', required: true, requiredMessage: 'Enter the date.', help: 'Today or earlier.' },
      ...jobFields(ctx.options, { statuses: JOB_STATUSES }),
      { name: 'reason', label: 'Note', type: 'textarea', rows: 2, maxLength: 500, full: true, placeholder: 'e.g. Annual promotion 2026' },
    ].map((def) => buildField(def, { idPrefix: formId })));
  fillForm(form, {
    effectiveFrom: todayIso(), status: r.status, designationId: r.designation?.id, departmentId: r.department?.id,
    branchId: r.branch?.id, employmentTypeId: r.employmentType?.id, gradeId: r.grade?.id, shiftId: r.shift?.id,
    reportingManagerId: r.reportingManager?.id,
  });
  bindRequiredValidation(form);
  const cancel = el('button', { className: 'btn btn-secondary', text: 'Cancel', attrs: { type: 'button' } });
  const save = el('button', { className: 'btn btn-primary', attrs: { type: 'submit', form: formId } }, icon('check'), document.createTextNode('Record Change'));
  const panel = drawer({
    title: 'Record job change', subtitle: `${r.fullName} – change what's different; the rest stays.`,
    body: form, footer: [cancel, save],
  });
  cancel.addEventListener('click', () => panel.dismiss());
  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    clearFieldErrors(form);
    if (!validateRequired(form)) return;
    const v = readForm(form);
    const restore = setButtonLoading(save, 'Saving…');
    try {
      ctx.record = await api.post(`/employees/${ctx.id}/job-changes`, {
        effectiveFrom: v.effectiveFrom, changeType: v.changeType, reason: v.reason, exitDate: null, version: r.version,
        job: pick(v, ['branchId', 'departmentId', 'designationId', 'gradeId', 'shiftId', 'employmentTypeId', 'reportingManagerId', 'status']),
      }, { silent: true });
      panel.close();
      toast.success('Job change recorded');
      ctx.tab = 'job';
      render(ctx);
    } catch (error) {
      restore();
      if (!showFieldErrors(form, lastSegments(error.fieldErrors))) toast.error("Couldn't record the change", { description: error.message });
    }
  });
}

function exitDialog(ctx) {
  const r = ctx.record;
  const formId = 'exit-form';
  const form = el('form', { className: 'app-form-grid', attrs: { id: formId, novalidate: true } },
    el('p', { className: 'text-sm text-secondary-color', text: `${r.fullName} will be marked as left from this date.${r.assignedUser ? ` Their user account (${r.assignedUser.username}) is deactivated and signed out.` : ''} Serving notice? Use "Record job change" → Status → Notice period instead.` }),
    ...[
      { name: 'exitDate', label: 'Last working day', type: 'date', required: true, requiredMessage: 'Enter the last working day.', help: 'Today or earlier.' },
      { name: 'exitReason', label: 'Reason for leaving', type: 'textarea', rows: 3, required: true, maxLength: 500, requiredMessage: 'Enter the reason.' },
    ].map((def) => buildField(def, { idPrefix: formId })));
  fillForm(form, { exitDate: todayIso() });
  bindRequiredValidation(form);
  statusDialog(ctx, form, { title: `Exit ${r.fullName}`, confirmText: 'Record Exit', danger: true, path: 'exit', success: 'Exit recorded' });
}

function rejoinDialog(ctx) {
  const r = ctx.record;
  const formId = 'rejoin-form';
  const form = el('form', { className: 'app-form-grid', attrs: { id: formId, novalidate: true } },
    el('p', { className: 'text-sm text-secondary-color', text: `${r.fullName} comes back.${r.assignedUser ? ` Their user account (${r.assignedUser.username}) can sign in again.` : ''} The earlier exit stays in the job history.` }),
    ...[
      { name: 'rejoinDate', label: 'Re-joined on', type: 'date', required: true, requiredMessage: 'Enter the date.', help: `After ${formatDate(r.exitDate)}, today or earlier.` },
      { name: 'status', label: 'Status', type: 'select', required: true, options: NEW_STATUSES },
      { name: 'reason', label: 'Note', type: 'textarea', rows: 2, maxLength: 500 },
    ].map((def) => buildField(def, { idPrefix: formId })));
  fillForm(form, { rejoinDate: todayIso(), status: 'ACTIVE' });
  bindRequiredValidation(form);
  statusDialog(ctx, form, { title: `Re-join ${r.fullName}`, confirmText: 'Record Re-join', danger: false, path: 'rejoin', success: 'Re-join recorded' });
}

function statusDialog(ctx, form, { title, confirmText, danger, path, success }) {
  const cancel = el('button', { className: 'btn btn-secondary', text: 'Cancel', attrs: { type: 'button' } });
  const submit = el('button', { className: `btn ${danger ? 'btn-danger' : 'btn-primary'}`, text: confirmText, attrs: { type: 'submit', form: form.id } });
  const dialog = modal({ title, body: form, footer: [cancel, submit] });
  cancel.addEventListener('click', () => dialog.dismiss());
  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    clearFieldErrors(form);
    if (!validateRequired(form)) return;
    const restore = setButtonLoading(submit, 'Saving…');
    try {
      ctx.record = await api.post(`/employees/${ctx.id}/${path}`, { ...readForm(form), version: ctx.record.version }, { silent: true });
      dialog.close();
      toast.success(success);
      render(ctx);
    } catch (error) {
      restore();
      if (!showFieldErrors(form, error.fieldErrors)) toast.error("Couldn't save", { description: error.message });
    }
  });
}
