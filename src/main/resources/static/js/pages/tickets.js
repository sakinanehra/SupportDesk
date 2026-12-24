import { api } from '/js/api.js';
import { requireAuth } from '/js/auth.js';
import { PRIORITY_LABELS, STATUS_GROUPS, STATUS_LABELS, priorityBadge, statusBadge } from '/js/badges.js';
import { renderAppShell } from '/js/layout.js';
import {
  avatar, debounce, el, formatDateTime, icon, relativeTime, renderEmpty, renderError, renderLoading, stagger
} from '/js/ui.js';

const user = await requireAuth();
const TITLES = { COMPANY_ADMIN: 'All tickets', SUPPORT_AGENT: 'Assigned tickets', CUSTOMER: 'My tickets' };
const SUBTITLES = {
  COMPANY_ADMIN: 'Every ticket in your workspace.',
  SUPPORT_AGENT: 'Tickets assigned to you.',
  CUSTOMER: 'Tickets you have created.'
};
renderAppShell(user, { active: 'tickets', title: TITLES[user.role] });
document.getElementById('page-title').textContent = TITLES[user.role];
document.getElementById('page-sub').textContent = SUBTITLES[user.role];
if (user.role === 'CUSTOMER') document.getElementById('new-ticket-btn').classList.remove('hidden');

const isAdmin = user.role === 'COMPANY_ADMIN';
const isStaff = user.role !== 'CUSTOMER';
const AUTO_REFRESH_MS = 30000;

const params = new URLSearchParams(window.location.search);
let savedView = 'list';
try { savedView = localStorage.getItem('sd-ticket-view') || 'list'; } catch { /* ignore */ }

const state = {
  view: savedView === 'board' ? 'board' : 'list',
  page: 0,
  size: 15,
  q: params.get('q') || '',
  statuses: params.get('statuses') || '',
  priority: params.get('priority') || '',
  categoryId: params.get('categoryId') || '',
  agent: params.get('agent') || '',
  sort: 'createdAt:desc'
};

const body = document.getElementById('tickets-body');
const pagination = document.getElementById('pagination');
const chipsBox = document.getElementById('chips');
const toolbar = document.getElementById('toolbar');
const fSearch = document.getElementById('f-search');
const fStatus = document.getElementById('f-status');
const fPriority = document.getElementById('f-priority');
const fCategory = document.getElementById('f-category');
const fAgent = document.getElementById('f-agent');
const fSort = document.getElementById('f-sort');
const viewList = document.getElementById('view-list');
const viewBoard = document.getElementById('view-board');
viewList.replaceChildren(icon('list', 16), 'List');
viewBoard.replaceChildren(icon('columns', 16), 'Board');

fSearch.value = state.q;
if (state.statuses && ![...fStatus.options].some((o) => o.value === state.statuses)) {
  fStatus.append(el('option', { value: state.statuses, text: 'Custom filter' }));
}
fStatus.value = state.statuses;
fPriority.value = state.priority;

const filtersActive = () => Boolean(state.q || state.statuses || state.priority || state.categoryId || state.agent);

// ---------------- status chips with live counts ----------------
const CHIPS = [
  { label: 'All', statuses: '', key: 'total' },
  { label: 'Open', statuses: STATUS_GROUPS.open, key: 'open' },
  { label: 'In progress', statuses: STATUS_GROUPS.inProgress, key: 'inProgress' },
  { label: 'Pending customer', statuses: STATUS_GROUPS.pending, key: 'pending' },
  { label: 'Resolved', statuses: STATUS_GROUPS.resolved, key: 'resolved' }
];
let counts = null;

function renderChips() {
  chipsBox.replaceChildren(...CHIPS.map((chip) => {
    const button = el('button', { type: 'button', class: `chip${state.statuses === chip.statuses ? ' active' : ''}`,
      'aria-pressed': String(state.statuses === chip.statuses) },
      chip.label, counts ? el('span', { class: 'chip-count', text: String(counts[chip.key]) }) : null);
    button.addEventListener('click', () => {
      state.statuses = chip.statuses;
      fStatus.value = chip.statuses;
      state.page = 0;
      renderChips();
      load();
    });
    return button;
  }));
}

async function loadCounts() {
  try {
    counts = (await api.get('/api/dashboard/summary')).data;
    renderChips();
  } catch {
    // chips still work without counts
  }
}

// ---------------- filter options ----------------
async function loadFilterOptions() {
  try {
    const { data: categories } = await api.get('/api/categories');
    categories.forEach((c) => fCategory.append(el('option', { value: String(c.id), text: c.name })));
    fCategory.value = state.categoryId;
  } catch { /* filters still work without categories */ }
  if (isAdmin) {
    fAgent.classList.remove('hidden');
    try {
      const { data } = await api.get('/api/users?role=SUPPORT_AGENT&status=ACTIVE&size=100');
      data.items.forEach((a) => fAgent.append(el('option', { value: String(a.id), text: a.name })));
      fAgent.value = state.agent;
    } catch { /* agent filter is optional */ }
  }
}

