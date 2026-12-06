/**
 * forgot-password.js – asks for a reset link. The answer is the same whether or not the account
 * exists (the server never reveals that).
 */
import { api } from '../../core/api.js';
import { toast, setButtonLoading } from '../../core/ui.js';
import { bindRequiredValidation, showFieldErrors, validateRequired } from '../../core/form.js';

const formEl = document.getElementById('forgot-form');
const submitBtnEl = document.getElementById('forgot-submit');
const sentEl = document.getElementById('forgot-sent');

bindRequiredValidation(formEl);

formEl.addEventListener('submit', async (event) => {
  event.preventDefault();
  if (!validateRequired(formEl)) return;

  const restore = setButtonLoading(submitBtnEl, 'Sending…');
  try {
    const { message } = await api.request('POST', '/auth/forgot-password',
      { username: formEl.elements.namedItem('username').value.trim() }, { silent: true, redirectOn401: false });
    document.getElementById('forgot-sent-text').textContent = message;
    formEl.hidden = true;
    sentEl.hidden = false;
  } catch (error) {
    restore();
    if (!showFieldErrors(formEl, error.fieldErrors)) {
      toast.error("Couldn't send the reset link", { description: error.message });
    }
  }
});
