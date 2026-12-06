/**
 * company-form.js – the single company profile form (name, address, statutory numbers).
 * Moved from the old Company Setup page; shown by Setup → Company (Phase B).
 */
import { api } from '../../core/api.js';
import { el, icon, toast, skeleton, setButtonLoading } from '../../core/ui.js';
import {
  buildField, fillForm, readForm, showFieldErrors, validateRequired, bindRequiredValidation, clearFieldErrors,
  setFormDisabled,
} from '../../core/form.js';

const SECTIONS = (states) => [
  {
    title: 'Company',
    help: 'Shown on letters and reports.',
    fields: [
      { name: 'name', label: 'Company name', required: true, maxLength: 150, requiredMessage: 'Enter the company name.' },
      { name: 'legalName', label: 'Legal name', maxLength: 200, help: 'As registered, if different.' },
    ],
  },
  {
    title: 'Registered address',
    fields: [
      { name: 'addressLine1', label: 'Address line 1', maxLength: 200, full: true },
      { name: 'addressLine2', label: 'Address line 2', maxLength: 200, full: true },
      { name: 'city', label: 'City', maxLength: 100 },
      { name: 'state', label: 'State', type: 'select', emptyLabel: 'Select a state', options: states },
      { name: 'pincode', label: 'PIN code', maxLength: 6, help: '6 digits' },
    ],
  },
  {
    title: 'Statutory numbers',
    help: 'Used later for payroll and compliance (Phase 2).',
    fields: [
      { name: 'pan', label: 'PAN', maxLength: 10, uppercase: true, placeholder: 'ABCDE1234F' },
      { name: 'tan', label: 'TAN', maxLength: 10, uppercase: true, placeholder: 'ABCD12345E' },
      { name: 'gstin', label: 'GSTIN', maxLength: 15, uppercase: true, placeholder: '27ABCDE1234F1Z5', help: 'Contains the PAN in characters 3–12.' },
      { name: 'pfCode', label: 'PF establishment code', maxLength: 30, uppercase: true },
      { name: 'esiCode', label: 'ESI employer code', maxLength: 30 },
    ],
  },
];

export async function createCompanyForm(panel, { canManage }) {
  const card = el('div', { className: 'app-card' });
  panel.replaceChildren(card);
  const loading = skeleton(card, { lines: 6 });

  let company;
  let states;
  try {
    [company, states] = await Promise.all([api.get('/company'), api.get('/reference/indian-states')]);
  } catch (error) {
    loading.clear();
    card.replaceChildren(el('p', { className: 'text-danger', text: `Couldn't load company details. ${error.message}` }));
    return;
  }
  loading.clear();

  const form = el('form', { attrs: { id: 'company-form', novalidate: true } },
    ...SECTIONS(states).map((section) => el('section', { className: 'app-form-section' },
      el('h2', { className: 'app-form-section__title', text: section.title }),
      section.help ? el('p', { className: 'app-form-section__help', text: section.help }) : null,
      el('div', { className: 'app-form-grid app-form-grid--2' },
        ...section.fields.map((def) => buildField(def, { idPrefix: 'company' }))))));

  const saveBtn = el('button', { className: 'btn btn-primary', attrs: { type: 'submit', form: 'company-form' } },
    icon('check'), document.createTextNode('Save Company Details'));
  card.replaceChildren(form, canManage ? el('div', { className: 'app-form-actions' }, saveBtn) : null);

  fillForm(form, company ?? {});
  bindRequiredValidation(form);
  if (!canManage) setFormDisabled(form, true);

  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    clearFieldErrors(form);
    if (!validateRequired(form)) return;
    const restore = setButtonLoading(saveBtn, 'Saving…');
    try {
      company = await api.put('/company', { ...readForm(form), version: company?.version ?? null }, { silent: true });
      fillForm(form, company);
      restore();
      toast.success('Company details saved');
    } catch (error) {
      restore();
      if (error.errorCode === 'CONCURRENT_MODIFICATION') {
        toast.error('Someone else changed the company details', { description: 'Reload the page to see them.' });
      } else if (!showFieldErrors(form, error.fieldErrors)) {
        toast.error("Couldn't save", { description: error.message });
      }
    }
  });
}
