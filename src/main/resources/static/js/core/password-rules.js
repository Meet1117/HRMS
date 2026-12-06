/**
 * password-rules.js – the password policy as a live checklist (§11.1 of the coding standards).
 * The backend (PasswordPolicy.java) is the authority; keep these rules in sync with it.
 */
import { el, icon } from './ui.js';

const MIN_LENGTH = 8;
const MAX_LENGTH = 64;

export const PASSWORD_RULES = [
  { id: 'length', label: `${MIN_LENGTH}–${MAX_LENGTH} characters`, test: (p) => p.length >= MIN_LENGTH && p.length <= MAX_LENGTH },
  { id: 'upper', label: 'An uppercase letter', test: (p) => /\p{Lu}/u.test(p) },
  { id: 'lower', label: 'A lowercase letter', test: (p) => /\p{Ll}/u.test(p) },
  { id: 'number', label: 'A number', test: (p) => /\p{Nd}/u.test(p) },
  { id: 'special', label: 'A special character', test: (p) => /[^\p{L}\p{Nd}\s]/u.test(p) },
];

export function meetsPasswordRules(password) {
  return PASSWORD_RULES.every((rule) => rule.test(password));
}

/**
 * Renders the checklist into `container` and keeps it updated from `input`.
 * Returns nothing; the list is announced politely to screen readers.
 */
export function bindPasswordChecklist(input, container) {
  const items = PASSWORD_RULES.map((rule) => {
    const item = el('li', { className: 'app-checklist__item' }, icon('circle-check'), el('span', { text: rule.label }));
    return { rule, item };
  });
  const list = el('ul', { className: 'app-checklist', attrs: { 'aria-live': 'polite', 'aria-label': 'Password rules' } },
    ...items.map(({ item }) => item));
  container.replaceChildren(list);

  const update = () => {
    for (const { rule, item } of items) {
      item.classList.toggle('is-met', rule.test(input.value));
    }
  };
  input.addEventListener('input', update);
  update();
}
