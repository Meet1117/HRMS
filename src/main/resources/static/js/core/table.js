/**
 * table.js – THE standard table (§11, §24.6): Tabulator with server-side paging/sorting through
 * api.js, a toolbar (search with 300 ms debounce, filters, actions) and our empty/no-results states.
 *
 *   const table = createTable(containerEl, {
 *     endpoint: '/branches',
 *     columns: [{ title: 'Code', field: 'code', formatter: 'mono' }, …],   // + sortField, numeric, headerSort
 *     searchPlaceholder: 'Search by code or name…',
 *     activeFilter: true,                     // Active / Inactive / All select (default Active)
 *     toolbarActions: [buttonEl],
 *     emptyState: { iconName, title, text },
 *     params: { userId: 5 },                  // fixed query parameters (optional)
 *     onRowClick: (row) => open(row),         // whole row clickable (optional) – also give it a link
 *   });
 *   table.reload();
 *
 * XSS rule: every built-in formatter returns DOM nodes built with textContent – a column formatter
 * may also return a Node. Never return HTML strings built from data.
 */
import { TabulatorFull as Tabulator } from '../../lib/tabulator-6.7.1/js/tabulator_esm.min.js';
import { api } from './api.js';
import { el, icon, badge, emptyState } from './ui.js';
import { formatDate, EMPTY } from './format.js';
import { onLeave } from './page.js';

const PAGE_SIZES = [10, 20, 50, 100];
const SEARCH_DEBOUNCE_MS = 300;

const text = (value) => document.createTextNode(value === null || value === undefined || value === '' ? EMPTY : String(value));

/** Named formatters usable as `formatter: 'mono'` etc. Each returns a Node. */
const FORMATTERS = {
  text: (cell) => text(cell.getValue()),
  primary: (cell) => el('span', { className: 'app-cell-primary', text: cell.getValue() ?? EMPTY }),
  muted: (cell) => el('span', { className: 'app-cell-muted', text: cell.getValue() ?? EMPTY }),
  mono: (cell) => el('code', { className: 'font-mono text-sm', text: cell.getValue() ?? EMPTY }),
  date: (cell) => text(formatDate(cell.getValue())),
  number: (cell) => text(cell.getValue()),
  active: (cell) => badge(cell.getValue() ? 'ACTIVE' : 'INACTIVE'),
};

function toTabulatorColumn(column) {
  const { formatter, numeric, sortField, ...rest } = column;
  const fn = typeof formatter === 'function' ? formatter : FORMATTERS[formatter ?? 'text'];
  return {
    headerSort: column.field !== undefined && column.headerSort !== false,
    ...rest,
    formatter: (cell) => fn(cell),
    cssClass: numeric ? 'app-cell--numeric' : column.cssClass,
    hozAlign: numeric ? 'right' : column.hozAlign,
  };
}

/**
 * Builds the table inside `container` (it becomes the table card). Returns
 * { reload(), setParam(key, value), tabulator }.
 */
