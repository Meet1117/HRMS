/**
 * pages.js – what each Config page shows (columns) and edits (form fields). The key matches the
 * page URL (/config/<key>); `permission` is the master's permission module (<module>.view / .manage).
 * Field definitions follow form.js buildField(); option lists are loaded when the drawer opens.
 */
import { api } from '../../core/api.js';
import { el, badge } from '../../core/ui.js';
import { formatClock, formatDuration, EMPTY } from '../../core/format.js';
import { masterOptions } from './crud-page.js';

const CODE_FIELD = {
  name: 'code', label: 'Code', required: true, maxLength: 20, uppercase: true,
  help: 'Short unique code, e.g. HO or ENG. Letters, digits, - or _.', requiredMessage: 'Enter a code.',
};
const NAME_FIELD = { name: 'name', label: 'Name', required: true, maxLength: 100, requiredMessage: 'Enter a name.' };

// responsive: which columns fold under the row first on narrow screens (higher = sooner; 0 = never)
const STATUS_COLUMN = { title: 'Status', field: 'active', formatter: 'active', width: 110, responsive: 1 };
const CODE_COLUMN = { title: 'Code', field: 'code', formatter: 'mono', width: 120, responsive: 2 };
const NAME_COLUMN = { title: 'Name', field: 'name', formatter: 'primary', minWidth: 160, responsive: 0 };

const DAYS = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];
const dayLabel = (day) => day.charAt(0) + day.slice(1).toLowerCase();
const WEEKS = [1, 2, 3, 4, 5].map((n) => ({ value: n, label: ['1st', '2nd', '3rd', '4th', '5th'][n - 1] }));

let statesCache = null;
async function stateOptions() {
  statesCache ??= await api.get('/reference/indian-states');
  return statesCache;
}

/** "09:30 AM – 06:30 PM" or "09:00 PM → 06:00 AM (+1)" with a Night badge. */
function shiftTiming(cell) {
  const shift = cell.getRow().getData();
  const start = formatClock(shift.startTime);
  const end = formatClock(shift.endTime);
  const wrapper = el('span', { className: 'd-inline-flex align-items-center gap-2' });
  if (shift.crossesMidnight) {
    wrapper.append(el('span', { className: 'tabular-nums', text: `${start} → ${end} (+1)` }),
      badge('NIGHT', 'Night'));
  } else {
    wrapper.append(el('span', { className: 'tabular-nums', text: `${start} – ${end}` }));
  }
  return wrapper;
}

const minutes = (cell) => document.createTextNode(cell.getValue() === null ? EMPTY : `${cell.getValue()} min`);
const dayLengths = (cell) => {
  const shift = cell.getRow().getData();
  return el('span', { className: 'tabular-nums', text: `${formatDuration(shift.fullDayMinutes)} / ${formatDuration(shift.halfDayMinutes)}` });
};

