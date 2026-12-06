/**
 * change-password.js – the full-page password change, used when the user MUST change it
 * (first login or after an admin reset). The API refuses everything else until this is done.
 * Voluntary changes use the modal from the user menu instead.
 */
import { requireUser, logout, safeRedirectTarget } from '../../core/auth.js';
import { bindChangePasswordForm } from '../../components/change-password-form.js';

const user = await requireUser({ allowPasswordChange: true });   // no session → login, then back here
if (user.mustChangePassword) {
  document.getElementById('change-subtitle').textContent =
    `Hi ${user.displayName}, for your security please choose a new password before you continue.`;
}

bindChangePasswordForm(document.getElementById('change-form'), {
  submitButton: document.getElementById('change-submit'),
  onSuccess: () => window.location.assign(safeRedirectTarget()),
});

document.getElementById('change-signout').addEventListener('click', () => logout());
