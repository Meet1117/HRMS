/**
 * app.js – starts every page of the app shell (the software and the Setup area). Templates load only
 * this script; the page's own module is named on its content area:
 *
 *   <main id="page-content" data-page-module="/js/pages/…/x.js" data-nav="sidebar-item-id">
 *
 * It checks the session, draws the shell (sidebar + header) once, mounts the page and starts the
 * router, which then swaps pages without reloading (router.js). Sign-in pages don't use it.
 */
import { requireUser } from './auth.js';
import { initLayout, initSetupLayout } from './layout.js';
import { mountPage, startRouter } from './router.js';

const main = document.getElementById('page-content');
const user = await requireUser();

const initShell = document.body.classList.contains('app--setup') ? initSetupLayout : initLayout;
initShell({ active: main.dataset.nav, user });
startRouter();
await mountPage(main, user);
