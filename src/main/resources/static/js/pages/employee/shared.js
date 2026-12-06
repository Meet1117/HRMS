/**
 * shared.js – what the Employees pages share: option lists, labels, form field definitions, the
 * address form (state list in India, free text abroad) and the save payload of the employee page.
 */
import { api } from '../../core/api.js';
import { el } from '../../core/ui.js';
import { buildField } from '../../core/form.js';
import { attachAutocomplete } from '../../core/autocomplete.js';
import { pageSignal } from '../../core/page.js';

export const GENDERS = [{ value: 'MALE', label: 'Male' }, { value: 'FEMALE', label: 'Female' }, { value: 'OTHER', label: 'Other' }];
export const MARITAL = ['SINGLE', 'MARRIED', 'DIVORCED', 'WIDOWED', 'SEPARATED'].map((v) => ({ value: v, label: label(v) }));
export const BLOOD_GROUPS = ['A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-'].map((v) => ({ value: v, label: v }));
export const WORK_MODES = ['OFFICE', 'REMOTE', 'HYBRID'].map((v) => ({ value: v, label: label(v) }));
export const NEW_STATUSES = [{ value: 'ACTIVE', label: 'Active' }, { value: 'PROBATION', label: 'Probation' }];
export const JOB_STATUSES = [...NEW_STATUSES, { value: 'NOTICE_PERIOD', label: 'Notice period' }];
export const CHANGE_TYPES = [
  ['PROMOTION', 'Promotion'], ['TRANSFER', 'Transfer'], ['REDESIGNATION', 'Re-designation'],
  ['MANAGER_CHANGE', 'Manager change'], ['SHIFT_CHANGE', 'Shift change'],
  ['EMPLOYMENT_TYPE_CHANGE', 'Employment type change'], ['STATUS_CHANGE', 'Status change'],
  ['CORRECTION', 'Correction (fix a mistake)'],
].map(([value, text]) => ({ value, label: text }));
export const HISTORY_LABELS = Object.fromEntries([['JOINING', 'Joined'], ...CHANGE_TYPES.map((t) => [t.value, t.label])]);
export const INDIA = 'India';

/** ACTIVE → "Active", NOTICE_PERIOD → "Notice period". */
export function label(value) {
  if (!value) return '';
  const text = String(value).replace(/_/g, ' ').toLowerCase();
  return text.charAt(0).toUpperCase() + text.slice(1);
}

/** Today in IST as yyyy-mm-dd (for date inputs). */
export function todayIso() {
  return new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Kolkata' }).format(new Date());
}

// ------------------------------------------------------------------ option lists

const MASTERS = {
  branches: '/branches/options', departments: '/departments/options', designations: '/designations/options',
  grades: '/grades/options', shifts: '/shifts/options', employmentTypes: '/employment-types/options',
};

/**
 * Masters (+ Indian states, and current employees when `employees` is true) as { value, label } lists.
 * A master the record already has but that was deactivated is added back, marked "(inactive)".
 */
export async function loadOptions({ employees = false, record = null } = {}) {
  const keys = Object.keys(MASTERS);
  const results = await Promise.all([
    ...keys.map((key) => api.get(MASTERS[key])),
    api.get('/reference/indian-states'),
    employees ? api.get('/employees/options') : Promise.resolve([]),
  ]);
  const options = {};
  keys.forEach((key, i) => {
    options[key] = results[i].map((m) => ({ value: m.id, label: m.name }));
  });
  options.states = results[keys.length];
  options.employees = results[keys.length + 1]
    .filter((e) => e.id !== record?.id)
    .map((e) => ({ value: e.id, label: `${e.name} · ${e.code}${e.designation ? ` · ${e.designation}` : ''}` }));
  if (record) {
    keepCurrent(options.branches, record.branch);
    keepCurrent(options.departments, record.department);
    keepCurrent(options.designations, record.designation);
    keepCurrent(options.grades, record.grade);
    keepCurrent(options.shifts, record.shift);
    keepCurrent(options.employmentTypes, record.employmentType);
    keepCurrent(options.employees, record.reportingManager, (r) => `${r.name} · ${r.code}`);
    keepCurrent(options.employees, record.terms?.hrManager, (r) => `${r.name} · ${r.code}`);
  }
  return options;
}

