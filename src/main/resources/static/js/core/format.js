/**
 * format.js – the ONLY place that formats dates, times, money and numbers for display.
 * Dates/times are always shown in IST (Asia/Kolkata), whatever the browser's time zone.
 * Formats follow the design system §22: 15-Apr-2026 · 09:02 AM · ₹1,25,000.00 · 8h 40m · 2m ago.
 */

export const IST = 'Asia/Kolkata';
export const EMPTY = '—';

const LOCAL_DATE_RE = /^(\d{4})-(\d{2})-(\d{2})$/;
const MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];

const istDateParts = new Intl.DateTimeFormat('en-GB', {
  timeZone: IST, day: '2-digit', month: 'short', year: 'numeric', weekday: 'long',
});
const istTime = new Intl.DateTimeFormat('en-US', {
  timeZone: IST, hour: '2-digit', minute: '2-digit', hour12: true,
});
const istHour = new Intl.DateTimeFormat('en-GB', { timeZone: IST, hour: 'numeric', hourCycle: 'h23' });
const money = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', minimumFractionDigits: 2 });
const number = new Intl.NumberFormat('en-IN');

function isBlank(value) {
  return value === null || value === undefined || value === '';
}

function toDate(value) {
  const date = value instanceof Date ? value : new Date(value);
  return Number.isNaN(date.getTime()) ? null : date;
}

function partsOf(date) {
  const parts = {};
  for (const { type, value } of istDateParts.formatToParts(date)) {
    parts[type] = value;
  }
  return parts;
}

/**
 * 15-Apr-2026. Accepts a LocalDate string ("2026-04-15", shown as-is – no time zone shift),
 * an ISO timestamp or a Date (converted to IST).
 */
export function formatDate(value) {
  if (isBlank(value)) return EMPTY;
  const local = typeof value === 'string' ? LOCAL_DATE_RE.exec(value) : null;
  if (local) {
    return `${local[3]}-${MONTHS[Number(local[2]) - 1]}-${local[1]}`;
  }
  const date = toDate(value);
  if (!date) return EMPTY;
  const { day, month, year } = partsOf(date);
  return `${day}-${month}-${year}`;
}

/** Thursday, 02-Apr-2026 (IST). */
export function formatLongDate(value = new Date()) {
  const date = toDate(value);
  if (!date) return EMPTY;
  const { weekday, day, month, year } = partsOf(date);
  return `${weekday}, ${day}-${month}-${year}`;
}

/** 09:02 AM (IST). */
export function formatTime(value) {
  if (isBlank(value)) return EMPTY;
  const date = toDate(value);
  return date ? istTime.format(date) : EMPTY;
}

/** A time of day from the API ("21:00" or "21:00:00") → "09:00 PM". */
export function formatClock(value) {
  if (isBlank(value)) return EMPTY;
  const [h, m] = String(value).split(':').map(Number);
  if (!Number.isInteger(h) || !Number.isInteger(m)) return EMPTY;
  const suffix = h < 12 ? 'AM' : 'PM';
  const hour12 = h % 12 === 0 ? 12 : h % 12;
  return `${String(hour12).padStart(2, '0')}:${String(m).padStart(2, '0')} ${suffix}`;
}

/** 15-Apr-2026, 09:02 AM (IST). */
export function formatDateTime(value) {
  if (isBlank(value)) return EMPTY;
  const date = toDate(value);
  return date ? `${formatDate(date)}, ${formatTime(date)}` : EMPTY;
}

/** ₹1,25,000.00 – accepts numbers or the decimal strings the API sends for BigDecimal. */
export function formatMoney(value) {
  if (isBlank(value)) return EMPTY;
  const amount = Number(value);
  return Number.isFinite(amount) ? money.format(amount) : EMPTY;
}

/** 12,50,000 (Indian grouping). */
export function formatNumber(value) {
  if (isBlank(value)) return EMPTY;
  const n = Number(value);
  return Number.isFinite(n) ? number.format(n) : EMPTY;
}

/** 8h 40m from a number of minutes. */
export function formatDuration(totalMinutes) {
  if (isBlank(totalMinutes) || !Number.isFinite(Number(totalMinutes))) return EMPTY;
  const minutes = Math.max(0, Math.round(Number(totalMinutes)));
  const h = Math.floor(minutes / 60);
  const m = minutes % 60;
  if (h === 0) return `${m}m`;
  return m === 0 ? `${h}h` : `${h}h ${m}m`;
}

/** Just now · 2m ago · 3h ago · Yesterday · 15-Apr-2026. */
export function formatRelative(value, now = new Date()) {
  const date = toDate(value);
  if (!date) return EMPTY;
  const seconds = Math.round((now.getTime() - date.getTime()) / 1000);
  if (seconds < 60) return 'Just now';
  const minutes = Math.floor(seconds / 60);
  if (minutes < 60) return `${minutes}m ago`;
  const hours = Math.floor(minutes / 60);
  if (hours < 24 && formatDate(date) === formatDate(now)) return `${hours}h ago`;
  const yesterday = new Date(now.getTime() - 24 * 60 * 60 * 1000);
  if (formatDate(date) === formatDate(yesterday)) return 'Yesterday';
  return formatDate(date);
}

/** Good morning / afternoon / evening, by the current hour in IST. */
export function greeting(now = new Date()) {
  const hour = Number(istHour.format(now));
  if (hour < 12) return 'Good morning';
  if (hour < 17) return 'Good afternoon';
  return 'Good evening';
}

/** "Rahul Sharma" → "RS". */
const LOOPBACK_IPS = new Set(['127.0.0.1', '::1', '0:0:0:0:0:0:0:1']);

/**
 * An IP address for sign-in logs. A sign-in made on the server machine itself (http://localhost)
 * comes from the loopback address – shown as "127.0.0.1 (this computer)".
 */
export function formatIp(ip) {
  if (isBlank(ip)) return EMPTY;
  return LOOPBACK_IPS.has(String(ip).trim()) ? '127.0.0.1 (this computer)' : String(ip);
}

/**
 * "Chrome · macOS" from a browser's User-Agent text (sign-in logs). Rough on purpose – the full text
 * is shown as a tooltip.
 */
export function formatDevice(userAgent) {
  if (isBlank(userAgent)) return EMPTY;
  const ua = String(userAgent);
  const browser = [[/Edg\//, 'Edge'], [/OPR\/|Opera/, 'Opera'], [/Firefox\//, 'Firefox'], [/Chrome\//, 'Chrome'],
    [/Safari\//, 'Safari'], [/curl\//i, 'curl']].find(([re]) => re.test(ua))?.[1] ?? 'Other browser';
  const os = [[/iPhone|iPad|iPod/, 'iOS'], [/Android/, 'Android'], [/Windows/, 'Windows'], [/Mac OS X|Macintosh/, 'macOS'],
    [/CrOS/, 'ChromeOS'], [/Linux/, 'Linux']].find(([re]) => re.test(ua))?.[1];
  return os ? `${browser} · ${os}` : browser;
}

export function initials(name) {
  if (isBlank(name)) return '?';
  const words = String(name).trim().split(/\s+/);
  const first = words[0]?.[0] ?? '';
  const last = words.length > 1 ? words[words.length - 1][0] : '';
  return (first + last).toUpperCase();
}

/**
 * Escapes text for the rare case an HTML string must be built. Prefer textContent /
 * createElement – never put server or user data into innerHTML without this.
 */
export function escapeHtml(value) {
  return String(value ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#39;');
}
