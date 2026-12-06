/**
 * form.js – shared form helpers: inline field errors (§12.2), API field errors → fields,
 * show/hide password buttons. Error text is always set with textContent.
 *
 * Markup convention for a field:
 *   <input id="x" name="x" aria-describedby="x-error"> … <p class="app-field__error" id="x-error" hidden></p>
 * buildField() creates exactly that from a small definition; fillForm()/readForm() move data in and out.
 */
import { el } from './ui.js';

/** Shows (or clears, when message is empty) the error under one input. */
export function setFieldError(input, message) {
  const errorEl = document.getElementById(`${input.id}-error`);
  input.classList.toggle('is-invalid', Boolean(message));
  input.setAttribute('aria-invalid', message ? 'true' : 'false');
  if (errorEl) {
    errorEl.textContent = message ?? '';
    errorEl.hidden = !message;
  }
}

export function clearFieldErrors(form) {
  form.querySelectorAll('.is-invalid').forEach((input) => setFieldError(input, null));
}

/**
 * Puts API fieldErrors ({ newPassword: "…" }) under the inputs with those names.
 * Returns true if at least one field was matched.
 */
export function showFieldErrors(form, fieldErrors = {}) {
  let matched = false;
  for (const [name, message] of Object.entries(fieldErrors)) {
    const input = form.elements.namedItem(name);
    if (input instanceof HTMLElement) {
      setFieldError(input, message);
      matched = true;
    }
  }
  focusFirstError(form);
  return matched;
}

export function focusFirstError(form) {
  const first = form.querySelector('.is-invalid');
  if (first) {
    first.focus();
    first.scrollIntoView({ block: 'center', behavior: 'smooth' });
  }
}

/** Required-field check on blur + submit. Returns true when every [required] field has a value. */
export function validateRequired(form) {
  let valid = true;
  form.querySelectorAll('[required]').forEach((input) => {
    const empty = input.value.trim() === '';
    setFieldError(input, empty ? (input.dataset.requiredMessage ?? 'This field is required.') : null);
    if (empty) valid = false;
  });
  if (!valid) focusFirstError(form);
  return valid;
}

/** Re-validates a field on blur, and clears its error as soon as the user types. */
export function bindRequiredValidation(form) {
  form.querySelectorAll('[required]').forEach((input) => {
    input.addEventListener('blur', () => {
      if (input.value.trim() === '') {
        setFieldError(input, input.dataset.requiredMessage ?? 'This field is required.');
      }
    });
    input.addEventListener('input', () => {
      if (input.classList.contains('is-invalid')) setFieldError(input, null);
    });
  });
}

/**
 * Wires every <button data-toggle-password="input-id"> to show/hide its password field.
 * The button must contain <svg><use href="…#eye"></use></svg>.
 */
export function bindPasswordToggles(root = document) {
  root.querySelectorAll('[data-toggle-password]').forEach((button) => {
    const input = document.getElementById(button.dataset.togglePassword);
    button.addEventListener('click', () => {
      const showing = input.type === 'text';
      input.type = showing ? 'password' : 'text';
      button.setAttribute('aria-pressed', String(!showing));
      button.setAttribute('aria-label', showing ? 'Show password' : 'Hide password');
      button.querySelector('use')?.setAttribute('href', `/icons/tabler-sprite.svg#${showing ? 'eye' : 'eye-off'}`);
    });
  });
}

/** Restarts the gentle shake animation on an element (wrong password, §18.1). */
export function shake(element) {
  element.classList.remove('anim-shake');
  void element.offsetWidth;
  element.classList.add('anim-shake');
}

// ------------------------------------------------------------------ field builder

/**
 * Builds one labelled field (§10.2, §12.2) from a definition:
 *   { name, label, type: 'text'|'number'|'date'|'time'|'email'|'tel'|'textarea'|'select'|'checkboxes', required, maxLength,
 *     min, max, placeholder, help, options: [{ value, label }], emptyLabel, full, uppercase }
 * `full: true` spans both columns of an .app-form-grid--2. Select/checkbox values that are numbers
 * come back as numbers from readForm() when `numeric: true`.
 */