function keepCurrent(list, ref, text = (r) => `${r.name} (inactive)`) {
  if (ref && !list.some((option) => option.value === ref.id)) list.push({ value: ref.id, label: text(ref) });
}

// ------------------------------------------------------------------ field definitions (form.js buildField)

export const personalFields = () => [
  { name: 'firstName', label: 'First name', required: true, maxLength: 100, requiredMessage: 'Enter the first name.' },
  { name: 'middleName', label: 'Middle name', maxLength: 100 },
  { name: 'lastName', label: 'Last name', required: true, maxLength: 100, requiredMessage: 'Enter the last name.' },
  { name: 'pseudoName', label: 'Preferred name', maxLength: 100, help: 'What colleagues call them, e.g. "Raj".' },
  { name: 'gender', label: 'Gender', type: 'select', required: true, emptyLabel: 'Select', options: GENDERS, requiredMessage: 'Choose a gender.' },
  { name: 'dateOfBirth', label: 'Date of birth', type: 'date', required: true, requiredMessage: 'Enter the date of birth.' },
  { name: 'bloodGroup', label: 'Blood group', type: 'select', emptyLabel: 'Not known', options: BLOOD_GROUPS },
  { name: 'maritalStatus', label: 'Marital status', type: 'select', emptyLabel: 'Not given', options: MARITAL },
];

export const contactFields = () => [
  { name: 'officialEmail', label: 'Work email', type: 'email', maxLength: 150, help: 'The company email – unique per employee.' },
  { name: 'personalEmail', label: 'Personal email', type: 'email', maxLength: 150 },
  { name: 'mobile', label: 'Mobile', type: 'tel', maxLength: 13, placeholder: '98765 43210', help: '10-digit Indian mobile number.' },
  { name: 'alternatePhone', label: 'Alternate phone', type: 'tel', maxLength: 15 },
];

/** The job itself – changes only through a dated job change once the employee exists. */
export const jobFields = (options, { statuses = NEW_STATUSES } = {}) => [
  { name: 'designationId', label: 'Designation', type: 'select', numeric: true, required: true, emptyLabel: 'Select a designation', options: options.designations, requiredMessage: 'Choose a designation.' },
  { name: 'departmentId', label: 'Department', type: 'select', numeric: true, required: true, emptyLabel: 'Select a department', options: options.departments, requiredMessage: 'Choose a department.' },
  { name: 'branchId', label: 'Work location (branch)', type: 'select', numeric: true, required: true, emptyLabel: 'Select a branch', options: options.branches, requiredMessage: 'Choose a branch.' },
  { name: 'employmentTypeId', label: 'Employment type', type: 'select', numeric: true, required: true, emptyLabel: 'Select a type', options: options.employmentTypes, requiredMessage: 'Choose an employment type.' },
  { name: 'gradeId', label: 'Level (grade)', type: 'select', numeric: true, emptyLabel: 'None', options: options.grades },
  { name: 'shiftId', label: 'Shift', type: 'select', numeric: true, emptyLabel: 'None', options: options.shifts },
  { name: 'reportingManagerId', label: 'Reporting manager', type: 'select', numeric: true, emptyLabel: 'No manager', options: options.employees, help: 'Approvals (leave, attendance) go to this person.' },
  { name: 'status', label: 'Status', type: 'select', required: true, options: statuses, requiredMessage: 'Choose a status.' },
];

export const termsFields = (options) => [
  { name: 'workMode', label: 'Work mode', type: 'select', emptyLabel: 'Not set', options: WORK_MODES },
  { name: 'hrManagerId', label: 'HR manager', type: 'select', numeric: true, emptyLabel: 'None', options: options.employees, help: 'The HR person who looks after this employee.' },
  { name: 'probationMonths', label: 'Probation (months)', type: 'number', min: 0, max: 24 },
  { name: 'noticePeriodDays', label: 'Notice period (days)', type: 'number', min: 0, max: 365 },
];

export const emergencyFields = () => [
  { name: 'emergencyName', label: 'Name', maxLength: 150 },
  { name: 'emergencyRelation', label: 'Relation', maxLength: 50, placeholder: 'e.g. Spouse, Father' },
  { name: 'emergencyPhone', label: 'Phone', type: 'tel', maxLength: 15 },
];

