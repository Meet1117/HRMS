/**
 * add.js – Add employee: the essentials (personal, contact, job, terms, optional user account) on one
 * page. Address, emergency contact, background, bank and IDs are added later on the employee's page.
 * Needs employee.create.
 */
import { can } from '../../core/auth.js';
import { api } from '../../core/api.js';
import { el, icon, toast, confirm, noAccessState, skeleton, setButtonLoading } from '../../core/ui.js';
import { fillForm, readForm, showFieldErrors, validateRequired, bindRequiredValidation, clearFieldErrors } from '../../core/form.js';
import { navigate } from '../../core/router.js';
import { pageSignal, guardLeave } from '../../core/page.js';
import {
  loadOptions, personalFields, contactFields, jobFields, termsFields, formSection, todayIso, lastSegments, attachAccountSearch, NEW_STATUSES,
} from './shared.js';

const FORM_ID = 'employee-add-form';

/** Called by app.js / router.js each time the page is shown. */
export async function mount({ user, main }) {
  if (!can(user, 'employee.create')) {
    main.replaceChildren(noAccessState());
    return;
  }
  const host = main.querySelector('#employee-add');
  const loading = skeleton(host, { lines: 10 });
  let options;
  try {
    options = await loadOptions({ employees: true });
  } catch (error) {
    loading.clear();
    host.replaceChildren(el('p', { className: 'text-danger', text: `Couldn't load the form. ${error.message}` }));
    return;
  }
  loading.clear();

  const form = el('form', { className: 'app-card', attrs: { id: FORM_ID, novalidate: true } },
    formSection('Employee code', [
      { name: 'employeeCode', label: 'Employee code', maxLength: 20, uppercase: true, placeholder: 'Leave empty for the next EMP number', help: 'Only if the employee already has a code.' },
    ], FORM_ID),
    formSection('Personal', personalFields(), FORM_ID),
    formSection('Contact', contactFields(), FORM_ID),
    formSection('Job', [
      { name: 'joiningDate', label: 'Joining date', type: 'date', required: true, requiredMessage: 'Enter the joining date.' },
      { name: 'confirmationDate', label: 'Confirmation date', type: 'date', help: 'When probation ended (if it has).' },
      ...jobFields(options, { statuses: NEW_STATUSES }),
    ], FORM_ID),
    formSection('Employment terms', termsFields(options), FORM_ID),
    formSection('User account', [
      { name: 'assignedUsername', label: 'Username', maxLength: 50, full: true, placeholder: 'e.g. meet@gmail.com',
        help: 'Optional. Type 3+ letters of a name, username or email to find an account from Setup → Users. You can assign it later.' },
    ], FORM_ID));
  fillForm(form, { joiningDate: todayIso(), status: 'PROBATION', workMode: 'OFFICE' });
  bindRequiredValidation(form);

  const saveBtn = el('button', { className: 'btn btn-primary', attrs: { type: 'submit', form: FORM_ID } },
    icon('check'), document.createTextNode('Add Employee'));
  const cancelLink = el('a', { className: 'btn btn-secondary', text: 'Cancel', attrs: { href: '/employees' } });
  form.append(el('div', { className: 'app-form-actions' }, cancelLink, saveBtn));
  host.replaceChildren(form);
  attachAccountSearch(form.elements.namedItem('assignedUsername'));
  form.querySelector('input[name="firstName"]').focus();

  let saved = false;
  const initial = JSON.stringify(readForm(form));
  const dirty = () => !saved && JSON.stringify(readForm(form)) !== initial;
  guardLeave(async () => !dirty() || (await confirm({
    title: 'Discard this employee?', message: "What you typed hasn't been saved.", confirmText: 'Discard', variant: 'warning',
  })).confirmed);
  window.addEventListener('beforeunload', (event) => {
    if (dirty()) event.preventDefault();
  }, { signal: pageSignal() });

  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    clearFieldErrors(form);
    if (!validateRequired(form)) return;
    const v = readForm(form);
    const request = {
      employeeCode: v.employeeCode,
      personal: {
        firstName: v.firstName, middleName: v.middleName, lastName: v.lastName, pseudoName: v.pseudoName,
        gender: v.gender, dateOfBirth: v.dateOfBirth, bloodGroup: v.bloodGroup, maritalStatus: v.maritalStatus,
        officialEmail: v.officialEmail, personalEmail: v.personalEmail, mobile: v.mobile, alternatePhone: v.alternatePhone,
      },
      joiningDate: v.joiningDate,
      confirmationDate: v.confirmationDate,
      job: {
        branchId: v.branchId, departmentId: v.departmentId, designationId: v.designationId, gradeId: v.gradeId,
        shiftId: v.shiftId, employmentTypeId: v.employmentTypeId, reportingManagerId: v.reportingManagerId, status: v.status,
      },
      terms: { workMode: v.workMode, probationMonths: v.probationMonths, noticePeriodDays: v.noticePeriodDays, hrManagerId: v.hrManagerId },
      assignedUsername: v.assignedUsername,
    };
    const restore = setButtonLoading(saveBtn, 'Adding…');
    try {
      const created = await api.post('/employees', request, { silent: true });
      saved = true;
      toast.success('Employee added', { description: `${created.fullName} is ${created.employeeCode}.` });
      await navigate(`/employees/${created.id}`, { replace: true });
    } catch (error) {
      restore();
      if (!showFieldErrors(form, lastSegments(error.fieldErrors))) {
        toast.error("Couldn't add the employee", { description: error.message });
      }
    }
  });
}

