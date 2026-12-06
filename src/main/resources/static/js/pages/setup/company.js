/**
 * company.js – Setup → Company: the company profile form. Only accounts whose Setup role grants
 * Setup (setup.access) may open it; the API refuses everyone else.
 */
import { can } from '../../core/auth.js';
import { noAccessState } from '../../core/ui.js';
import { createCompanyForm } from './company-form.js';

/** Called by app.js / router.js each time the page is shown. */
export function mount({ user, main }) {
  if (can(user, 'setup.access')) {
    createCompanyForm(main.querySelector('#company-panel'), { canManage: true });
  } else {
    main.replaceChildren(noAccessState());
  }
}
