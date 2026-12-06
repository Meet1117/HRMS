/**
 * ui.js – shared UI components: toast, confirm, skeleton, badge (+ icon, avatar, emptyState,
 * countUp, button loading). Every page uses these – never alert()/confirm() or custom popups.
 *
 * XSS rule: all text goes in through textContent / createElement. No innerHTML here.
 */
import { initials } from './format.js';

const SPRITE = '/icons/tabler-sprite.svg';
const SVG_NS = 'http://www.w3.org/2000/svg';
const reducedMotion = () => window.matchMedia('(prefers-reduced-motion: reduce)').matches;

// ------------------------------------------------------------------ small DOM helpers

/** Creates an element: el('p', { className: 'x', text: 'Hi' }, child1, child2). */
export function el(tag, { className, text, attrs } = {}, ...children) {
  const node = document.createElement(tag);
  if (className) node.className = className;
  if (text !== undefined && text !== null) node.textContent = String(text);
  if (attrs) {
    for (const [name, value] of Object.entries(attrs)) {
      if (value !== undefined && value !== null && value !== false) node.setAttribute(name, value === true ? '' : value);
    }
  }
  node.append(...children.filter(Boolean));
  return node;
}

/** Tabler icon from the sprite: icon('bell', 'app-icon--md'). Decorative (aria-hidden). */
export function icon(name, extraClass = '') {
  const svg = document.createElementNS(SVG_NS, 'svg');
  svg.setAttribute('class', `app-icon ${extraClass}`.trim());
  svg.setAttribute('aria-hidden', 'true');
  svg.setAttribute('focusable', 'false');
  const use = document.createElementNS(SVG_NS, 'use');
  use.setAttribute('href', `${SPRITE}#${name}`);
  svg.append(use);
  return svg;
}

// ------------------------------------------------------------------ toast (§13, §24.4)

const TOAST_ICONS = { success: 'circle-check', error: 'circle-x', warning: 'alert-triangle', info: 'info-circle' };
const TOAST_DURATION = { success: 4000, info: 4000, warning: 6000, error: 0 }; // 0 = stays until closed
const TOAST_RESUME_MS = 2000;
const MAX_TOASTS = 3;

function toastStack() {
  let stack = document.getElementById('toast-stack');
  if (!stack) {
    stack = el('div', { className: 'app-toast-stack', attrs: { id: 'toast-stack', 'aria-live': 'polite' } });
    document.body.append(stack);
  }
  return stack;
}

function showToast(type, title, { description, action, duration } = {}) {
  const ms = duration ?? TOAST_DURATION[type];
  const closeBtn = el('button', {
    className: 'app-icon-btn app-icon-btn--sm app-toast__close',
    attrs: { type: 'button', 'aria-label': 'Close notification' },
  }, icon('x'));
  const body = el('div', { className: 'app-toast__body' },
    el('p', { className: 'app-toast__title', text: title }),
    el('p', { className: 'app-toast__desc', text: description ?? '' }));
  if (action) {
    body.append(el('a', { className: 'app-toast__action', text: action.label, attrs: { href: action.href } }));
  }
  const toastEl = el('div', {
    className: `app-toast app-toast--${type}`,
    attrs: { role: type === 'error' ? 'alert' : 'status' },
  }, icon(TOAST_ICONS[type], 'app-toast__icon'), body, closeBtn);

  let timer = null;
  const close = () => {
    clearTimeout(timer);
    if (toastEl.classList.contains('is-leaving')) return;
    toastEl.classList.add('is-leaving');
    toastEl.addEventListener('animationend', () => toastEl.remove(), { once: true });
    if (reducedMotion()) toastEl.remove();
  };
  closeBtn.addEventListener('click', close);

  if (ms > 0) {
    const progress = el('div', { className: 'app-toast__progress' });
    progress.style.setProperty('--toast-duration', `${ms}ms`);
    toastEl.append(progress);
    timer = setTimeout(close, ms);
    toastEl.addEventListener('mouseenter', () => clearTimeout(timer));
    toastEl.addEventListener('mouseleave', () => { timer = setTimeout(close, TOAST_RESUME_MS); });
  }

  const stack = toastStack();
  stack.prepend(toastEl);
  while (stack.children.length > MAX_TOASTS) stack.lastElementChild.remove();
  return { close };
}