export function buildField(def, { idPrefix = 'f' } = {}) {
  const id = `${idPrefix}-${def.name}`;
  const errorId = `${id}-error`;
  const label = el('label', { className: 'form-label', attrs: { for: def.type === 'checkboxes' ? null : id } },
    document.createTextNode(def.label));
  if (def.required) {
    label.append(el('span', { className: 'app-field__required', text: '*', attrs: { 'aria-hidden': 'true' } }));
  }

  let control;
  if (def.type === 'select') {
    control = el('select', {
      className: 'form-select',
      attrs: { id, name: def.name, required: def.required, 'aria-describedby': errorId, 'data-numeric': def.numeric },
    });
    if (!def.required || def.emptyLabel) {
      control.append(el('option', { text: def.emptyLabel ?? '—', attrs: { value: '' } }));
    }
    (def.options ?? []).forEach((option) =>
      control.append(el('option', { text: option.label, attrs: { value: String(option.value) } })));
  } else if (def.type === 'checkboxes') {
    control = el('div', { className: 'app-check-group', attrs: { id, role: 'group', 'aria-describedby': errorId } },
      ...(def.options ?? []).map((option, index) => {
        const boxId = `${id}-${index}`;
        return el('div', { className: 'form-check' },
          el('input', {
            className: 'form-check-input',
            attrs: { type: 'checkbox', id: boxId, name: def.name, value: String(option.value), 'data-numeric': def.numeric },
          }),
          el('label', { className: 'form-check-label', text: option.label, attrs: { for: boxId } }));
      }));
  } else if (def.type === 'textarea') {
    control = el('textarea', {
      className: 'form-control',
      attrs: {
        id, name: def.name, rows: def.rows ?? 4, required: def.required, maxlength: def.maxLength,
        placeholder: def.placeholder, 'aria-describedby': errorId, 'data-required-message': def.requiredMessage,
      },
    });
  } else {
    control = el('input', {
      className: 'form-control',
      attrs: {
        id, name: def.name, type: def.type ?? 'text', required: def.required, maxlength: def.maxLength,
        min: def.min, max: def.max, placeholder: def.placeholder, autocomplete: 'off',
        'aria-describedby': errorId, 'data-required-message': def.requiredMessage,
      },
    });
    if (def.uppercase) {
      control.addEventListener('input', () => {
        const caret = control.selectionStart;
        control.value = control.value.toUpperCase();
        control.setSelectionRange(caret, caret);
      });
    }
  }

  return el('div', { className: `app-field${def.full ? ' app-field--full' : ''}` },
    label, control,
    def.help ? el('p', { className: 'app-field__help', text: def.help }) : null,
    el('p', { className: 'app-field__error', attrs: { id: errorId, hidden: true } }));
}

/** Puts values into the named fields (missing keys clear the field). */
export function fillForm(form, data = {}) {
  for (const element of form.elements) {
    if (!element.name) continue;
    const value = data[element.name];
    if (element.type === 'checkbox') {
      const values = Array.isArray(value) ? value.map(String) : [];
      element.checked = values.includes(element.value);
    } else if (element.type === 'time') {
      element.value = value ? String(value).slice(0, 5) : '';
    } else {
      element.value = value === null || value === undefined ? '' : String(value);
    }
  }
}

/** Reads the named fields: empty → null, numbers → Number, checkbox groups → arrays. */
export function readForm(form) {
  const data = {};
  for (const element of form.elements) {
    if (!element.name) continue;
    const numeric = element.type === 'number' || element.dataset.numeric !== undefined;
    const convert = (raw) => (raw === '' ? null : (numeric ? Number(raw) : raw.trim()));
    if (element.type === 'checkbox') {
      data[element.name] ??= [];
      if (element.checked) data[element.name].push(convert(element.value));
    } else {
      data[element.name] = convert(element.value);
    }
  }
  return data;
}

/** Makes every control read-only (for users who may view but not change). */
export function setFormDisabled(form, disabled) {
  for (const element of form.elements) {
    element.disabled = disabled;
  }
}
