/**
 * autocomplete.js – a search box with a drop-down of results (WAI-ARIA combobox + listbox).
 *
 *   attachAutocomplete(input, {
 *     search: (text, signal) => api.get(`/things?q=${encodeURIComponent(text)}`, { signal }),
 *     matches: (item, text) => item.name.toLowerCase().includes(text),   // same rule as the server
 *     rank:    (item, text) => …,                                         // same order as the server (lower = better)
 *     label:   (item) => ({ primary: item.name, secondary: item.email }),
 *     onSelect: (item) => { input.value = item.name; },
 *   });
 *
 * Kept cheap on purpose:
 *  - nothing is searched below `minChars` characters, and typing is debounced (one request per pause);
 *  - results are memoised in a small LRU cache (Map in insertion order – a hit moves to the end, the
 *    oldest entry is dropped when full), so going back to an earlier text costs nothing;
 *  - prefix narrowing: when a shorter text's result was COMPLETE (fewer than `limit` items), the longer
 *    text's result is a subset of it – anything containing "meet" also contains "mee" – so it is
 *    filtered locally (O(k)) instead of asking the server again;
 *  - a newer search aborts the older request (AbortController), so a slow answer never overwrites a
 *    newer one.
 */
import { el } from './ui.js';
import { createSearchCache } from './search-cache.js';

let counter = 0;

export function attachAutocomplete(input, {
  search, matches, rank, label, onSelect,
  minChars = 3, debounceMs = 250, limit = 10, cacheSize = 50,
  hint = `Type ${minChars} or more characters to search`, emptyText = 'No matches', signal = null,
}) {
  counter += 1;
  const listId = `app-autocomplete-${counter}`;
  const cache = createSearchCache({ capacity: cacheSize, minChars, matches, rank });
  let items = [];
  let active = -1;
  let timer = null;
  let controller = null;
  let lastText = '';

  // ---------- markup: wrap the input so the list can sit right under it
  const wrapper = el('div', { className: 'app-autocomplete' });
  const list = el('ul', { className: 'app-autocomplete__list', attrs: { id: listId, role: 'listbox', hidden: true } });
  input.replaceWith(wrapper);
  wrapper.append(input, list);
  Object.entries({
    role: 'combobox', 'aria-autocomplete': 'list', 'aria-expanded': 'false', 'aria-controls': listId, autocomplete: 'off',
  }).forEach(([name, value]) => input.setAttribute(name, value));

  // ---------- finding results
  const normalize = (text) => text.trim().toLowerCase();

  async function run(text) {
    const cached = cache.lookup(text);
    if (cached) {
      show(cached, text);
      return;
    }
    controller?.abort();
    controller = new AbortController();
    status('Searching…');
    try {
      const found = await search(text, controller.signal);
      cache.store(text, found, found.length < limit);
      if (normalize(input.value) === text) show(found, text);     // still what the user is looking for
    } catch (error) {
      if (error?.name !== 'AbortError') status("Couldn't search. Try again.");
    }
  }

  // ---------- drop-down
  function open() {
    list.hidden = false;
    input.setAttribute('aria-expanded', 'true');
  }

  function close() {
    list.hidden = true;
    input.setAttribute('aria-expanded', 'false');
    input.removeAttribute('aria-activedescendant');
    active = -1;
  }

  function status(text) {
    items = [];
    active = -1;
    list.replaceChildren(el('li', { className: 'app-autocomplete__status', text, attrs: { role: 'presentation' } }));
    open();
  }

  function show(found, text) {
    items = found;
    active = -1;
    if (!found.length) {
      status(emptyText);
      return;
    }
    list.replaceChildren(...found.map((item, index) => {
      const { primary, secondary } = label(item);
      const option = el('li', {
        className: 'app-autocomplete__option',
        attrs: { id: `${listId}-${index}`, role: 'option', 'aria-selected': 'false' },
      }, el('span', { className: 'app-autocomplete__primary' }, ...highlight(primary, text)),
      secondary ? el('span', { className: 'app-autocomplete__secondary' }, ...highlight(secondary, text)) : null);
      option.addEventListener('mousedown', (event) => {
        event.preventDefault();             // keep focus in the input
        choose(index);
      });
      return option;
    }));
    open();
  }

  function setActive(index) {
    const options = list.querySelectorAll('[role="option"]');
    if (!options.length) return;
    active = (index + options.length) % options.length;
    options.forEach((option, i) => option.setAttribute('aria-selected', String(i === active)));
    input.setAttribute('aria-activedescendant', options[active].id);
    options[active].scrollIntoView({ block: 'nearest' });
  }

  function choose(index) {
    const item = items[index];
    if (!item) return;
    close();
    onSelect(item);
  }

  // ---------- events
  const listenOptions = signal ? { signal } : undefined;
  input.addEventListener('input', () => {
    clearTimeout(timer);
    const text = normalize(input.value);
    if (text === lastText && !list.hidden) return;
    lastText = text;
    if (text.length < minChars) {
      controller?.abort();
      if (text.length === 0) close();
      else status(hint);
      return;
    }
    timer = setTimeout(() => run(text), debounceMs);
  }, listenOptions);

  input.addEventListener('keydown', (event) => {
    if (list.hidden) {
      if (event.key === 'ArrowDown' && normalize(input.value).length >= minChars) run(normalize(input.value));
      return;
    }
    if (event.key === 'ArrowDown') { event.preventDefault(); setActive(active + 1); }
    else if (event.key === 'ArrowUp') { event.preventDefault(); setActive(active - 1); }
    else if (event.key === 'Enter' && active >= 0) { event.preventDefault(); choose(active); }   // don't submit the form
    else if (event.key === 'Escape') { event.preventDefault(); close(); }
    else if (event.key === 'Tab') close();
  }, listenOptions);

  input.addEventListener('blur', () => setTimeout(close, 120), listenOptions);

  return { close };
}

/** The text split into plain parts and <mark>ed matches – built with text nodes, never HTML. */
function highlight(text, query) {
  const value = String(text ?? '');
  if (!query) return [document.createTextNode(value)];
  const parts = [];
  const lower = value.toLowerCase();
  let from = 0;
  let at = lower.indexOf(query);
  while (at !== -1) {
    if (at > from) parts.push(document.createTextNode(value.slice(from, at)));
    parts.push(el('mark', { text: value.slice(at, at + query.length) }));
    from = at + query.length;
    at = lower.indexOf(query, from);
  }
  if (from < value.length) parts.push(document.createTextNode(value.slice(from)));
  return parts;
}