export const toast = {
  success: (title, opts) => showToast('success', title, opts),
  error: (title, opts) => showToast('error', title, opts),
  warning: (title, opts) => showToast('warning', title, opts),
  info: (title, opts) => showToast('info', title, opts),
};

// ------------------------------------------------------------------ dialogs (§15.3, §15.4)

const FOCUSABLE = 'a[href], button:not(:disabled), textarea:not(:disabled), input:not(:disabled), select:not(:disabled)';

/**
 * Shows `dialog` on a dimmed backdrop. Esc and a click on the backdrop call onDismiss; Tab stays
 * inside the dialog; focus returns to the trigger when closed (§21). Returns close().
 */
/** Close functions of the dialogs / drawers now open (closed by the router when the page changes). */
const openOverlays = new Set();

/** Closes every open dialog and drawer at once – used when another page is shown. */
export function closeAllOverlays() {
  [...openOverlays].forEach((close) => close());
}

function openDialog(dialog, { onDismiss, initialFocus = null, backdropClass = 'app-dialog-backdrop' }) {
  const previousFocus = document.activeElement;
  const backdrop = el('div', { className: backdropClass }, dialog);

  const onKey = (event) => {
    if (event.key === 'Escape') {
      event.preventDefault();
      onDismiss();
    } else if (event.key === 'Tab') {
      const focusable = [...dialog.querySelectorAll(FOCUSABLE)];
      if (focusable.length === 0) return;
      const first = focusable[0];
      const last = focusable[focusable.length - 1];
      if (event.shiftKey && document.activeElement === first) { event.preventDefault(); last.focus(); }
      else if (!event.shiftKey && document.activeElement === last) { event.preventDefault(); first.focus(); }
    }
  };
  backdrop.addEventListener('mousedown', (event) => { if (event.target === backdrop) onDismiss(); });
  document.addEventListener('keydown', onKey, true);
  document.body.append(backdrop);
  (initialFocus ?? dialog.querySelector(FOCUSABLE))?.focus();

  const close = function closeOverlay() {
    if (!openOverlays.delete(close)) return;        // already closed
    document.removeEventListener('keydown', onKey, true);
    backdrop.classList.add('is-leaving');
    const remove = () => backdrop.remove();
    backdrop.addEventListener('animationend', remove, { once: true });
    if (reducedMotion()) remove();
    previousFocus?.focus?.();
  };
  openOverlays.add(close);
  return close;
}

const VARIANT_ICON = { danger: 'alert-triangle', warning: 'alert-triangle', primary: 'help' };
const VARIANT_BUTTON = { danger: 'btn-danger', warning: 'btn-primary', primary: 'btn-primary' };
let dialogCounter = 0;

/**
 * Promise-based confirm dialog.
 *   const { confirmed, reason } = await confirm({ title, message, confirmText, variant: 'danger', withReason: true });
 * requireText: 'LOCK' makes the user type a word first (very destructive actions).
 */
