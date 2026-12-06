/**
 * dashboard.js – Step 0 dashboard: greeting, sample stat cards and live demos of the shared
 * UI components (toast, confirm, badge, skeleton, empty state, formats, api.js error handling).
 */
import { api } from '../../core/api.js';
import { el, toast, confirm, badge, BADGE_STATUSES, skeleton, emptyState, countUp } from '../../core/ui.js';
import {
  greeting, formatLongDate, formatDate, formatDateTime, formatTime, formatMoney, formatNumber,
  formatDuration, formatRelative,
} from '../../core/format.js';

const SAMPLE_BALANCE = [
  { code: 'CL', name: 'Casual Leave', used: 4, total: 12 },
  { code: 'SL', name: 'Sick Leave', used: 4, total: 10 },
  { code: 'EL', name: 'Earned Leave', used: 10, total: 15 },
];
const FAKE_LOAD_MS = 1200;

/** Called by app.js / router.js each time the page is shown. */
export function mount({ user }) {
  // ---------------------------------------------------------------- greeting + stats

  document.getElementById('greeting').textContent = `${greeting()}, ${user.displayName.split(' ')[0]} ☀`;
  document.getElementById('today-date').textContent = formatLongDate();
  document.querySelectorAll('[data-count-up]').forEach((node) => countUp(node, node.dataset.countUp));

  // ---------------------------------------------------------------- toasts

  const TOAST_DEMOS = {
    success: () => toast.success('Leave request submitted', {
      description: 'Neha Verma will review it soon.', action: { label: 'View request', href: '#' },
    }),
    error: () => toast.error("Couldn't save changes", { description: 'Attendance for March is locked.' }),
    warning: () => toast.warning('Your password expires in 3 days', { description: 'Change it from your profile.' }),
    info: () => toast.info('Holiday on Friday', { description: 'Good Friday · 03-Apr-2026' }),
  };
  document.querySelectorAll('[data-toast]').forEach((button) => {
    button.addEventListener('click', () => TOAST_DEMOS[button.dataset.toast]());
  });

  // ---------------------------------------------------------------- confirm dialogs

  const CONFIRM_DEMOS = {
    reject: async () => {
      const { confirmed, reason } = await confirm({
        title: 'Reject this leave request?',
        message: 'Rahul will be notified. You can add a reason below.',
        confirmText: 'Reject Leave', variant: 'danger', withReason: true,
      });
      if (confirmed) toast.success('Leave rejected', { description: reason ? `Reason: ${reason}` : 'No reason given.' });
    },
    submit: async () => {
      const { confirmed } = await confirm({
        title: 'Submit leave request?', message: 'Casual Leave · 15-Apr-2026 → 16-Apr-2026 · 2 days', confirmText: 'Submit Request',
      });
      if (confirmed) toast.success('Leave request submitted');
    },
    lock: async () => {
      const { confirmed } = await confirm({
        title: 'Lock attendance for November 2026?',
        message: 'Nobody can change attendance for this month after it is locked.',
        confirmText: 'Lock Attendance', variant: 'warning', requireText: 'LOCK',
      });
      if (confirmed) toast.success('Attendance locked for November 2026');
    },
  };
  document.querySelectorAll('[data-confirm]').forEach((button) => {
    button.addEventListener('click', () => CONFIRM_DEMOS[button.dataset.confirm]());
  });

  // ---------------------------------------------------------------- badges

  document.getElementById('badge-list').append(...BADGE_STATUSES.map((status) => badge(status)));

  // ---------------------------------------------------------------- skeleton → content

  const balanceBodyEl = document.getElementById('balance-body');
  const reloadBtnEl = document.getElementById('reload-balance');

  function renderBalance() {
    const rows = SAMPLE_BALANCE.map(({ name, used, total }) => {
      const remaining = total - used;
      const bar = el('div', { className: 'app-progress__bar' });
      bar.style.width = `${(remaining / total) * 100}%`;
      return el('div', { className: 'mb-3' },
        el('div', { className: 'd-flex justify-content-between mb-1 text-sm' },
          el('span', { className: 'fw-medium text-primary-strong', text: name }),
          el('span', { className: 'tabular-nums text-secondary-color', text: `${remaining} / ${total} days` })),
        el('div', {
          className: 'app-progress',
          attrs: { role: 'progressbar', 'aria-label': name, 'aria-valuemin': '0', 'aria-valuemax': String(total), 'aria-valuenow': String(remaining) },
        }, bar));
    });
    balanceBodyEl.replaceChildren(...rows);
  }

  async function loadBalance() {
    reloadBtnEl.disabled = true;
    const loading = skeleton(balanceBodyEl, { lines: 4, title: false, delay: 0 });
    await new Promise((resolve) => setTimeout(resolve, FAKE_LOAD_MS));
    loading.clear();
    renderBalance();
    reloadBtnEl.disabled = false;
  }
  reloadBtnEl.addEventListener('click', loadBalance);
  loadBalance();

  // ---------------------------------------------------------------- formats

  const now = new Date();
  const FORMAT_ROWS = [
    ['Date', formatDate(now)],
    ['Date (LocalDate)', formatDate('2026-04-15')],
    ['Date & time (IST)', formatDateTime(now)],
    ['Time', formatTime(now)],
    ['Money', formatMoney('125000')],
    ['Large number', formatNumber(1250000)],
    ['Duration', formatDuration(520)],
    ['Relative', formatRelative(new Date(now.getTime() - 2 * 60 * 1000))],
    ['Empty value', formatDate(null)],
  ];
  document.getElementById('format-list').append(...FORMAT_ROWS.flatMap(([label, value]) => [
    el('dt', { text: label }), el('dd', { text: value }),
  ]));

  // ---------------------------------------------------------------- api.js + error format

  const apiResultEl = document.getElementById('api-result');
  document.getElementById('call-api').addEventListener('click', async () => {
    try {
      await api.get('/employees', { silent: true });
    } catch (error) {
      apiResultEl.hidden = false;
      apiResultEl.textContent = JSON.stringify({
        status: error.status, errorCode: error.errorCode, message: error.message, traceId: error.traceId,
      }, null, 2);
      toast.error(`${error.status} · ${error.errorCode}`, { description: `Trace ID: ${error.traceId ?? '—'}` });
    }
  });

  // ---------------------------------------------------------------- empty state

  document.getElementById('empty-demo').append(emptyState({
    iconName: 'beach',
    title: 'No leave requests yet',
    text: 'When you apply for leave, it will appear here.',
    action: { label: 'Apply Leave', icon: 'plus', onClick: () => toast.info('Apply Leave arrives in Step 10') },
  }));
}
