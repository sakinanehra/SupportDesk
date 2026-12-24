import { api } from '/js/api.js';
import { ROLE_LABELS, requireAuth } from '/js/auth.js';
import { describeEvent, STATUS_GROUPS } from '/js/badges.js';
import { renderDonut } from '/js/charts.js';
import { renderAppShell } from '/js/layout.js';
import {
  countUp, el, formatDateTime, icon, relativeTime, renderEmpty, renderError, renderLoading, stagger, toast
} from '/js/ui.js';

const user = await requireAuth();
renderAppShell(user, { active: 'dashboard', title: 'Dashboard' });

const REFRESH_MS = 30000;
const ticketsLink = (statuses) => `/app/tickets.html?statuses=${encodeURIComponent(statuses)}`;

// ---------------- hero banner ----------------
const hour = new Date().getHours();
const greeting = hour < 12 ? 'Good morning' : hour < 18 ? 'Good afternoon' : 'Good evening';
document.getElementById('hero-date').textContent =
  new Date().toLocaleDateString(undefined, { weekday: 'long', day: 'numeric', month: 'long' });
document.getElementById('hero-title').textContent = `${greeting}, ${user.name.split(' ')[0]}`;
document.getElementById('hero-sub').textContent =
  `You are signed in as ${ROLE_LABELS[user.role]} at ${user.companyName}.`;

const heroActions = {
  COMPANY_ADMIN: [['View all tickets', '/app/tickets.html', 'btn-light'], ['Add team member', '/app/users.html', 'btn-glass']],
  SUPPORT_AGENT: [['Open my tickets', '/app/tickets.html', 'btn-light']],
  CUSTOMER: [['Create a ticket', '/app/ticket-new.html', 'btn-light'], ['My tickets', '/app/tickets.html', 'btn-glass']]
}[user.role];
document.getElementById('hero-actions').replaceChildren(...heroActions.map(([label, href, cls]) =>
  el('a', { class: `btn ${cls}`, href }, label, icon('arrow', 16))));

function heroSentence(data) {
  const plural = (n, word) => `${n} ${word}${n === 1 ? '' : 's'}`;
  if (data.total === 0) {
    return user.role === 'CUSTOMER' ? 'You have no tickets yet. Create one whenever you need help.'
      : user.role === 'COMPANY_ADMIN' ? 'No tickets yet. Share your customer registration link below to get started.'
        : 'No tickets are assigned to you right now.';
  }
  if (user.role === 'CUSTOMER') {
    return `You have ${plural(data.open + data.inProgress, 'active ticket')}${data.pending ? `, and ${plural(data.pending, 'ticket')} waiting for your reply` : ''}.`;
  }
  return `${plural(data.open, 'ticket')} waiting to start, ${data.inProgress} in progress${data.pending ? `, ${data.pending} waiting on customers` : ''}.`;
}

// ---------------- statistics ----------------
const statsBox = document.getElementById('stats');
const STAT_DEFS = [
  { key: 'total', label: 'Total tickets', icon: 'layers', cls: '', href: () => '/app/tickets.html' },
  { key: 'open', label: 'Open', icon: 'inbox', cls: 'stat-open', href: () => ticketsLink(STATUS_GROUPS.open) },
  { key: 'inProgress', label: 'In progress', icon: 'zap', cls: 'stat-progress', href: () => ticketsLink(STATUS_GROUPS.inProgress) },
  { key: 'pending', label: 'Pending customer', icon: 'clock', cls: 'stat-pending', href: () => ticketsLink(STATUS_GROUPS.pending) },
  { key: 'resolved', label: 'Resolved', icon: 'check-circle', cls: 'stat-resolved', href: () => ticketsLink(STATUS_GROUPS.resolved) }
];
const statNodes = {};

function buildStats() {
  statsBox.replaceChildren(...STAT_DEFS.map((def) => {
    const value = el('div', { class: 'stat-value', text: '0' });
    const bar = el('i');
    statNodes[def.key] = { value, bar };
    return el('a', { class: `stat-card reveal ${def.cls}`, href: def.href() },
      el('div', { class: 'stat-icon' }, icon(def.icon, 21)), value,
      el('div', { class: 'stat-label', text: def.label }), el('div', { class: 'stat-bar' }, bar));
  }));
  stagger(statsBox.children);
}

function updateStats(data) {
  STAT_DEFS.forEach((def) => {
    const amount = data[def.key];
    countUp(statNodes[def.key].value, amount);
    const share = def.key === 'total' ? (amount > 0 ? 100 : 0) : data.total ? Math.round((amount / data.total) * 100) : 0;
    statNodes[def.key].bar.style.setProperty('--w', `${share}%`);
  });
}

// ---------------- chart + activity ----------------
const donutBody = document.getElementById('donut-body');
const activityBody = document.getElementById('activity-body');
let lastChart = '';
let lastActivity = '';

function updateChart(data) {
  const signature = JSON.stringify(data.byStatus);
  if (signature === lastChart) return;
  lastChart = signature;
  if (data.total === 0) {
    renderEmpty(donutBody, 'No tickets to chart yet', 'The chart fills in as soon as the first ticket is created.', 'chart');
    return;
  }
  renderDonut(donutBody, data.byStatus, (status) => { window.location.href = ticketsLink(status); });
}

const EVENT_ICONS = { CREATED: 'plus', STATUS_CHANGED: 'activity', ASSIGNED: 'user', REASSIGNED: 'user' };

