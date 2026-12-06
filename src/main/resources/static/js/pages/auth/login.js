/**
 * login.js – Sign in (POST /api/v1/auth/login).
 * Success → back to the page that sent the user here (?redirect=), or the forced
 * change-password page on first login. Errors: generic "invalid" message, or the lock message.
 */
import { api } from '../../core/api.js';
import { toast, setButtonLoading } from '../../core/ui.js';
import {
  bindPasswordToggles, bindRequiredValidation, clearFieldErrors, shake, showFieldErrors, validateRequired,
} from '../../core/form.js';
import { getCurrentUser, safeRedirectTarget, CHANGE_PASSWORD_PAGE } from '../../core/auth.js';

/** Messages for ?reason= / ?signedOut= / ?reset= set by other pages. */
const NOTICES = {
  expired: 'Your session has ended. Please sign in again.',
  signedOut: "You've been signed out.",
  reset: 'Your password has been reset. Sign in with your new password.',
};

const formEl = document.getElementById('login-form');
const cardEl = document.getElementById('login-card');
const submitBtnEl = document.getElementById('login-submit');
const usernameEl = document.getElementById('login-username');
const passwordEl = document.getElementById('login-password');
const errorEl = document.getElementById('login-error');
const noticeEl = document.getElementById('login-notice');

function goAfterLogin(user) {
  const target = safeRedirectTarget();
  if (user.mustChangePassword) {
    window.location.assign(`${CHANGE_PASSWORD_PAGE}?redirect=${encodeURIComponent(target)}`);
  } else {
    window.location.assign(target);
  }
}

function showNotice() {
  const params = new URLSearchParams(window.location.search);
  const key = params.get('reason') === 'expired' ? 'expired'
    : params.has('signedOut') ? 'signedOut'
      : params.has('reset') ? 'reset' : null;
  if (key) {
    document.getElementById('login-notice-text').textContent = NOTICES[key];
    noticeEl.hidden = false;
  }
}

function showError(message) {
  document.getElementById('login-error-text').textContent = message;
  errorEl.hidden = false;
  noticeEl.hidden = true;
}

/** Already signed in (e.g. opened /login in a new tab)? Skip the form. */
async function redirectIfSignedIn() {
  try {
    goAfterLogin(await getCurrentUser({ redirectOn401: false }));
  } catch {
    // 401 – not signed in: stay on this page (expected)
  }
}

bindRequiredValidation(formEl);
bindPasswordToggles(formEl);
showNotice();
redirectIfSignedIn();

[usernameEl, passwordEl].forEach((input) => input.addEventListener('input', () => { errorEl.hidden = true; }));

formEl.addEventListener('submit', async (event) => {
  event.preventDefault();
  errorEl.hidden = true;
  clearFieldErrors(formEl);
  if (!validateRequired(formEl)) {
    shake(cardEl);
    return;
  }

  const restore = setButtonLoading(submitBtnEl, 'Signing in…');
  try {
    const user = await api.post('/auth/login',
      { username: usernameEl.value.trim(), password: passwordEl.value },
      { silent: true, redirectOn401: false });
    goAfterLogin(user);
  } catch (error) {
    restore();
    if (error.errorCode === 'INVALID_CREDENTIALS' || error.errorCode === 'ACCOUNT_LOCKED') {
      showError(error.message);
      passwordEl.value = '';
      passwordEl.focus();
      shake(cardEl);
    } else if (!showFieldErrors(formEl, error.fieldErrors)) {
      toast.error("Couldn't sign in", { description: error.message });
    }
  }
});