export function confirm({
  title, message = '', confirmText = 'Confirm', cancelText = 'Cancel',
  variant = 'primary', withReason = false, reasonLabel = 'Reason (optional)', requireText = null,
} = {}) {
  return new Promise((resolve) => {
    dialogCounter += 1;
    const titleId = `dialog-title-${dialogCounter}`;

    const confirmBtn = el('button', {
      className: `btn ${VARIANT_BUTTON[variant] ?? 'btn-primary'}`, text: confirmText, attrs: { type: 'button' },
    });
    const cancelBtn = el('button', { className: 'btn btn-secondary', text: cancelText, attrs: { type: 'button' } });

    const extra = el('div', { className: 'app-dialog__extra' });
    let reasonEl = null;
    let typedEl = null;
    if (withReason) {
      reasonEl = el('textarea', { className: 'form-control', attrs: { id: `${titleId}-reason`, maxlength: '500', rows: '3' } });
      extra.append(el('label', { className: 'form-label', text: reasonLabel, attrs: { for: reasonEl.id } }), reasonEl);
    }
    if (requireText) {
      typedEl = el('input', { className: 'form-control', attrs: { id: `${titleId}-type`, autocomplete: 'off' } });
      extra.append(
        el('label', { className: 'form-label mt-3', attrs: { for: typedEl.id } },
          document.createTextNode('Type '), el('strong', { text: requireText }), document.createTextNode(' to confirm')),
        typedEl);
      confirmBtn.disabled = true;
      typedEl.addEventListener('input', () => { confirmBtn.disabled = typedEl.value.trim() !== requireText; });
    }

    const dialog = el('div', {
      className: `app-dialog app-dialog--${variant}`,
      attrs: { role: 'alertdialog', 'aria-modal': 'true', 'aria-labelledby': titleId },
    },
    el('div', { className: 'app-dialog__head' },
      el('span', { className: 'app-dialog__icon' }, icon(VARIANT_ICON[variant] ?? 'help')),
      el('div', {},
        el('h2', { className: 'app-dialog__title', text: title, attrs: { id: titleId } }),
        el('p', { className: 'app-dialog__message', text: message }))),
    (withReason || requireText) ? extra : null,
    el('div', { className: 'app-dialog__footer' }, cancelBtn, confirmBtn));

    let done = false;
    const finish = (confirmed) => {
      if (done) return;
      done = true;
      close();
      resolve({ confirmed, reason: reasonEl ? reasonEl.value.trim() : '' });
    };
    const close = openDialog(dialog, { onDismiss: () => finish(false), initialFocus: reasonEl ?? typedEl ?? cancelBtn });
    cancelBtn.addEventListener('click', () => finish(false));
    confirmBtn.addEventListener('click', () => finish(true));
  });
}

/**
 * Generic modal (§15.3): title + ✕, your body node, optional footer nodes (actions on the right).
 *   const dialog = modal({ title: 'Change password', body: formEl, footer: [cancelBtn, saveBtn] });
 *   dialog.close();    // close now
 *   dialog.dismiss();  // close like Esc / ✕ / backdrop: asks beforeClose() first
 * beforeClose() may return false (e.g. "discard changes?") to keep it open.
 */
export function modal({ title, body, footer = [], size = 'md', beforeClose = () => true, onClose = () => {} }) {
  dialogCounter += 1;
  const titleId = `modal-title-${dialogCounter}`;
  const closeBtn = el('button', {
    className: 'app-icon-btn app-icon-btn--sm', attrs: { type: 'button', 'aria-label': 'Close' },
  }, icon('x'));
  const dialog = el('div', {
    className: `app-dialog app-dialog--modal app-dialog--${size}`,
    attrs: { role: 'dialog', 'aria-modal': 'true', 'aria-labelledby': titleId },
  },
  el('div', { className: 'app-dialog__header' }, el('h2', { className: 'app-dialog__title', text: title, attrs: { id: titleId } }), closeBtn),
  el('div', { className: 'app-dialog__body' }, body),
  footer.length ? el('div', { className: 'app-dialog__footer' }, ...footer) : null);

  let closed = false;
  const close = () => {
    if (closed) return;
    closed = true;
    closeDialog();
    onClose();
  };
  const dismiss = () => { if (beforeClose() !== false) close(); };
  const closeDialog = openDialog(dialog, { onDismiss: dismiss, initialFocus: body.querySelector(FOCUSABLE) });
  closeBtn.addEventListener('click', dismiss);
  return { close, dismiss, element: dialog };
}

/**
 * Right-side drawer (§15.2) for quick views and short forms, keeping the page in view.
 *   const drawer = ui.drawer({ title: 'Add branch', body: formEl, footer: [cancelBtn, saveBtn] });
 * Same contract as modal(): close(), dismiss() (asks beforeClose first), element.
 * size: 'md' = 480 px form, 'lg' = 640 px details; full width on phones.
 */