// ---------------- shared query building ----------------
function baseQuery(extra = {}) {
  const query = new URLSearchParams(extra);
  if (state.q) query.set('q', state.q);
  if (state.priority) query.set('priority', state.priority);
  if (state.categoryId) query.set('categoryId', state.categoryId);
  if (state.agent === 'unassigned') query.set('unassigned', 'true');
  else if (state.agent) query.set('assignedAgentId', state.agent);
  return query;
}

let loadCounter = 0;
let lastSignature = '';

async function load({ silent = false } = {}) {
  const current = ++loadCounter;
  if (!silent) {
    renderLoading(body, 5);
    pagination.replaceChildren();
    lastSignature = '';
  }
  try {
    if (state.view === 'board') {
      await loadBoard(current, silent);
    } else {
      const [sortField, direction] = state.sort.split(':');
      const query = baseQuery({ page: state.page, size: state.size, sort: sortField, direction });
      if (state.statuses) query.set('statuses', state.statuses);
      const { data } = await api.get(`/api/tickets?${query}`);
      if (current !== loadCounter) return;
      const signature = JSON.stringify(data);
      if (silent && signature === lastSignature) return;
      lastSignature = signature;
      renderTable(data);
    }
  } catch (error) {
    if (!silent && current === loadCounter) renderError(body, error.message, () => load());
  }
}

// ---------------- list view ----------------
function renderTable(data) {
  if (data.items.length === 0) {
    pagination.replaceChildren();
    if (filtersActive()) {
      renderEmpty(body, 'No matching tickets', 'Try changing or clearing the filters.', 'search');
    } else if (user.role === 'CUSTOMER') {
      renderEmpty(body, 'No tickets yet', 'When you create a ticket it will appear here.', 'inbox');
    } else {
      renderEmpty(body, 'No tickets yet', isAdmin
        ? 'Tickets created by your customers will appear here.'
        : 'Tickets assigned to you by an admin will appear here.', 'inbox');
    }
    return;
  }

  const head = ['Ticket', 'Subject', 'Status', 'Priority', 'Category'];
  if (isStaff) head.push('Customer');
  if (isAdmin) head.push('Assigned to');
  head.push('Updated');

  const rows = data.items.map((t) => {
    const cells = [
      el('td', {}, el('a', { class: 'ticket-link', href: `/app/ticket-detail.html?id=${t.id}`, text: t.ticketNumber })),
      el('td', {}, el('div', { class: 'cell-subject', title: t.subject, text: t.subject })),
      el('td', {}, statusBadge(t.status)),
      el('td', {}, el('span', { class: `priority p-${t.priority}`, text: PRIORITY_LABELS[t.priority] || t.priority })),
      el('td', { text: t.categoryName })
    ];
    if (isStaff) cells.push(el('td', {}, el('span', { class: 'person' }, avatar(t.customerName, true), t.customerName)));
    if (isAdmin) {
      cells.push(el('td', {}, t.assignedAgentName
        ? el('span', { class: 'person' }, avatar(t.assignedAgentName, true), t.assignedAgentName)
        : el('span', { class: 'text-muted', text: 'Unassigned' })));
    }
    cells.push(el('td', { title: formatDateTime(t.updatedAt), text: relativeTime(t.updatedAt) }));
    const row = el('tr', {}, ...cells);
    row.addEventListener('click', (event) => { if (!event.target.closest('a')) window.location.href = `/app/ticket-detail.html?id=${t.id}`; });
    row.style.cursor = 'pointer';
    return row;
  });

  const tbody = el('tbody', {}, ...rows);
  stagger(tbody.children);
  body.replaceChildren(el('div', { class: 'table-wrap' }, el('table', { class: 'table' },
    el('thead', {}, el('tr', {}, ...head.map((h) => el('th', { scope: 'col', text: h })))), tbody)));

  const from = data.page * data.size + 1;
  const to = data.page * data.size + data.items.length;
  pagination.replaceChildren(
    el('span', { class: 'text-muted small', text: `Showing ${from}-${to} of ${data.totalItems} tickets` }),
    el('div', { class: 'row-actions' },
      el('button', { class: 'btn btn-secondary btn-sm', type: 'button', disabled: data.page === 0,
        onclick: () => { state.page -= 1; load(); } }, icon('arrow-left', 15), 'Previous'),
      el('span', { class: 'small text-muted', text: `Page ${data.page + 1} of ${data.totalPages}` }),
      el('button', { class: 'btn btn-secondary btn-sm', type: 'button', disabled: data.page + 1 >= data.totalPages,
        onclick: () => { state.page += 1; load(); } }, 'Next', icon('arrow', 15))));
}

