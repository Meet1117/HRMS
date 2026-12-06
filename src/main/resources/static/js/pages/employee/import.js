/**
 * import.js – Import employees from Excel: 1) download the template, 2) choose the filled file and
 * Check it (every problem by row and column – nothing is saved), 3) Import – only when every row is
 * correct; all employees are then added together, or none. Needs employee.import + employee.create.
 */
import { can } from '../../core/auth.js';
import { api } from '../../core/api.js';
import { el, icon, toast, confirm, noAccessState, setButtonLoading } from '../../core/ui.js';

/** Called by app.js / router.js each time the page is shown. */
export function mount({ user, main }) {
  if (!can(user, 'employee.import') || !can(user, 'employee.create')) {
    main.replaceChildren(noAccessState());
    return;
  }
  const host = main.querySelector('#employee-import');
  let file = null;

  // ---------- step 1: template
  const templateBtn = el('button', { className: 'btn btn-secondary', attrs: { type: 'button' } },
    icon('download'), document.createTextNode('Download template'));
  templateBtn.addEventListener('click', async () => {
    const restore = setButtonLoading(templateBtn, 'Preparing…');
    try {
      await api.download('/employees/import/template', 'employee-import-template.xlsx');
    } catch (error) {
      toast.error("Couldn't download the template", { description: error.message });
    } finally {
      restore();
    }
  });

  // ---------- step 2: file + check
  const input = el('input', { className: 'form-control', attrs: { type: 'file', id: 'import-file', accept: '.xlsx,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' } });
  const checkBtn = el('button', { className: 'btn btn-primary', attrs: { type: 'button', disabled: true } },
    icon('file-spreadsheet'), document.createTextNode('Check file'));
  const result = el('div', { className: 'mt-4', attrs: { 'aria-live': 'polite' } });
  input.addEventListener('change', () => {
    file = input.files?.[0] ?? null;
    checkBtn.disabled = !file;
    result.replaceChildren();
  });
  checkBtn.addEventListener('click', () => send('check', checkBtn));

  host.replaceChildren(
    el('div', { className: 'app-grid app-grid--2 align-items-start' },
      step(1, 'Download the template', 'An Excel file with the right columns, drop-down lists for departments, designations, branches and more, and an instructions sheet. Required columns are marked * and highlighted.', templateBtn),
      step(2, 'Fill it in and check it', 'One row per new employee. Nothing is saved when you check – you get a list of anything to fix.',
        el('div', { className: 'd-flex flex-column gap-2' },
          el('label', { className: 'form-label', text: 'Filled template (.xlsx)', attrs: { for: 'import-file' } }), input,
          el('div', {}, checkBtn)))),
    result);

  /** POSTs the file to /import/check or /import and shows the report. */
  async function send(mode, button) {
    if (!file) return;
    const body = new FormData();
    body.append('file', file);
    const restore = setButtonLoading(button, mode === 'check' ? 'Checking…' : 'Importing…');
    try {
      const report = await api.post(mode === 'check' ? '/employees/import/check' : '/employees/import', body, { silent: true });
      restore();
      showReport(report, mode);
    } catch (error) {
      restore();
      toast.error(mode === 'check' ? "Couldn't check the file" : "Couldn't import", { description: error.message });
    }
  }

  function showReport(report, mode) {
    if (report.imported) {
      toast.success(`${report.created} employees imported`);
      result.replaceChildren(el('div', { className: 'app-alert app-alert--success' }, icon('circle-check'),
        el('div', {},
          el('p', { className: 'fw-semibold', text: `${report.created} employees were added.` }),
          el('p', { className: 'text-sm', text: 'Open the list to review them. Assign user accounts on each employee\'s page if you didn\'t in the file.' }),
          el('a', { className: 'btn btn-primary btn-sm mt-2', text: 'Go to Employees', attrs: { href: '/employees' } }))));
      input.value = '';
      file = null;
      checkBtn.disabled = true;
      return;
    }
    if (report.errors.length === 0) {
      const importBtn = el('button', { className: 'btn btn-primary', attrs: { type: 'button' } },
        icon('upload'), document.createTextNode(`Import ${report.totalRows} employees`));
      importBtn.addEventListener('click', async () => {
        const { confirmed } = await confirm({
          title: `Import ${report.totalRows} employees?`,
          message: 'They are added as new employees. If anything fails while saving, none of them is kept.',
          confirmText: 'Import',
        });
        if (confirmed) send('import', importBtn);
      });
      result.replaceChildren(el('section', { className: 'app-card' },
        stepTitle(3, 'Import'),
        el('div', { className: 'app-alert app-alert--success mb-3' }, icon('circle-check'),
          el('p', { text: `All ${report.totalRows} rows are correct.` })),
        importBtn));
      return;
    }
    const rows = report.errors.map((error) => el('tr', {},
      el('td', { className: 'tabular-nums', text: error.row === 0 ? 'File' : String(error.row) }),
      el('td', { text: error.column ?? '' }),
      el('td', { text: error.message })));
    result.replaceChildren(el('section', { className: 'app-card' },
      el('div', { className: 'app-alert app-alert--danger mb-3' }, icon('alert-triangle'),
        el('div', {},
          el('p', { className: 'fw-semibold', text: mode === 'check'
            ? `${report.errors.length} ${report.errors.length === 1 ? 'problem' : 'problems'} found – nothing was saved.`
            : 'Nothing was imported.' }),
          el('p', { className: 'text-sm', text: `${report.validRows} of ${report.totalRows} rows are correct. Fix the rows below in Excel, save, and check again.` }))),
      el('div', { className: 'table-responsive' },
        el('table', { className: 'table table-sm align-middle mb-0' },
          el('thead', {}, el('tr', {}, el('th', { text: 'Row', attrs: { scope: 'col' } }), el('th', { text: 'Column', attrs: { scope: 'col' } }),
            el('th', { text: 'Problem', attrs: { scope: 'col' } }))),
          el('tbody', {}, ...rows)))));
  }
}

function stepTitle(number, title) {
  return el('h2', { className: 'app-card__title mb-2 d-flex align-items-center gap-2' },
    el('span', { className: 'app-step-number', text: String(number) }), document.createTextNode(title));
}

function step(number, title, text, action) {
  return el('section', { className: 'app-card' }, stepTitle(number, title),
    el('p', { className: 'text-sm text-secondary-color mb-3', text }), action);
}