export function drawer({ title, subtitle = '', body, footer = [], size = 'md', beforeClose = () => true, onClose = () => {} }) {
  dialogCounter += 1;
  const titleId = `drawer-title-${dialogCounter}`;
  const closeBtn = el('button', {
    className: 'app-icon-btn app-icon-btn--sm', attrs: { type: 'button', 'aria-label': 'Close' },
  }, icon('x'));
  const panel = el('div', {
    className: `app-drawer${size === 'lg' ? ' app-drawer--lg' : ''}`,
    attrs: { role: 'dialog', 'aria-modal': 'true', 'aria-labelledby': titleId },
  },
  el('div', { className: 'app-drawer__header' },
    el('div', {},
      el('h2', { className: 'app-dialog__title', text: title, attrs: { id: titleId } }),
      subtitle ? el('p', { className: 'app-card__subtitle', text: subtitle }) : null),
    closeBtn),
  el('div', { className: 'app-drawer__body' }, body),
  footer.length ? el('div', { className: 'app-drawer__footer' }, ...footer) : null);

  let closed = false;
  const close = () => {
    if (closed) return;
    closed = true;
    closeDrawer();
    onClose();
  };
  const dismiss = () => { if (beforeClose() !== false) close(); };
  const closeDrawer = openDialog(panel, {
    onDismiss: dismiss, initialFocus: body.querySelector(FOCUSABLE), backdropClass: 'app-drawer-backdrop',
  });
  closeBtn.addEventListener('click', dismiss);
  return { close, dismiss, element: panel };
}

// ------------------------------------------------------------------ skeleton (§17.1)

const SKELETON_DELAY_MS = 300;

/**
 * Shows a shimmer placeholder in `container` – only if loading takes longer than 300 ms
 * (avoids flicker). Returns { clear() } to call when the real content is ready.
 *   const loading = skeleton(cardBody, { lines: 3, avatar: true });
 *   ... await data ...; loading.clear(); render(data);
 */
export function skeleton(container, { lines = 3, title = true, avatar = false, delay = SKELETON_DELAY_MS } = {}) {
  const block = el('div', { className: 'app-skeleton', attrs: { 'aria-hidden': 'true' } });
  if (title) block.append(el('div', { className: 'skeleton app-skeleton__title' }));
  for (let i = 0; i < lines; i += 1) block.append(el('div', { className: 'skeleton app-skeleton__line' }));
  const node = avatar
    ? el('div', { className: 'app-skeleton__row' }, el('div', { className: 'skeleton app-skeleton__avatar' }), block)
    : block;

  container.setAttribute('aria-busy', 'true');
  const timer = setTimeout(() => container.replaceChildren(node), delay);
  return {
    clear() {
      clearTimeout(timer);
      node.remove();
      container.removeAttribute('aria-busy');
    },
  };
}

// ------------------------------------------------------------------ badge (§10.3)

/** One mapping for the whole app → the same status always gets the same color and label. */
const STATUS = {
  PRESENT: ['success', 'Present'],
  ABSENT: ['danger', 'Absent'],
  ON_LEAVE: ['info', 'On Leave'],
  HALF_DAY: ['warning', 'Half Day'],
  LATE: ['late', 'Late'],
  HOLIDAY: ['holiday', 'Holiday'],
  WEEKLY_OFF: ['neutral', 'Week Off'],
  WFH: ['wfh', 'WFH'],
  PENDING: ['warning', 'Pending'],
  APPROVED: ['success', 'Approved'],
  REJECTED: ['danger', 'Rejected'],
  CANCELLED: ['neutral', 'Cancelled'],
  DRAFT: ['neutral', 'Draft'],
  ACTIVE: ['success', 'Active'],
  INACTIVE: ['neutral', 'Inactive'],
  LOCKED: ['danger', 'Locked'],
  INVITED: ['info', 'Invite pending'],
  SUCCESS: ['success', 'Signed in'],
  WRONG_PASSWORD: ['danger', 'Wrong password'],
  UNKNOWN_ACCOUNT: ['warning', 'Unknown account'],
  PROBATION: ['info', 'Probation'],
  NOTICE: ['warning', 'Notice'],
  NOTICE_PERIOD: ['warning', 'Notice period'],
  EXITED: ['neutral', 'Exited'],
  NIGHT: ['holiday', 'Night'],
};

