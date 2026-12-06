/*
 * theme-init.js – applies the saved light/dark theme BEFORE the page paints (no white flash).
 * Classic (non-module) script loaded in <head> by fragments/layout :: head. Keep it tiny.
 * The toggle button and the switch animation live in js/core/theme.js.
 */
(function () {
  var theme = 'light'; // §20: light is the default
  try {
    if (window.localStorage.getItem('hrms.theme') === 'dark') theme = 'dark';
  } catch (ignored) {
    // Storage blocked (private mode / policy) – fall back to the default theme.
  }
  document.documentElement.setAttribute('data-theme', theme);
  document.documentElement.setAttribute('data-bs-theme', theme);
}());