export const backgroundFields = () => [
  { name: 'qualification', label: 'Highest qualification', maxLength: 150, placeholder: 'e.g. B.Tech (Computer Science)' },
  { name: 'experienceYears', label: 'Experience before joining (years)', type: 'number', min: 0, max: 60, help: 'Decimals allowed, e.g. 3.5' },
  { name: 'skills', label: 'Skills', maxLength: 1000, full: true, placeholder: 'Java, SQL, Excel', help: 'Separate with commas.' },
  { name: 'languages', label: 'Languages spoken', maxLength: 500, full: true, placeholder: 'English, Hindi, Gujarati', help: 'Separate with commas.' },
  { name: 'personalBio', label: 'Short bio', type: 'textarea', maxLength: 2000, full: true },
  { name: 'licenseNumber', label: 'Licence number', maxLength: 50, help: 'e.g. driving licence' },
  { name: 'licenseIssueDate', label: 'Licence issued', type: 'date' },
  { name: 'licenseExpiryDate', label: 'Licence expires', type: 'date' },
];

// ------------------------------------------------------------------ address form

/**
 * The fields of one address, names prefixed (cur_ / per_). The state is a list of Indian states
 * while the country is India and free text otherwise (both controls exist; one is shown).
 */
export function addressFields(prefix, states) {
  return [
    { name: `${prefix}line1`, label: 'Address line 1', maxLength: 200, full: true, placeholder: 'House / flat, building' },
    { name: `${prefix}line2`, label: 'Address line 2', maxLength: 200, full: true, placeholder: 'Street, area' },
    { name: `${prefix}line3`, label: 'Address line 3', maxLength: 200, full: true, placeholder: 'Landmark' },
    { name: `${prefix}city`, label: 'City', maxLength: 100 },
    { name: `${prefix}state`, label: 'State', type: 'select', emptyLabel: 'Select a state', options: states },
    { name: `${prefix}stateText`, label: 'State / region', maxLength: 60 },
    { name: `${prefix}postalCode`, label: 'PIN code', maxLength: 10 },
    { name: `${prefix}country`, label: 'Country', maxLength: 60, placeholder: INDIA },
  ];
}

/** Shows the state list in India and the free-text state elsewhere; call after the form is built. */
export function bindAddress(form, prefix) {
  const country = form.elements.namedItem(`${prefix}country`);
  const list = form.elements.namedItem(`${prefix}state`).closest('.app-field');
  const text = form.elements.namedItem(`${prefix}stateText`).closest('.app-field');
  const pin = form.elements.namedItem(`${prefix}postalCode`).closest('.app-field');
  const sync = () => {
    const india = !country.value.trim() || country.value.trim().toLowerCase() === 'india';
    list.hidden = !india;
    text.hidden = india;
    pin.querySelector('label').firstChild.textContent = india ? 'PIN code' : 'Postal code';
  };
  country.addEventListener('input', sync);
  sync();
}

/** Form values (cur_… / per_…) of an AddressDto. */
export function addressValues(prefix, address) {
  const india = !address?.country || address.country === INDIA;
  return {
    [`${prefix}line1`]: address?.line1, [`${prefix}line2`]: address?.line2, [`${prefix}line3`]: address?.line3,
    [`${prefix}city`]: address?.city, [`${prefix}postalCode`]: address?.postalCode,
    [`${prefix}country`]: address?.country ?? INDIA,
    [`${prefix}state`]: india ? address?.state : null,
    [`${prefix}stateText`]: india ? null : address?.state,
  };
}

/** The AddressDto from form values. */
export function readAddress(prefix, values) {
  const country = values[`${prefix}country`] || INDIA;
  const india = country.toLowerCase() === 'india';
  return {
    line1: values[`${prefix}line1`], line2: values[`${prefix}line2`], line3: values[`${prefix}line3`],
    city: values[`${prefix}city`], postalCode: values[`${prefix}postalCode`], country,
    state: india ? values[`${prefix}state`] : values[`${prefix}stateText`],
  };
}

/** "Flat 4, Sai Residency, Baner, Pune 411045, Maharashtra" (one line, parts that exist). */
export function formatAddress(address, states) {
  if (!address) return '';
  const stateLabel = states?.find((s) => s.value === address.state)?.label ?? address.state;
  const cityPin = [address.city, address.postalCode].filter(Boolean).join(' ');
  return [address.line1, address.line2, address.line3, cityPin, stateLabel,
    address.country && address.country !== INDIA ? address.country : null].filter(Boolean).join(', ');
}

