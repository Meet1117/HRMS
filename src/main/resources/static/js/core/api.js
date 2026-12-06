/**
 * api.js – the ONLY way pages talk to the backend (no direct fetch() in pages).
 *
 * Handles: /api/v1 base URL, JSON, session cookie, CSRF token (XSRF-TOKEN cookie → X-XSRF-TOKEN
 * header on POST/PUT/PATCH/DELETE), the standard { success, data, message } envelope,
 * 401 → login redirect (then back), 403 PASSWORD_CHANGE_REQUIRED → change-password page,
 * other 403 → "no permission" toast, network errors and 5xx toasts with trace id.
 *
 *   import { api } from '/js/core/api.js';
 *   const balances = await api.get('/leave/balances/me');          // returns `data`
 *   const { data, page } = await api.getPage('/employees?page=0');   // lists with paging
 *   try { await api.post('/leave/requests', body); } catch (err) { err.fieldErrors … }
 */
import { toast } from './ui.js';

export const API_BASE = '/api/v1';
const LOGIN_PAGE = '/login';
const CSRF_COOKIE = 'XSRF-TOKEN';
const CSRF_HEADER = 'X-XSRF-TOKEN';
const UNSAFE_METHODS = new Set(['POST', 'PUT', 'PATCH', 'DELETE']);

/** Error thrown for every failed call. Mirrors the backend error format. */
export class ApiError extends Error {
  constructor({ status, errorCode, message, fieldErrors = {}, traceId = null }) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.errorCode = errorCode;
    this.fieldErrors = fieldErrors;
    this.traceId = traceId;
  }
}

function readCookie(name) {
  const prefix = `${name}=`;
  const found = document.cookie.split('; ').find((part) => part.startsWith(prefix));
  return found ? decodeURIComponent(found.slice(prefix.length)) : null;
}

const CHANGE_PASSWORD_PAGE = '/change-password';

function currentPathEncoded() {
  return encodeURIComponent(window.location.pathname + window.location.search);
}

/** Session missing or ended → login page, then back to this page. `expired` shows a notice there. */
function redirectToLogin(errorCode) {
  if (window.location.pathname === LOGIN_PAGE) return;
  const reason = errorCode === 'SESSION_EXPIRED' ? '&reason=expired' : '';
  window.location.assign(`${LOGIN_PAGE}?redirect=${currentPathEncoded()}${reason}`);
}

/** First-login (or admin-reset) password change still pending → change-password page. */
function redirectToChangePassword() {
  if (window.location.pathname === CHANGE_PASSWORD_PAGE) return;
  window.location.assign(`${CHANGE_PASSWORD_PAGE}?redirect=${currentPathEncoded()}`);
}

async function parseBody(response) {
  if (response.status === 204) return null;
  const type = response.headers.get('Content-Type') ?? '';
  if (!type.includes('application/json')) return null;
  try {
    return await response.json();
  } catch {
    return null;
  }
}

/**
 * Low-level request. Returns the full envelope. Options:
 *   silent: true        – don't show automatic toasts (caller handles errors)
 *   redirectOn401: false – don't jump to the login page on 401
 */
async function request(method, path, body, { silent = false, redirectOn401 = true, signal } = {}) {
  const headers = { Accept: 'application/json' };
  const isFormData = body instanceof FormData;
  if (body !== undefined && !isFormData) headers['Content-Type'] = 'application/json';
  if (UNSAFE_METHODS.has(method)) {
    const token = readCookie(CSRF_COOKIE);
    if (token) headers[CSRF_HEADER] = token;
  }

  let response;
  try {
    response = await fetch(API_BASE + path, {
      method,
      headers,
      credentials: 'same-origin',
      body: body === undefined ? undefined : (isFormData ? body : JSON.stringify(body)),
      signal,
    });
  } catch (cause) {
    if (cause?.name === 'AbortError') throw cause;
    const error = new ApiError({
      status: 0, errorCode: 'NETWORK_ERROR', message: "Couldn't reach the server. Check your connection and try again.",
    });
    if (!silent) toast.error('Network error', { description: error.message });
    throw error;
  }

  const payload = await parseBody(response);
  if (response.ok) return payload ?? { success: true, data: null };

  const error = new ApiError({
    status: response.status,
    errorCode: payload?.errorCode ?? 'HTTP_' + response.status,
    message: payload?.message ?? 'Something went wrong. Please try again.',
    fieldErrors: payload?.fieldErrors ?? {},
    traceId: payload?.traceId ?? response.headers.get('X-Trace-Id'),
  });

  if (response.status === 401 && redirectOn401) {
    redirectToLogin(error.errorCode);
  } else if (error.errorCode === 'PASSWORD_CHANGE_REQUIRED') {
    redirectToChangePassword();
  } else if (!silent && response.status === 403) {
    toast.error("You don't have permission", { description: error.message });
  } else if (!silent && response.status >= 500) {
    toast.error('Something went wrong on our side', {
      description: error.traceId ? `Trace ID: ${error.traceId}` : error.message,
    });
  }
  throw error;
}

const data = async (promise) => (await promise).data;

export const api = {
  request,
  get: (path, opts) => data(request('GET', path, undefined, opts)),
  post: (path, body, opts) => data(request('POST', path, body, opts)),
  put: (path, body, opts) => data(request('PUT', path, body, opts)),
  patch: (path, body, opts) => data(request('PATCH', path, body, opts)),
  delete: (path, opts) => data(request('DELETE', path, undefined, opts)),
  /** For paginated lists: returns { data, page }. */
  /**
   * Downloads a file (e.g. an Excel export) through the browser's normal "save" flow. Errors come back
   * as ApiError like every other call.
   */
  download: async (path, fallbackName = 'download') => {
    let response;
    try {
      response = await fetch(API_BASE + path, { credentials: 'same-origin', headers: { Accept: '*/*' } });
    } catch (cause) {
      throw new ApiError({ status: 0, errorCode: 'NETWORK_ERROR', message: "Couldn't reach the server." });
    }
    if (!response.ok) {
      const payload = await parseBody(response);
      if (response.status === 401) redirectToLogin(payload?.errorCode);
      throw new ApiError({
        status: response.status,
        errorCode: payload?.errorCode ?? 'HTTP_' + response.status,
        message: payload?.message ?? 'The file couldn\'t be downloaded.',
        traceId: payload?.traceId ?? response.headers.get('X-Trace-Id'),
      });
    }
    const blob = await response.blob();
    const disposition = response.headers.get('Content-Disposition') ?? '';
    const name = /filename\*?=(?:UTF-8'')?"?([^";]+)"?/i.exec(disposition)?.[1] ?? fallbackName;
    const url = URL.createObjectURL(blob);
    const link = Object.assign(document.createElement('a'), { href: url, download: decodeURIComponent(name) });
    document.body.append(link);
    link.click();
    link.remove();
    setTimeout(() => URL.revokeObjectURL(url), 10_000);
  },
  getPage: async (path, opts) => {
    const envelope = await request('GET', path, undefined, opts);
    return { data: envelope.data ?? [], page: envelope.page ?? null };
  },
};
