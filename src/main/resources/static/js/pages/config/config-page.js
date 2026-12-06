/**
 * config-page.js – one Config page (Branches, Departments, … Weekly Offs). Every Config URL renders
 * the same template; <main data-config-page="<key>"> says which master this page shows (pages.js).
 * Users with <master>.manage can add/edit/deactivate; with only <master>.view they see it read-only.
 */
import { can } from '../../core/auth.js';
import { noAccessState } from '../../core/ui.js';
import { createCrudPage } from './crud-page.js';
import { CONFIG_PAGES } from './pages.js';

/** Called by app.js / router.js each time the page is shown. */
export function mount({ user, main }) {
  const config = CONFIG_PAGES[main.dataset.configPage];
  if (config && can(user, `${config.permission}.view`)) {
    const canManage = can(user, `${config.permission}.manage`);
    createCrudPage(main.querySelector('#config-table'), config, { canManage });
    main.querySelector('#config-readonly').hidden = canManage;
  } else {
    main.replaceChildren(noAccessState());
  }
}
