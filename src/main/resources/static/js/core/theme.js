/**
 * theme.js – Light / Dark mode switch (§20).
 *
 * The choice is a UI preference kept in localStorage (no personal data). theme-init.js applies
 * it in <head> before the first paint; this module wires every <button data-theme-toggle>
 * (header on app pages, brand row on sign-in pages) and keeps open tabs in sync.
 *
 * Switch animation: the new theme is revealed in a circle growing from the clicked button,
 * using the View Transitions API – the technique of Magic UI's "Animated Theme Toggler",
 * ported to vanilla JS. Browsers without View Transitions, or with reduced motion, switch instantly.
 *
 *   import { createThemeToggle } from './theme.js';
 *   header.append(createThemeToggle());
 */
import { el, icon } from './ui.js';

const STORAGE_KEY = 'hrms.theme';
const root = document.documentElement;

export function currentTheme() {
  return root.dataset.theme === 'dark' ? 'dark' : 'light';
}

function syncButton(button) {
  const dark = currentTheme() === 'dark';
  button.setAttribute('aria-pressed', String(dark));
  button.title = dark ? 'Switch to light mode' : 'Switch to dark mode';
}

function applyTheme(theme) {
  root.dataset.theme = theme;
  root.dataset.bsTheme = theme;
  document.querySelectorAll('[data-theme-toggle]').forEach(syncButton);
}

function saveTheme(theme) {
  try {
    window.localStorage.setItem(STORAGE_KEY, theme);
  } catch (ignored) {
    // Storage blocked – the theme still applies to this page, it just isn't remembered.
  }
}

function cssToken(name, fallback) {
  return getComputedStyle(root).getPropertyValue(name).trim() || fallback;
}

/** Switches light ↔ dark. `origin` = the clicked element the reveal circle grows from. */
export async function toggleTheme(origin) {
  const next = currentTheme() === 'dark' ? 'light' : 'dark';
  saveTheme(next);

  const reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  if (!document.startViewTransition || reduceMotion || !origin) {
    applyTheme(next);
    return;
  }

  const transition = document.startViewTransition(() => applyTheme(next));
  try {
    await transition.ready;
  } catch (skipped) {
    return; // transition was skipped (e.g. tab hidden) – the theme is already applied
  }

  const { top, left, width, height } = origin.getBoundingClientRect();
  const x = left + width / 2;
  const y = top + height / 2;
  const radius = Math.hypot(Math.max(x, window.innerWidth - x), Math.max(y, window.innerHeight - y));
  root.animate(
    { clipPath: [`circle(0px at ${x}px ${y}px)`, `circle(${radius}px at ${x}px ${y}px)`] },
    {
      duration: parseFloat(cssToken('--duration-slow', '300')),
      easing: cssToken('--ease-in-out', 'ease-in-out'),
      pseudoElement: '::view-transition-new(root)',
    },
  );
}

/** The header button: moon in light mode, sun in dark mode (CSS shows the right one). */
export function createThemeToggle() {
  const button = el('button', {
    className: 'app-icon-btn app-theme-toggle',
    attrs: { type: 'button', 'aria-label': 'Dark mode', 'data-theme-toggle': true },
  }, icon('moon', 'app-theme-toggle__moon'), icon('sun', 'app-theme-toggle__sun'));
  syncButton(button);
  return button;
}

// One delegated listener serves every toggle, including the static ones on sign-in pages.
document.addEventListener('click', (event) => {
  const button = event.target.closest('[data-theme-toggle]');
  if (button) toggleTheme(button);
});

// Another tab switched theme → follow it.
window.addEventListener('storage', (event) => {
  if (event.key === STORAGE_KEY) applyTheme(event.newValue === 'dark' ? 'dark' : 'light');
});

document.querySelectorAll('[data-theme-toggle]').forEach(syncButton);