export const CONFIG_PAGES = {
  branches: {
    permission: 'branch',
    endpoint: '/branches',
    singular: 'Branch',
    addLabel: 'Add Branch',
    emptyState: { iconName: 'map-pin', title: 'No branches yet', text: 'Add your office locations – employees, shifts and holidays belong to a branch.' },
    columns: [
      CODE_COLUMN, NAME_COLUMN,
      { title: 'City', field: 'city', minWidth: 120 },
      { title: 'State', field: 'stateName', sortField: 'state', minWidth: 140 },
      STATUS_COLUMN,
    ],
    defaults: { timezone: 'Asia/Kolkata' },
    fields: async () => [
      CODE_FIELD, NAME_FIELD,
      { name: 'addressLine1', label: 'Address line 1', maxLength: 200, full: true },
      { name: 'addressLine2', label: 'Address line 2', maxLength: 200, full: true },
      { name: 'city', label: 'City', maxLength: 100 },
      { name: 'state', label: 'State', type: 'select', required: true, emptyLabel: 'Select a state', options: await stateOptions(), requiredMessage: 'Choose a state.' },
      { name: 'pincode', label: 'PIN code', maxLength: 6, help: '6 digits' },
      { name: 'timezone', label: 'Time zone', maxLength: 40, help: 'Asia/Kolkata for all Indian branches.' },
    ],
  },

  departments: {
    permission: 'department',
    endpoint: '/departments',
    singular: 'Department',
    addLabel: 'Add Department',
    emptyState: { iconName: 'hierarchy-2', title: 'No departments yet', text: 'Add departments; a department can sit under a parent department.' },
    columns: [
      CODE_COLUMN, NAME_COLUMN,
      { title: 'Parent', field: 'parentName', formatter: 'muted', headerSort: false, minWidth: 160 },
      STATUS_COLUMN,
    ],
    fields: async (record) => [
      CODE_FIELD, NAME_FIELD,
      {
        name: 'parentDepartmentId', label: 'Parent department', type: 'select', numeric: true, full: true,
        emptyLabel: 'None (top level)', help: 'Optional – for sub-departments.',
        options: await masterOptions('/departments', {
          currentId: record?.parentDepartmentId, currentLabel: record?.parentName, exclude: record?.id,
        }),
      },
    ],
  },

  designations: {
    permission: 'designation',
    endpoint: '/designations',
    singular: 'Designation',
    addLabel: 'Add Designation',
    emptyState: { iconName: 'user', title: 'No designations yet', text: 'Add job titles such as Software Engineer or HR Executive.' },
    columns: [CODE_COLUMN, NAME_COLUMN, STATUS_COLUMN],
    fields: async () => [CODE_FIELD, NAME_FIELD],
  },

  grades: {
    permission: 'grade',
    endpoint: '/grades',
    singular: 'Grade',
    addLabel: 'Add Grade',
    initialSort: [{ column: 'level', dir: 'asc' }],
    emptyState: { iconName: 'chart-bar', title: 'No grades yet', text: 'Add grades with a level to order them (e.g. G1 = 1).' },
    columns: [
      { title: 'Level', field: 'level', numeric: true, width: 100 },
      CODE_COLUMN, NAME_COLUMN, STATUS_COLUMN,
    ],
    fields: async () => [
      CODE_FIELD, NAME_FIELD,
      { name: 'level', label: 'Level', type: 'number', required: true, min: 0, max: 999, help: 'Lower = junior. Used for ordering.', requiredMessage: 'Enter a level.' },
    ],
  },

  'employment-types': {
    permission: 'employment_type',
    endpoint: '/employment-types',
    singular: 'Employment type',
    addLabel: 'Add Employment Type',
    emptyState: { iconName: 'users', title: 'No employment types yet' },
    columns: [CODE_COLUMN, NAME_COLUMN, STATUS_COLUMN],
    fields: async () => [CODE_FIELD, NAME_FIELD],
  },

  shifts: {
    permission: 'shift',
    endpoint: '/shifts',
    singular: 'Shift',
    addLabel: 'Add Shift',
    emptyState: { iconName: 'clock-hour-4', title: 'No shifts yet', text: 'Add Day and Night shifts. A shift ending before it starts is a night shift.' },
    columns: [
      CODE_COLUMN, NAME_COLUMN,
      { title: 'Timing', field: 'startTime', formatter: shiftTiming, minWidth: 270, responsive: 0 },
      { title: 'Grace', field: 'graceMinutes', formatter: minutes, numeric: true, width: 100, responsive: 2, headerSort: false },
      { title: 'Full / half day', field: 'fullDayMinutes', formatter: dayLengths, numeric: true, width: 150, responsive: 2, headerSort: false },
      { title: 'Branch', field: 'branchName', headerSort: false, minWidth: 120, responsive: 3,
        formatter: (cell) => document.createTextNode(cell.getValue() ?? 'All branches') },
      STATUS_COLUMN,
    ],
    defaults: { graceMinutes: 0 },
    fields: async (record) => [
      CODE_FIELD, NAME_FIELD,
      { name: 'startTime', label: 'Starts at', type: 'time', required: true, requiredMessage: 'Enter the start time.' },
      { name: 'endTime', label: 'Ends at', type: 'time', required: true, requiredMessage: 'Enter the end time.',
        help: 'Earlier than the start = night shift ending the next day.' },
      { name: 'graceMinutes', label: 'Grace (minutes)', type: 'number', required: true, min: 0, max: 1440,
        help: 'Late arrivals within this time are not marked late.' },
      { name: 'fullDayMinutes', label: 'Full day (minutes)', type: 'number', required: true, min: 1, max: 1440,
        help: 'Minimum worked minutes for a full day, e.g. 480 = 8h.' },
      { name: 'halfDayMinutes', label: 'Half day (minutes)', type: 'number', required: true, min: 1, max: 1440,
        help: 'Minimum worked minutes for a half day, e.g. 240 = 4h.' },
      { name: 'branchId', label: 'Branch', type: 'select', numeric: true, emptyLabel: 'All branches',
        options: await masterOptions('/branches', { currentId: record?.branchId, currentLabel: record?.branchName }) },
    ],
  },

  'weekly-offs': {
    permission: 'weekly_off',
    endpoint: '/weekly-off-rules',
    singular: 'Weekly-off rule',
    addLabel: 'Add Weekly Off',
    searchPlaceholder: 'Search…',
    initialSort: [{ column: 'branchName', dir: 'asc' }],
    emptyState: { iconName: 'calendar-event', title: 'No weekly offs yet', text: 'For example: every Sunday, or the 2nd & 4th Saturday.' },
    columns: [
      { title: 'Branch', field: 'branchName', sortField: 'branch.name', formatter: 'primary', minWidth: 150 },
      { title: 'Applies to', field: 'shiftName', headerSort: false, minWidth: 150,
        formatter: (cell) => document.createTextNode(cell.getValue() ? `${cell.getValue()} shift only` : 'Whole branch') },
      { title: 'Weekly off', field: 'description', headerSort: false, minWidth: 180 },
      STATUS_COLUMN,
    ],
    fields: async (record) => {
      const shifts = await masterOptions('/shifts', { currentId: record?.shiftId, currentLabel: record?.shiftName });
      return [
        { name: 'branchId', label: 'Branch', type: 'select', numeric: true, required: true, emptyLabel: 'Select a branch',
          requiredMessage: 'Choose a branch.',
          options: await masterOptions('/branches', { currentId: record?.branchId, currentLabel: record?.branchName }) },
        { name: 'shiftId', label: 'Shift', type: 'select', numeric: true, emptyLabel: 'Whole branch (all shifts)',
          help: "A shift's own rules replace the branch rules for that shift.",
          options: shifts },
        { name: 'dayOfWeek', label: 'Day', type: 'select', required: true, emptyLabel: 'Select a day', requiredMessage: 'Choose a day.',
          options: DAYS.map((day) => ({ value: day, label: dayLabel(day) })) },
        { name: 'weekNumbers', label: 'Which weeks of the month', type: 'checkboxes', numeric: true, full: true,
          options: WEEKS, help: 'Leave all unticked for every week. 2nd & 4th = the 2nd and 4th occurrence of that day.' },
      ];
    },
    /** Only shifts usable in the chosen branch (its own or all-branch shifts). */
    afterBuild: (form) => {
      const branchSelect = form.elements.namedItem('branchId');
      const shiftSelect = form.elements.namedItem('shiftId');
      const shiftBranch = new Map();
      // Option branch is kept on the element so the list can be filtered without another request
      api.get('/shifts/options').then((shifts) => {
        shifts.forEach((shift) => shiftBranch.set(String(shift.id), shift.branchId == null ? null : String(shift.branchId)));
        filterShifts();
      });
      const filterShifts = () => {
        for (const option of shiftSelect.options) {
          if (!option.value) continue;
          const owner = shiftBranch.get(option.value);
          option.hidden = owner !== undefined && owner !== null && owner !== branchSelect.value;
        }
        if (shiftSelect.selectedOptions[0]?.hidden) shiftSelect.value = '';
      };
      branchSelect.addEventListener('change', filterShifts);
    },
  },
};