function updateActivity(items) {
  const signature = JSON.stringify(items.map((a) => [a.ticketId, a.eventType, a.changedAt]));
  if (signature === lastActivity) {
    // same data: only refresh the relative times ("5 min ago")
    activityBody.querySelectorAll('[data-time]').forEach((node) => { node.textContent = relativeTime(node.dataset.time); });
    return;
  }
  lastActivity = signature;
  if (items.length === 0) {
    const text = user.role === 'CUSTOMER' ? 'Create a ticket and its updates will show up here.'
      : 'Ticket activity will appear here as tickets are created and handled.';
    renderEmpty(activityBody, 'No activity yet', text, 'activity');
    return;
  }
  const list = el('ul', { class: 'activity-list' }, ...items.map((a) =>
    el('li', {},
      el('span', { class: `activity-dot ev-${a.eventType}` }, icon(EVENT_ICONS[a.eventType] || 'activity', 17)),
      el('div', {},
        el('a', { href: `/app/ticket-detail.html?id=${a.ticketId}`, text: a.ticketNumber }),
        ` ${describeEvent(a)} by ${a.changedByName}`,
        el('div', { class: 'text-muted small', text: a.ticketSubject }),
        el('div', { class: 'activity-time', 'data-time': a.changedAt, title: formatDateTime(a.changedAt), text: relativeTime(a.changedAt) })))));
  activityBody.replaceChildren(list);
  stagger(list.children);
}

// ---------------- workspace + registration link ----------------
const workspaceBody = document.getElementById('workspace-body');
const detail = (label, value) => [el('dt', { text: label }), el('dd', {}, value)];

async function loadWorkspace() {
  renderLoading(workspaceBody);
  try {
    const { data: company } = await api.get('/api/companies/me');
    workspaceBody.replaceChildren(el('dl', { class: 'details' },
      ...detail('Company', company.name),
      ...detail('Workspace URL', company.slug),
      ...detail('Contact email', company.email),
      ...detail('Status', el('span', { class: `badge badge-dot ${company.status === 'ACTIVE' ? 'badge-success' : 'badge-danger'}`, text: company.status })),
      ...detail('Created', formatDateTime(company.createdAt))));
    if (user.role === 'COMPANY_ADMIN') showRegistrationLink(company.slug);
  } catch (error) {
    renderError(workspaceBody, error.message, loadWorkspace);
  }
}

function showRegistrationLink(slug) {
  const url = `${window.location.origin}/register.html?company=${encodeURIComponent(slug)}`;
  const input = el('input', { class: 'input', type: 'text', readonly: true, value: url, 'aria-label': 'Customer registration link' });
  const button = el('button', {
    class: 'btn btn-secondary', type: 'button',
    onclick: async () => {
      try {
        await navigator.clipboard.writeText(url);
        toast('Registration link copied', 'success');
      } catch {
        input.select();
        toast('Press Ctrl+C to copy the selected link', 'info');
      }
    }
  }, icon('clipboard', 16), 'Copy link');
  document.getElementById('link-body').replaceChildren(
    el('p', { class: 'text-muted', text: 'Share this link so customers can create an account in your support portal.' }),
    el('div', { class: 'copy-field' }, input, button));
  document.getElementById('link-card').classList.remove('hidden');
}

// ---------------- live refresh ----------------
const livePill = document.getElementById('live-pill');
const updatedAt = document.getElementById('updated-at');
const refreshBtn = document.getElementById('refresh-btn');
refreshBtn.replaceChildren(icon('refresh', 18));
let lastUpdate = Date.now();
let busy = false;

async function refresh({ manual = false } = {}) {
  if (busy) return;
  busy = true;
  refreshBtn.firstChild.classList.add('spin');
  try {
    const [summary, activity] = await Promise.all([
      api.get('/api/dashboard/summary'),
      api.get('/api/dashboard/recent-activity?limit=8')
    ]);
    document.getElementById('hero-sub').textContent = heroSentence(summary.data);
    updateStats(summary.data);
    updateChart(summary.data);
    updateActivity(activity.data);
    lastUpdate = Date.now();
    livePill.classList.remove('paused');
    livePill.lastChild.textContent = 'Live';
    if (manual) toast('Dashboard refreshed', 'success');
  } catch (error) {
    livePill.classList.add('paused');
    livePill.lastChild.textContent = 'Offline';
    if (manual || !statNodes.total.value.dataset.value) renderError(statsBox, error.message, () => { buildStats(); refresh(); });
  } finally {
    busy = false;
    refreshBtn.firstChild.classList.remove('spin');
    tickClock();
  }
}

function tickClock() {
  const seconds = Math.round((Date.now() - lastUpdate) / 1000);
  updatedAt.textContent = seconds < 5 ? 'Updated just now' : seconds < 60 ? `Updated ${seconds}s ago` : `Updated ${relativeTime(new Date(lastUpdate).toISOString())}`;
}

refreshBtn.addEventListener('click', () => refresh({ manual: true }));
setInterval(tickClock, 5000);
setInterval(() => { if (!document.hidden) refresh(); }, REFRESH_MS);
document.addEventListener('visibilitychange', () => { if (!document.hidden && Date.now() - lastUpdate > 15000) refresh(); });

// ---------------- start ----------------
stagger(document.querySelectorAll('.page-reveal'));
buildStats();
renderLoading(donutBody, 4);
renderLoading(activityBody, 4);
await Promise.all([refresh(), loadWorkspace()]);
