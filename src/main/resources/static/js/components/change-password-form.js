/**
 * change-password-form.js – the "current / new / confirm password" form, shared by the forced
 * first-login page (/change-password) and the voluntary modal from the user menu.
 *
 * Field names match the API: currentPassword, newPassword (+ confirmPassword, checked here only).
 */
import { api } from '../core/api.js';
import { el, icon, toast, modal, confirm, setButtonLoading } from '../core/ui.js';
import {
  bindPasswordToggles, bindRequiredValidation, setFieldError, showFieldErrors, validateRequired,
  clearFieldErrors, focusFirstError,
} from '../core/form.js';
import { bindPasswordChecklist, meetsPasswordRules } from '../core/password-rules.js';

const MISMATCH = "The passwords don't match.";
const RULES_NOT_MET = 'Your new password doesn\'t meet all the rules below.';

/**
 * Validates and submits the form. Calls onSuccess(user) after the password changed.
 * Returns { isDirty() } so a modal can ask before discarding typed values.
 */
export function bindChangePasswordForm(form, { submitButton, onSuccess }) {
  const currentEl = form.elements.namedItem('currentPassword');
  const newEl = form.elements.namedItem('newPassword');
  const confirmEl = form.elements.namedItem('confirmPassword');

  bindRequiredValidation(form);
  bindPasswordToggles(form);
  bindPasswordChecklist(newEl, form.querySelector('[data-password-checklist]'));
  confirmEl.addEventListener('blur', () => {
    if (confirmEl.value && confirmEl.value !== newEl.value) setFieldError(confirmEl, MISMATCH);
  });

  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    clearFieldErrors(form);
    if (!validateRequired(form)) return;
    if (!meetsPasswordRules(newEl.value)) {
      setFieldError(newEl, RULES_NOT_MET);
      focusFirstError(form);
      return;
    }
    if (confirmEl.value !== newEl.value) {
      setFieldError(confirmEl, MISMATCH);
      focusFirstError(form);
      return;
    }

    const restore = setButtonLoading(submitButton, 'Saving…');
    try {
      const user = await api.post('/auth/change-password',
        { currentPassword: currentEl.value, newPassword: newEl.value }, { silent: true });
      onSuccess(user);
    } catch (error) {
      restore();
      if (!showFieldErrors(form, error.fieldErrors)) {
        toast.error("Couldn't change password", { description: error.message });
      }
    }
  });

  return { isDirty: () => [currentEl, newEl, confirmEl].some((input) => input.value !== '') };
}

/** Builds one labelled password input with show/hide button and error line. */
export function passwordField({ id, name, label, autocomplete, withChecklist = false }) {
  const input = el('input', {
    className: 'form-control',
    attrs: {
      type: 'password', id, name, autocomplete, maxlength: '64', required: true,
      'aria-describedby': `${id}-error`, 'data-required-message': `Enter ${label.toLowerCase()}.`,
    },
  });
  const toggle = el('button', {
    className: 'app-icon-btn app-input-group__action',
    attrs: { type: 'button', 'data-toggle-password': id, 'aria-label': 'Show password', 'aria-pressed': 'false' },
  }, icon('eye'));
  return el('div', { className: 'app-field' },
    el('label', { className: 'form-label', attrs: { for: id } },
      document.createTextNode(label), el('span', { className: 'app-field__required', text: '*', attrs: { 'aria-hidden': 'true' } })),
    el('div', { className: 'app-input-group app-input-group--action-right' }, input, toggle),
    el('p', { className: 'app-field__error', attrs: { id: `${id}-error`, hidden: true } }),
    withChecklist ? el('div', { attrs: { 'data-password-checklist': '' } }) : null);
}

/** The voluntary "Change password" modal (§15.1: change password = modal). */
export function openChangePasswordDialog() {
  const formId = 'change-password-dialog-form';
  const form = el('form', { attrs: { id: formId, novalidate: true } },
    passwordField({ id: 'dlg-current-password', name: 'currentPassword', label: 'Current password', autocomplete: 'current-password' }),
    passwordField({ id: 'dlg-new-password', name: 'newPassword', label: 'New password', autocomplete: 'new-password', withChecklist: true }),
    passwordField({ id: 'dlg-confirm-password', name: 'confirmPassword', label: 'Confirm new password', autocomplete: 'new-password' }),
    el('p', { className: 'text-sm text-secondary-color', text: 'You will stay signed in here; other devices will be signed out.' }));

  const cancelBtn = el('button', { className: 'btn btn-secondary', text: 'Cancel', attrs: { type: 'button' } });
  const saveBtn = el('button', { className: 'btn btn-primary', attrs: { type: 'submit', form: formId } },
    icon('key'), document.createTextNode('Change Password'));

  let controls = null;
  let discardConfirmed = false;
  const dialog = modal({
    title: 'Change password',
    body: form,
    footer: [cancelBtn, saveBtn],
    beforeClose: () => {
      if (discardConfirmed || !controls?.isDirty()) return true;
      confirm({ title: 'Discard changes?', message: 'The passwords you typed will be lost.', confirmText: 'Discard', variant: 'warning' })
        .then(({ confirmed }) => {
          if (confirmed) {
            discardConfirmed = true;
            dialog.close();
          }
        });
      return false;
    },
  });

  controls = bindChangePasswordForm(form, {
    submitButton: saveBtn,
    onSuccess: () => {
      discardConfirmed = true;
      dialog.close();
      toast.success('Password changed', { description: 'Other devices have been signed out.' });
    },
  });
  cancelBtn.addEventListener('click', () => dialog.dismiss());
}
