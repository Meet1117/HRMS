/**
 * router.js – soft navigation: an SPA feel on top of the server-rendered pages.
 *
 * A click on a link to another page of the same shell (software ↔ software, Setup ↔ Setup) does not
 * reload the browser. The router fetches the page's HTML (the same Thymeleaf page a reload would
 * get), swaps only <main id="page-content">, updates the URL, title and active menu item, and calls
 * the new page's mount(). Sidebar, header, theme, open toasts and the signed-in user stay as they are.
 *
 * Every page still works on its own: a reload, a bookmark or a link from an email renders it fully.
 * Anything unusual falls back to a normal page load – another shell (Setup ↔ software), sign-in
 * pages, an expired session, an error page, a network problem, or a change of the user's permissions.
 *
 * Opt a link out with data-no-router. Pages clean up through page.js (pageSignal / onLeave / guardLeave).
 */
import { getCurrentUser } from './auth.js';
import { confirmLeave, endPage } from './page.js';
import { closeAllOverlays } from './ui.js';
import { setActiveNav, setPageTitle, closeMobileNav } from './layout.js';

const PREFETCH_TTL_MS = 10_000;     // a hovered page is reused if clicked within 10 s
const PROGRESS_DELAY_MS = 120;      // fast navigations finish before the bar shows
/** Paths that are not app pages (sign-in pages, API, files) – always a normal browser navigation. */
const NOT_APP_PAGE = /^\/(api|login|logout|forgot-password|reset-password|change-password|swagger-ui|v3|actuator|css|js|lib|icons|images|fonts)(\/|$)/;

const prefetched = new Map();       // url → { at, promise of { response, html } }
let navigationId = 0;
let started = false;
let permissionsKey = '';
let currentUrl = window.location.href;   // the page on screen (Back/Forward change location first)

/** Which shell a page belongs to: the Setup area or the software. */
const shellOfPath = (pathname) => (pathname === '/setup' || pathname.startsWith('/setup/') ? 'setup' : 'app');
const shellOfDocument = (doc) => (doc.body.classList.contains('app--setup') ? 'setup' : 'app');
const currentShell = () => shellOfDocument(document);
const reducedMotion = () => window.matchMedia('(prefers-reduced-motion: reduce)').matches;
const keyOf = (user) => Object.keys(user.permissions ?? {}).sort().join(',');

// ------------------------------------------------------------------ mounting

/** Runs the page module named by <main data-page-module> with the signed-in user. */
export async function mountPage(main, user) {
  permissionsKey = keyOf(user);
  const page = await import(main.dataset.pageModule);
  await page.mount({ user, main });
}

// ------------------------------------------------------------------ starting

/** Starts listening to link clicks, hovers and Back/Forward. Call once, after the shell is drawn. */
export function startRouter() {
  if (started) return;
  started = true;
  currentUrl = window.location.href;
  history.replaceState({ ...history.state, soft: true }, '');
  if ('scrollRestoration' in history) history.scrollRestoration = 'manual';

  document.addEventListener('click', (event) => {
    const url = routableUrl(event.target.closest('a'), event);
    if (!url) return;
    event.preventDefault();
    navigate(url);
  });
  document.addEventListener('mouseover', (event) => {
    const url = routableUrl(event.target.closest('a'));
    if (url && url.href !== window.location.href) prefetch(url);
  });
  window.addEventListener('popstate', (event) => {
    navigate(new URL(window.location.href), { push: false, scrollY: event.state?.scrollY ?? 0 });
  });
}

/** The link's URL if the router should handle it, else null (the browser navigates normally). */
function routableUrl(anchor, event = null) {
  if (!anchor || !anchor.hasAttribute('href') || anchor.dataset.noRouter !== undefined) return null;
  if (event && (event.defaultPrevented || event.button !== 0 || event.metaKey || event.ctrlKey
    || event.shiftKey || event.altKey)) return null;
  if ((anchor.target && anchor.target !== '_self') || anchor.hasAttribute('download')) return null;
  const href = anchor.getAttribute('href');
  if (!href || href.startsWith('#')) return null;
  const url = new URL(anchor.href, window.location.href);
  if (url.origin !== window.location.origin || NOT_APP_PAGE.test(url.pathname)) return null;
  if (/\.[a-z0-9]+$/i.test(url.pathname)) return null;                       // a file, not a page
  if (url.pathname === window.location.pathname && url.search === window.location.search && url.hash) return null;
  if (shellOfPath(url.pathname) !== currentShell()) return null;              // Setup ↔ software: full load
  return url;
}

// ------------------------------------------------------------------ navigating

/**
 * Shows the page at `url` without reloading.
 *
 * @param push    add a history entry (false for Back/Forward, which already moved)
 * @param replace replace the current history entry instead (e.g. "Add user" → the new user's page)
 * @param scrollY where to scroll afterwards (Back/Forward restore the old position)
 */
