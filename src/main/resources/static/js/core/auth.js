/**
 * auth.js – the logged-in user on the frontend.
 *
 *   const user = await requireUser();   // on every app page, before initLayout()
 *
 * Pages are rendered by the server, which already redirects a browser without a session to the
 * login page and a pending first-login password change to the change-password page. This repeats
 * the check through the API (e.g. the session ends while the page is open) and loads the user.
 */
import { api } from './api.js';

export const LOGIN_PAGE = '/login';
export const CHANGE_PASSWORD_PAGE = '/change-password';
export const HOME_PAGE = '/dashboard';

let cachedUser = null;

/** GET /auth/me (cached for the page). Throws ApiError 401 when not signed in. */
export async function getCurrentUser({ refresh = false, redirectOn401 = true } = {}) {
  if (!cachedUser || refresh) {
    cachedUser = await api.get('/auth/me', { redirectOn401, silent: true });
  }
  return cachedUser;
}

/** Never settles – used while the browser is already navigating away. */
const leavingPage = () => new Promise(() => {});

/**
 * For app pages: returns the signed-in user, or navigates away – to login (no session; api.js
 * already started that) or to the forced password change.
 * allowPasswordChange: true is for the change-password page itself.
 */
export async function requireUser({ allowPasswordChange = false } = {}) {
  let user;
  try {
    user = await getCurrentUser();
  } catch (error) {
    if (error.status === 401) return leavingPage();
    throw error;
  }
  if (user.mustChangePassword && !allowPasswordChange) {
    window.location.replace(`${CHANGE_PASSWORD_PAGE}?redirect=${encodeURIComponent(currentPath())}`);
    return leavingPage();
  }
  return user;
}

/** True if the user holds the permission (UI hint only – the backend checks every call). */
export function can(user, permission) {
  return Boolean(user?.permissions) && Object.hasOwn(user.permissions, permission);
}

export function canAny(user, permissions) {
  return permissions.some((permission) => can(user, permission));
}

/** The user's data scope for a scoped permission: 'SELF' | 'TEAM' | 'DEPARTMENT' | 'BRANCH' | 'ALL' | null. */
export function scopeOf(user, permission) {
  return user?.permissions?.[permission] ?? null;
}

export async function logout() {
  try {
    await api.post('/auth/logout', undefined, { silent: true, redirectOn401: false });
  } finally {
    cachedUser = null;
    window.location.assign(`${LOGIN_PAGE}?signedOut=1`);
  }
}

/** Only same-site paths are allowed as a post-login target (never "//evil.com"). */
export function safeRedirectTarget(fallback = HOME_PAGE) {
  const target = new URLSearchParams(window.location.search).get('redirect');
  const isSafe = target && target.startsWith('/') && !target.startsWith('//') && !target.startsWith('/\\');
  return isSafe ? target : fallback;
}

export function currentPath() {
  return window.location.pathname + window.location.search;
}