/** badge('APPROVED') → <span class="app-badge app-badge--success">Approved</span>. */
export function badge(status, label) {
  const [variant, defaultLabel] = STATUS[status] ?? ['neutral', String(status ?? '—')];
  return el('span', { className: `app-badge app-badge--${variant}`, text: label ?? defaultLabel });
}

export const BADGE_STATUSES = Object.keys(STATUS);

// ------------------------------------------------------------------ avatar (§10.6)

const AVATAR_COLORS = 7;

/** Initials avatar with a soft color that stays the same for the same person. */
export function avatar(name, size = 'sm', photoUrl = null) {
  let hash = 0;
  for (const ch of String(name ?? '')) hash = (hash * 31 + ch.charCodeAt(0)) >>> 0;
  const node = el('span', {
    className: `app-avatar app-avatar--${size} app-avatar--c${hash % AVATAR_COLORS}`,
    attrs: { 'aria-hidden': 'true' },
  });
  if (photoUrl) {
    node.append(el('img', { attrs: { src: photoUrl, alt: '' } }));
  } else {
    node.textContent = initials(name);
  }
  return node;
}

// ------------------------------------------------------------------ empty state (§17.2)

export function emptyState({ iconName = 'info-circle', title, text = '', action = null }) {
  const node = el('div', { className: 'app-empty' },
    el('span', { className: 'app-empty__icon' }, icon(iconName, 'app-icon--xl')),
    el('p', { className: 'app-empty__title', text: title }),
    text ? el('p', { className: 'app-empty__text', text }) : null);
  if (action) {
    const btn = el('a', { className: 'btn btn-primary app-empty__action', attrs: { href: action.href ?? '#' } });
    if (action.icon) btn.append(icon(action.icon));
    btn.append(document.createTextNode(action.label));
    if (action.onClick) btn.addEventListener('click', (event) => { event.preventDefault(); action.onClick(); });
    node.append(btn);
  }
  return node;
}

/** Full content-area state for a page the user may not open (§17.3: 403). */
export function noAccessState() {
  return emptyState({
    iconName: 'lock',
    title: "You don't have access to this page",
    text: 'Ask your HR team or system administrator if you need it.',
    action: { label: 'Go to Dashboard', href: '/dashboard' },
  });
}

// ------------------------------------------------------------------ count-up (§16.2)

/** Animates the number in `node` from 0 to `target` (600 ms, ease-out). */
export function countUp(node, target, { duration = 600, format = (n) => n.toLocaleString('en-IN') } = {}) {
  const end = Number(target);
  if (!Number.isFinite(end) || reducedMotion()) {
    node.textContent = format(end);
    return;
  }
  const start = performance.now();
  const step = (now) => {
    const t = Math.min(1, (now - start) / duration);
    const eased = 1 - (1 - t) ** 3;
    node.textContent = format(Math.round(end * eased));
    if (t < 1) requestAnimationFrame(step);
  };
  requestAnimationFrame(step);
}

// ------------------------------------------------------------------ button loading (§10.1)

/**
 * Locks the button width, disables it and swaps the label for a spinner + text while saving.
 * Returns a function that restores the button.
 */
export function setButtonLoading(button, loadingText = 'Saving…') {
  const originalChildren = [...button.childNodes];
  button.style.minWidth = `${button.offsetWidth}px`;
  button.disabled = true;
  button.classList.add('is-loading');
  button.setAttribute('aria-busy', 'true');
  button.replaceChildren(icon('loader-2'), document.createTextNode(loadingText));
  return () => {
    button.replaceChildren(...originalChildren);
    button.disabled = false;
    button.classList.remove('is-loading');
    button.removeAttribute('aria-busy');
    button.style.minWidth = '';
  };
}

/** Convenience namespace: ui.toast.success(...), ui.confirm(...), ui.badge(...). */
export const ui = {
  toast, confirm, modal, drawer, skeleton, badge, avatar, emptyState, noAccessState, countUp, icon, el, setButtonLoading,
};
