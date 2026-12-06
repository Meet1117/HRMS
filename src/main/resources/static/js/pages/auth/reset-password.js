/**
 * reset-password.js – sets a new password with the token from the emailed link.
 * The token is removed from the address bar right away (so it doesn't stay in history or get
 * shared by copying the URL) and kept in memory only.
 */
import { api } from '../../core/api.js';
import { toast, setButtonLoading } from '../../core/ui.js';
import {
  bindPasswordToggles, bindRequiredValidation, clearFieldErrors, focusFirstError, setFieldError, showFieldErrors,
  validateRequired,
} from '../../core/form.js';
import { bindPasswordChecklist, meetsPasswordRules } from '../../core/password-rules.js';

const formEl = document.getElementById('reset-form');
const submitBtnEl = document.getElementById('reset-submit');
const invalidEl = document.getElementById('reset-invalid');
const newEl = document.getElementById('reset-new-password');
const confirmEl = document.getElementById('reset-confirm-password');

const params = new URLSearchParams(window.location.search);
const token = params.get('token');
window.history.replaceState(null, '', window.location.pathname);

// Welcome-invitation texts (?welcome=1) are rendered by the server (AuthPageController).

function showInvalidLink() {
  formEl.hidden = true;
  invalidEl.hidden = false;
}

if (!token) {
  showInvalidLink();
}

bindRequiredValidation(formEl);
bindPasswordToggles(formEl);
bindPasswordChecklist(newEl, formEl.querySelector('[data-password-checklist]'));

formEl.addEventListener('submit', async (event) => {
  event.preventDefault();
  clearFieldErrors(formEl);
  if (!validateRequired(formEl)) return;
  if (!meetsPasswordRules(newEl.value)) {
    setFieldError(newEl, "Your new password doesn't meet all the rules below.");
    focusFirstError(formEl);
    return;
  }
  if (confirmEl.value !== newEl.value) {
    setFieldError(confirmEl, "The passwords don't match.");
    focusFirstError(formEl);
    return;
  }

  const restore = setButtonLoading(submitBtnEl, 'Saving…');
  try {
    await api.post('/auth/reset-password', { token, newPassword: newEl.value }, { silent: true, redirectOn401: false });
    window.location.assign('/login?reset=1');
  } catch (error) {
    restore();
    if (error.errorCode === 'INVALID_RESET_TOKEN') {
      showInvalidLink();
    } else if (!showFieldErrors(formEl, error.fieldErrors)) {
      toast.error("Couldn't reset your password", { description: error.message });
    }
  }
});