// ------------------------------------------------------------------ payload

// ------------------------------------------------------------------ user account search

const ACCOUNT_LIMIT = 10;

/** Same order as the server: exact username, username starts, name starts, a name word starts, contains. */
function accountRank(account, text) {
  const username = account.username.toLowerCase();
  const name = (account.displayName ?? '').toLowerCase();
  if (username === text) return 0;
  if (username.startsWith(text)) return 1;
  if (name.startsWith(text)) return 2;
  if (name.includes(` ${text}`)) return 3;
  return 4;
}

/**
 * Turns the "User account (username)" text field into a search over accounts no other employee has
 * (3+ characters). Picking one fills in its username; typing a full username still works.
 *
 * @param employeeId when editing: that employee's own account is offered too
 */
export function attachAccountSearch(input, employeeId = null) {
  attachAutocomplete(input, {
    limit: ACCOUNT_LIMIT,
    search: (text, signal) => api.get(`/users/assignable?q=${encodeURIComponent(text)}&limit=${ACCOUNT_LIMIT}`
      + (employeeId ? `&employeeId=${employeeId}` : ''), { signal, silent: true }),
    matches: (account, text) => [account.username, account.displayName, account.email]
      .some((value) => value?.toLowerCase().includes(text)),
    rank: (account, text) => accountRank(account, text),
    label: (account) => ({
      primary: account.active ? account.displayName : `${account.displayName} (deactivated)`,
      secondary: `${account.username} · ${account.email}`,
    }),
    onSelect: (account) => {
      input.value = account.username;
      input.dispatchEvent(new Event('input', { bubbles: true }));     // unsaved-changes tracking
    },
    emptyText: 'No free account matches – create one in Setup → Users',
    signal: pageSignal(),
  });
}

/** API field paths ("personal.firstName", "job.branchId") → form field names ("firstName", "branchId"). */
export function lastSegments(fieldErrors = {}) {
  return Object.fromEntries(Object.entries(fieldErrors).map(([path, message]) => [path.split('.').pop(), message]));
}

/** "Java, SQL" ↔ ["Java", "SQL"]. */
export const splitTags = (text) => (text ? String(text).split(',').map((t) => t.trim()).filter(Boolean) : []);

/**
 * The full PUT /employees/{id} body from a loaded record, with `changes` (partial sections) laid
 * over it – each tab saves only its own part.
 */
export function updatePayload(record, changes = {}) {
  const base = {
    personal: {
      firstName: record.firstName, middleName: record.middleName, lastName: record.lastName,
      pseudoName: record.pseudoName, gender: record.gender, dateOfBirth: record.dateOfBirth,
      bloodGroup: record.bloodGroup, maritalStatus: record.maritalStatus, personalEmail: record.personalEmail,
      officialEmail: record.officialEmail, mobile: record.mobile, alternatePhone: record.alternatePhone,
    },
    joiningDate: record.joiningDate,
    confirmationDate: record.confirmationDate,
    assignedUsername: record.assignedUser?.username ?? null,
    address: record.address,
    terms: {
      workMode: record.terms?.workMode ?? null, probationMonths: record.terms?.probationMonths ?? null,
      noticePeriodDays: record.terms?.noticePeriodDays ?? null, hrManagerId: record.terms?.hrManager?.id ?? null,
    },
    emergency: record.emergency,
    background: record.background,
    hrRemarks: null,                   // null = keep
    version: record.version,
  };
  return {
    ...base,
    ...changes,
    personal: { ...base.personal, ...(changes.personal ?? {}) },
    terms: { ...base.terms, ...(changes.terms ?? {}) },
  };
}

/** One labelled form section (a heading above some fields) for the long Add form. */
export function formSection(title, defs, idPrefix, note = null) {
  return el('fieldset', { className: 'app-form-section' },
    el('legend', { className: 'app-form-section__title', text: title }),
    note ? el('p', { className: 'text-sm text-secondary-color mb-3', text: note }) : null,
    el('div', { className: 'app-form-grid app-form-grid--2' }, ...defs.map((def) => buildField(def, { idPrefix }))));
}