// ---------------- board view ----------------
const COLUMNS = [
  { title: 'Open', statuses: STATUS_GROUPS.open, colour: 'OPEN' },
  { title: 'In progress', statuses: STATUS_GROUPS.inProgress, colour: 'IN_PROGRESS' },
  { title: 'Pending customer', statuses: STATUS_GROUPS.pending, colour: 'PENDING_CUSTOMER' },
  { title: 'Resolved', statuses: STATUS_GROUPS.resolved, colour: 'RESOLVED' }
];

async function loadBoard(current, silent) {
  pagination.replaceChildren();
  const results = await Promise.all(COLUMNS.map((column) =>
    api.get(`/api/tickets?${baseQuery({ statuses: column.statuses, size: 8, sort: 'updatedAt', direction: 'desc' })}`)));
  if (current !== loadCounter) return;
  const signature = JSON.stringify(results.map((r) => r.data));
  if (silent && signature === lastSignature) return;
  lastSignature = signature;

  const nodes = COLUMNS.map((column, index) => {
    const { items, totalItems } = results[index].data;
    const cards = items.map((t) => el('a', { class: `ticket-card p-${t.priority}`, href: `/app/ticket-detail.html?id=${t.id}` },
      el('div', { class: 'tc-top' }, el('span', { text: t.ticketNumber }), statusBadge(t.status)),
      el('div', { class: 'tc-title', text: t.subject }),
      el('div', { class: 'tc-bottom' },
        el('span', { class: 'person' }, avatar(isStaff ? t.customerName : (t.assignedAgentName || t.customerName), true),
          isStaff ? t.customerName : (t.assignedAgentName || 'Unassigned')),
        el('span', { title: formatDateTime(t.updatedAt), text: relativeTime(t.updatedAt) }))));
    const list = el('div', { class: 'board-cards' }, ...(cards.length ? cards : [el('div', { class: 'board-empty', text: 'Nothing here' })]));
    stagger(list.children);
    const more = totalItems > items.length
      ? el('a', { class: 'board-more', href: `/app/tickets.html?statuses=${encodeURIComponent(column.statuses)}` }, `View all ${totalItems}`) : null;
    return el('section', { class: 'board-col', 'aria-label': column.title },
      el('div', { class: 'board-col-head' }, el('span', { class: `dot dot-${column.colour}` }), column.title,
        el('span', { class: 'chip-count', text: String(totalItems) })),
      list, more);
  });
  body.replaceChildren(el('div', { class: 'board' }, ...nodes));
}

// ---------------- view switching ----------------
function applyView() {
  const board = state.view === 'board';
  viewList.classList.toggle('active', !board);
  viewBoard.classList.toggle('active', board);
  chipsBox.classList.toggle('hidden', board);
  fStatus.classList.toggle('hidden', board);
  fSort.classList.toggle('hidden', board);
}

function setView(view) {
  if (state.view === view) return;
  state.view = view;
  try { localStorage.setItem('sd-ticket-view', view); } catch { /* ignore */ }
  applyView();
  load();
}
viewList.addEventListener('click', () => setView('list'));
viewBoard.addEventListener('click', () => setView('board'));

// ---------------- filters ----------------
function onFilterChange() {
  state.page = 0;
  state.q = fSearch.value.trim();
  state.statuses = fStatus.value;
  state.priority = fPriority.value;
  state.categoryId = fCategory.value;
  state.agent = fAgent.value;
  state.sort = fSort.value;
  renderChips();
  load();
}

fSearch.addEventListener('input', debounce(onFilterChange, 350));
[fStatus, fPriority, fCategory, fAgent, fSort].forEach((select) => select.addEventListener('change', onFilterChange));
document.getElementById('f-clear').addEventListener('click', () => {
  fSearch.value = '';
  fStatus.value = '';
  fPriority.value = '';
  fCategory.value = '';
  fAgent.value = '';
  fSort.value = 'createdAt:desc';
  onFilterChange();
});

// "/" jumps to the search box (like many web apps)
document.addEventListener('keydown', (event) => {
  const typing = /^(INPUT|TEXTAREA|SELECT)$/.test(document.activeElement?.tagName || '');
  if (event.key === '/' && !typing && !event.ctrlKey && !event.metaKey) {
    event.preventDefault();
    fSearch.focus();
  }
});

// keep the list fresh while the tab is visible
setInterval(() => {
  if (!document.hidden) { load({ silent: true }); loadCounts(); }
}, AUTO_REFRESH_MS);

renderChips();
applyView();
await Promise.all([loadFilterOptions(), loadCounts()]);
await load();
