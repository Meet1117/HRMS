/**
 * page.js – the life of the page currently shown inside the app shell.
 *
 * With soft navigation (router.js) the browser never unloads a page: the router swaps
 * <main id="page-content"> and calls the next page's mount(). So anything a page sets up OUTSIDE its
 * own <main> must be undone when the user leaves – listeners on window/document, timers, sockets:
 *
 *   window.addEventListener('resize', fit, { signal: pageSignal() });    // removed automatically
 *   onLeave(() => clearInterval(timer));                                  // runs when the page ends
 *   guardLeave(async () => !isDirty() || (await confirm({ … })).confirmed); // "discard changes?"
 *
 * Elements inside <main> need no clean-up – they are thrown away with it.
 */

let controller = new AbortController();
let guards = [];

/** Aborted when the current page ends – pass it as { signal } to addEventListener. */
export function pageSignal() {
  return controller.signal;
}

/** Runs `fn` once when the current page ends (navigation to another page). */
export function onLeave(fn) {
  controller.signal.addEventListener('abort', () => fn(), { once: true });
}

/**
 * Registers a check that runs before the user leaves the page through the app (sidebar link, Back).
 * Resolve false to stay. (Closing the tab is still covered by the page's own 'beforeunload'.)
 */
export function guardLeave(fn) {
  guards.push(fn);
}

/** Asks every guard of the current page; false = the user wants to stay. */
export async function confirmLeave() {
  for (const guard of guards) {
    // Guards may show a dialog, so they run one after another
    // eslint-disable-next-line no-await-in-loop
    if (!(await guard())) return false;
  }
  return true;
}

/** Ends the current page: aborts its signal (runs onLeave callbacks) and forgets its guards. */
export function endPage() {
  const ending = controller;
  controller = new AbortController();
  guards = [];
  ending.abort();
}