export async function navigate(url, { push = true, replace = false, scrollY = 0 } = {}) {
  url = new URL(url, window.location.href);
  const id = ++navigationId;
  if (!(await confirmLeave())) {
    if (!push) history.pushState({ soft: true }, '', currentUrl);   // stay: undo the Back/Forward
    return;
  }
  if (push && !replace) history.replaceState({ ...history.state, scrollY: window.scrollY }, '');
  progress.start();

  let page;
  try {
    page = await load(url);
  } catch {
    window.location.assign(url);                                   // network trouble: let the browser try
    return;
  }
  if (id !== navigationId) return;                                 // a newer click won
  const finalUrl = new URL(page.response.url || url.href);
  const doc = page.response.ok ? new DOMParser().parseFromString(page.html, 'text/html') : null;
  const newMain = doc?.getElementById('page-content');
  if (!doc || !newMain?.dataset.pageModule || !doc.body.classList.contains('app')
      || shellOfDocument(doc) !== currentShell()) {
    window.location.assign(finalUrl);                              // sign-in page, error, other shell…
    return;
  }

  let user;
  try {
    user = await getCurrentUser({ refresh: true, redirectOn401: false });
  } catch {
    window.location.assign(finalUrl);
    return;
  }
  if (id !== navigationId) return;
  if (user.mustChangePassword || keyOf(user) !== permissionsKey) {
    window.location.assign(finalUrl);                              // menu and header must be rebuilt
    return;
  }
  await addMissingStylesheets(doc);

  endPage();
  closeAllOverlays();
  closeMobileNav();
  if (replace) history.replaceState({ soft: true }, '', finalUrl);
  else if (push) history.pushState({ soft: true }, '', finalUrl);
  currentUrl = finalUrl.href;

  await swap(newMain, doc.title);
  setActiveNav(newMain.dataset.nav);
  window.scrollTo(0, scrollY);
  document.getElementById('page-content').focus({ preventScroll: true });   // keyboard users start here
  progress.done();
  announce(doc.title);

  try {
    await mountPage(document.getElementById('page-content'), user);
  } catch (error) {
    console.error('Page failed to start', error);            // eslint-disable-line no-console
    window.location.assign(finalUrl);
  }
}

/** Replaces the content area – with a short cross-fade where the browser supports View Transitions. */
async function swap(newMain, title) {
  const replace = () => {
    document.getElementById('page-content').replaceWith(document.adoptNode(newMain));
    setPageTitle(title);
  };
  if (!document.startViewTransition || reducedMotion()) {
    replace();
    return;
  }
  const root = document.documentElement;
  root.classList.add('is-navigating');               // names only <main> for this transition (CSS)
  const transition = document.startViewTransition(replace);
  transition.finished.finally(() => root.classList.remove('is-navigating'));
  try {
    await transition.updateCallbackDone;
  } catch {
    replace();                                        // transition skipped – make sure the swap happened
  }
}

/** Page-specific stylesheets (e.g. tables.css) the current document doesn't have yet. */
function addMissingStylesheets(doc) {
  const have = new Set([...document.querySelectorAll('link[rel="stylesheet"]')].map((link) => link.href));
  const loads = [...doc.querySelectorAll('link[rel="stylesheet"]')]
    .filter((link) => !have.has(new URL(link.getAttribute('href'), window.location.href).href))
    .map((link) => new Promise((resolve) => {
      const copy = document.createElement('link');
      copy.rel = 'stylesheet';
      copy.href = link.getAttribute('href');
      copy.addEventListener('load', resolve, { once: true });
      copy.addEventListener('error', resolve, { once: true });
      document.head.append(copy);
    }));
  return Promise.all(loads);
}

// ------------------------------------------------------------------ fetching + prefetch

function fetchPage(url) {
  return fetch(url, { headers: { Accept: 'text/html' }, credentials: 'same-origin' })
    .then(async (response) => ({ response, html: await response.text() }));
}

function prefetch(url) {
  const cached = prefetched.get(url.href);
  if (cached && Date.now() - cached.at < PREFETCH_TTL_MS) return;
  const promise = fetchPage(url);
  promise.catch(() => prefetched.delete(url.href));
  prefetched.set(url.href, { at: Date.now(), promise });
}

function load(url) {
  const cached = prefetched.get(url.href);
  prefetched.delete(url.href);
  return cached && Date.now() - cached.at < PREFETCH_TTL_MS ? cached.promise : fetchPage(url);
}

// ------------------------------------------------------------------ progress bar + announcer

const progress = (() => {
  let bar = null;
  let timer = null;
  return {
    start() {
      clearTimeout(timer);
      timer = setTimeout(() => {
        bar ??= document.body.appendChild(Object.assign(document.createElement('div'), { className: 'app-route-progress' }));
        bar.classList.remove('is-done');
        bar.classList.add('is-loading');
      }, PROGRESS_DELAY_MS);
    },
    done() {
      clearTimeout(timer);
      if (!bar?.classList.contains('is-loading')) return;
      bar.classList.replace('is-loading', 'is-done');
    },
  };
})();

/** Tells screen-reader users that a new page opened (the browser doesn't, without a reload). */
function announce(title) {
  let region = document.getElementById('app-route-announcer');
  if (!region) {
    region = Object.assign(document.createElement('div'), { id: 'app-route-announcer', className: 'visually-hidden' });
    region.setAttribute('aria-live', 'polite');
    document.body.append(region);
  }
  region.textContent = title;
}