export function createTable(container, {
  endpoint, columns, searchPlaceholder = 'Search…', activeFilter = true, toolbarActions = [],
  extraFilters = [], emptyState: emptyDef = {}, initialSort = [{ column: 'name', dir: 'asc' }], pageSize = 20,
  params: fixedParams = {}, onRowClick = null,
}) {
  const params = { search: '', active: activeFilter ? 'true' : null, ...fixedParams };
  // A column showing a computed value can name the API property to sort by: { field: 'stateName', sortField: 'state' }
  const sortFieldOf = Object.fromEntries(columns.filter((c) => c.sortField).map((c) => [c.field, c.sortField]));
  extraFilters.forEach((filter) => { params[filter.param] = filter.initial ?? null; });

  // ---------- toolbar
  const searchInput = el('input', {
    className: 'form-control', attrs: { type: 'search', placeholder: searchPlaceholder, 'aria-label': searchPlaceholder },
  });
  const filtersEl = el('div', { className: 'app-table-toolbar__filters' });
  if (activeFilter) {
    filtersEl.append(selectFilter('Status', [['true', 'Active'], ['false', 'Inactive'], ['', 'All']], 'true',
      (value) => setParam('active', value || null)));
  }
  extraFilters.forEach((filter) => filtersEl.append(
    selectFilter(filter.label, filter.options, filter.initial ?? '', (value) => setParam(filter.param, value || null))));

  const toolbar = el('div', { className: 'app-table-toolbar' },
    el('div', { className: 'app-table-toolbar__search' }, icon('search'), searchInput),
    filtersEl,
    el('div', { className: 'app-table-toolbar__spacer' }),
    ...toolbarActions);
  const tableEl = el('div');
  container.classList.add('app-card', 'app-table-card');
  container.replaceChildren(toolbar, tableEl);

  // ---------- empty / no-results placeholder
  const placeholder = el('div');
  const renderPlaceholder = () => {
    const filtered = Boolean(params.search) || params.active === 'false';
    placeholder.replaceChildren(filtered
      ? emptyState({ iconName: 'search', title: 'No matches', text: 'Nothing matches your search or filters.' })
      : emptyState({ iconName: 'info-circle', title: 'Nothing here yet', ...emptyDef }));
  };
  renderPlaceholder();

  const tabulator = new Tabulator(tableEl, {
    layout: 'fitColumns',
    responsiveLayout: 'collapse',
    pagination: true,
    paginationMode: 'remote',
    paginationSize: pageSize,
    paginationSizeSelector: PAGE_SIZES,
    paginationCounter: 'rows',
    sortMode: 'remote',
    ajaxURL: endpoint,
    ajaxRequestFunc: (url, config, tabulatorParams) => load(tabulatorParams),
    placeholder,
    initialSort,
    columns: columns.map(toTabulatorColumn),
    dataLoaderLoading: el('span', { text: 'Loading…' }),
    dataLoaderError: el('span', { text: "Couldn't load data. Try again." }),
  });

  onLeave(() => tabulator.destroy());       // the page is leaving (soft navigation, router.js)
  if (onRowClick) {
    container.classList.add('app-table-card--clickable');
    tabulator.on('rowClick', (event, row) => {
      // links and buttons inside the row handle their own clicks
      if (!event.target.closest('a, button, input, select, .tabulator-responsive-collapse-toggle')) onRowClick(row.getData());
    });
  }

  async function load({ page, size, sort = [] }) {
    const query = new URLSearchParams({ page: String(page - 1), size: String(size) });
    sort.forEach(({ field, dir }) => query.append('sort', `${sortFieldOf[field] ?? field},${dir}`));
    Object.entries(params).forEach(([key, value]) => {
      if (value !== null && value !== '') query.set(key, value);
    });
    const { data, page: meta } = await api.getPage(`${endpoint}?${query}`);
    return { data, last_page: Math.max(1, meta?.totalPages ?? 1), last_row: meta?.totalElements ?? data.length };
  }

  function setParam(key, value) {
    params[key] = value;
    renderPlaceholder();
    tabulator.setPage(1);
  }

  let searchTimer = null;
  searchInput.addEventListener('input', () => {
    clearTimeout(searchTimer);
    searchTimer = setTimeout(() => setParam('search', searchInput.value.trim()), SEARCH_DEBOUNCE_MS);
  });

  return {
    tabulator,
    setParam,
    /** The current search + filter values (e.g. to export exactly what is shown). */
    params: () => ({ ...params }),
    reload: () => tabulator.replaceData(),
  };
}

function selectFilter(label, options, initial, onChange) {
  const select = el('select', { className: 'form-select', attrs: { 'aria-label': label } },
    ...options.map(([value, text]) => el('option', { text, attrs: { value, selected: value === initial } })));
  select.addEventListener('change', () => onChange(select.value));
  return select;
}

/**
 * Inline row actions (§11.2: 1–2 frequent actions as icon buttons). Each action:
 * { label, icon, onClick(rowData), danger }. Hidden actions return null from `when`.
 */
export function actionsFormatter(actions) {
  return (cell) => {
    const data = cell.getRow().getData();
    const wrapper = el('div', { className: 'app-cell-actions' });
    actions.filter((action) => !action.when || action.when(data)).forEach((action) => {
      const label = typeof action.label === 'function' ? action.label(data) : action.label;
      const button = el('button', {
        className: `app-icon-btn app-icon-btn--sm${action.danger ? ' text-danger' : ''}`,
        attrs: { type: 'button', 'aria-label': label, title: label },
      }, icon(typeof action.icon === 'function' ? action.icon(data) : action.icon));
      button.addEventListener('click', (event) => {
        event.stopPropagation();
        action.onClick(data);
      });
      wrapper.append(button);
    });
    return wrapper;
  };
}
