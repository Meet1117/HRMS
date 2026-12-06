/**
 * crud-page.js – one Config page: the standard table + an "Add" button + a drawer form
 * for add/edit, and activate/deactivate actions. Driven by a config (see pages.js).
 */
import { api } from '../../core/api.js';
import { el, icon, toast, confirm, drawer, setButtonLoading } from '../../core/ui.js';
import {
  buildField, fillForm, readForm, setFieldError, showFieldErrors, validateRequired, bindRequiredValidation,
  clearFieldErrors, setFormDisabled,
} from '../../core/form.js';
import { createTable, actionsFormatter } from '../../core/table.js';

/**
 * @param panel     the element the table goes into
 * @param config    { endpoint, singular, addLabel, columns, fields(record) → Promise<defs[]>,
 *                    initialSort, emptyState, extraFilters, afterBuild(form, record), searchPlaceholder }
 * @param canManage true if the user holds <master>.manage
 */
export function createCrudPage(panel, config, { canManage }) {
  const addBtn = canManage
    ? el('button', { className: 'btn btn-primary', attrs: { type: 'button' } }, icon('plus'), document.createTextNode(config.addLabel))
    : null;
  addBtn?.addEventListener('click', () => openForm(null));

  const actions = [
    { label: canManage ? 'Edit' : 'View', icon: canManage ? 'pencil' : 'eye', onClick: (row) => openForm(row) },
  ];
  if (canManage) {
    actions.push({
      label: (row) => (row.active ? 'Deactivate' : 'Activate'),
      icon: (row) => (row.active ? 'circle-off' : 'circle-check'),
      onClick: (row) => toggleActive(row),
    });
  }

  const tableHost = el('div');
  panel.replaceChildren(tableHost);
  const table = createTable(tableHost, {
    endpoint: config.endpoint,
    columns: [
      ...config.columns,
      { title: '', field: 'actions', formatter: actionsFormatter(actions), headerSort: false, width: 104, hozAlign: 'right', responsive: 0 },
    ],
    searchPlaceholder: config.searchPlaceholder ?? 'Search by code or name…',
    toolbarActions: addBtn ? [addBtn] : [],
    extraFilters: config.extraFilters ?? [],
    initialSort: config.initialSort,
    emptyState: {
      ...config.emptyState,
      action: canManage ? { label: config.addLabel, icon: 'plus', onClick: () => openForm(null) } : null,
    },
  });

  async function openForm(record) {
    const formId = `form-${config.endpoint.replaceAll('/', '')}`;
    let defs;
    try {
      defs = await config.fields(record);
    } catch (error) {
      toast.error("Couldn't open the form", { description: error.message });
      return;
    }
    const form = el('form', { className: 'app-form-grid app-form-grid--2', attrs: { id: formId, novalidate: true } },
      ...defs.map((def) => buildField(def, { idPrefix: formId })));
    fillForm(form, record ?? config.defaults ?? {});
    bindRequiredValidation(form);
    config.afterBuild?.(form, record);
    if (!canManage) setFormDisabled(form, true);
    const initial = JSON.stringify(readForm(form));

    const cancelBtn = el('button', { className: 'btn btn-secondary', text: canManage ? 'Cancel' : 'Close', attrs: { type: 'button' } });
    const saveBtn = canManage
      ? el('button', { className: 'btn btn-primary', attrs: { type: 'submit', form: formId } },
        icon('check'), document.createTextNode(record ? 'Save Changes' : config.addLabel))
      : null;

    let confirmedDiscard = false;
    const panelDrawer = drawer({
      title: record ? (canManage ? `Edit ${config.singular.toLowerCase()}` : config.singular) : config.addLabel,
      subtitle: record ? (record.name ?? record.description ?? '') : '',
      body: form,
      footer: saveBtn ? [cancelBtn, saveBtn] : [cancelBtn],
      beforeClose: () => {
        if (!canManage || confirmedDiscard || JSON.stringify(readForm(form)) === initial) return true;
        confirm({ title: 'Discard changes?', message: "What you typed hasn't been saved.", confirmText: 'Discard Changes', variant: 'warning' })
          .then(({ confirmed }) => {
            if (confirmed) {
              confirmedDiscard = true;
              panelDrawer.close();
            }
          });
        return false;
      },
    });
    cancelBtn.addEventListener('click', () => panelDrawer.dismiss());

    form.addEventListener('submit', async (event) => {
      event.preventDefault();
      clearFieldErrors(form);
      if (!validateRequired(form)) return;
      const payload = { ...readForm(form), version: record?.version ?? null };
      const restore = setButtonLoading(saveBtn, 'Saving…');
      try {
        if (record) {
          await api.put(`${config.endpoint}/${record.id}`, payload, { silent: true });
        } else {
          await api.post(config.endpoint, payload, { silent: true });
        }
        confirmedDiscard = true;
        panelDrawer.close();
        toast.success(record ? `${config.singular} saved` : `${config.singular} added`);
        table.reload();
      } catch (error) {
        restore();
        if (error.errorCode === 'DUPLICATE_RESOURCE' && form.elements.namedItem('code')) {
          setFieldError(form.elements.namedItem('code'), error.message);
          form.elements.namedItem('code').focus();
        } else if (error.errorCode === 'CONCURRENT_MODIFICATION') {
          confirmedDiscard = true;
          panelDrawer.close();
          toast.error('Someone else changed this record', { description: 'We reloaded the list – please open it again.' });
          table.reload();
        } else if (!showFieldErrors(form, error.fieldErrors)) {
          toast.error("Couldn't save", { description: error.message });
        }
      }
    });
  }

  async function toggleActive(row) {
    const label = row.name ?? row.description;
    if (row.active) {
      const { confirmed } = await confirm({
        title: `Deactivate ${label}?`,
        message: 'It will no longer appear in drop-downs for new records. Existing records keep it, and you can activate it again later.',
        confirmText: `Deactivate ${config.singular}`,
        variant: 'warning',
      });
      if (!confirmed) return;
    }
    try {
      await api.post(`${config.endpoint}/${row.id}/${row.active ? 'deactivate' : 'activate'}`, undefined, { silent: true });
      toast.success(`${config.singular} ${row.active ? 'deactivated' : 'activated'}`);
      table.reload();
    } catch (error) {
      toast.error(`Couldn't ${row.active ? 'deactivate' : 'activate'}`, { description: error.message });
    }
  }

  return { reload: table.reload };
}

/**
 * Options for a drop-down from a master's /options endpoint (active only, plus the record's
 * current value marked inactive). `raw` keeps the whole option (e.g. a shift's branchId).
 */
export async function masterOptions(endpoint, { currentId = null, currentLabel = null, exclude = null } = {}) {
  const items = await api.get(`${endpoint}/options`);
  const options = items.filter((item) => item.id !== exclude).map((item) => ({ value: item.id, label: item.name, raw: item }));
  if (currentId && !options.some((option) => option.value === currentId)) {
    options.push({ value: currentId, label: `${currentLabel ?? currentId} (inactive)` });
  }
  return options;
}
