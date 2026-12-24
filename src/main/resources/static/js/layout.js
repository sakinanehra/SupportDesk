import { initPalette } from './palette.js';
import { avatar, el, icon, themeToggleButton, toggleTheme } from './ui.js';
import { ROLE_LABELS, signOut } from './auth.js';

const DASHBOARD = { key: 'dashboard', label: 'Dashboard', href: '/app/dashboard.html', icon: 'grid' };

const NAVIGATION = {
  COMPANY_ADMIN: [
    DASHBOARD,
    { key: 'tickets', label: 'All tickets', href: '/app/tickets.html', icon: 'inbox' },
    { key: 'team', label: 'Team', href: '/app/users.html', icon: 'users' },
    { key: 'categories', label: 'Categories', href: '/app/categories.html', icon: 'tag' }
  ],
  SUPPORT_AGENT: [
    DASHBOARD,
    { key: 'tickets', label: 'Assigned tickets', href: '/app/tickets.html', icon: 'inbox' }
  ],
  CUSTOMER: [
    DASHBOARD,
    { key: 'tickets', label: 'My tickets', href: '/app/tickets.html', icon: 'inbox' },
    { key: 'new-ticket', label: 'New ticket', href: '/app/ticket-new.html', icon: 'plus' }
  ]
};

const isMac = /Mac|iPhone|iPad/.test(navigator.platform || '');
const SHORTCUT = isMac ? '\u2318 K' : 'Ctrl K';

let openPalette = () => {};

function renderSidebar(user, activeKey) {
  const items = (NAVIGATION[user.role] || [DASHBOARD]).map((item) =>
    el('li', {}, el('a', { class: `nav-item${item.key === activeKey ? ' active' : ''}`, href: item.href,
      'aria-current': item.key === activeKey ? 'page' : false }, icon(item.icon), item.label)));

  const hint = el('button', { class: 'sidebar-hint', type: 'button' },
    el('span', { text: 'Quick search' }), el('span', { class: 'kbd', text: SHORTCUT }));
  hint.addEventListener('click', () => openPalette());

  return [
    el('div', { class: 'sidebar-brand' }, el('a', { class: 'brand', href: '/app/dashboard.html' },
      el('span', { class: 'brand-mark' }, icon('logo', 20)), el('span', { text: 'SupportDesk' }))),
    el('div', { class: 'sidebar-company' }, el('span', { text: 'Workspace' }), el('strong', { text: user.companyName })),
    el('nav', { 'aria-label': 'Main navigation' }, el('ul', { class: 'nav' }, ...items)),
    hint,
    el('div', { class: 'sidebar-user' },
      avatar(user.name, true),
      el('div', {}, el('strong', { text: user.name }), el('span', { text: ROLE_LABELS[user.role] || user.role })))
  ];
}

function renderTopbar(user, title) {
  const menu = el('div', { class: 'user-dropdown hidden', id: 'user-dropdown' },
    el('div', { class: 'dropdown-header' }, el('strong', { text: user.name }), el('span', { text: user.email })),
    el('a', { class: 'dropdown-item', href: '/change-password.html', text: 'Change password' }),
    el('button', { class: 'dropdown-item', type: 'button', id: 'sign-out-btn', text: 'Sign out' }));

  const button = el('button', { class: 'user-menu-button', type: 'button', 'aria-haspopup': 'true', 'aria-expanded': 'false', id: 'user-menu-btn' },
    avatar(user.name),
    el('span', { class: 'user-meta' }, el('strong', { text: user.name }), el('span', { text: ROLE_LABELS[user.role] || user.role })));

  const search = el('button', { class: 'search-trigger', type: 'button', id: 'search-trigger', 'aria-label': 'Open quick search' },
    icon('search', 17), el('span', { class: 'st-text', text: 'Search tickets and pages' }), el('span', { class: 'kbd', text: SHORTCUT }));
  search.addEventListener('click', () => openPalette());

  return [
    el('button', { class: 'icon-btn menu-toggle', type: 'button', id: 'menu-toggle', 'aria-label': 'Open navigation menu' }, icon('menu')),
    el('h1', { class: 'topbar-title', text: title }),
    el('div', { class: 'topbar-spacer' }),
    search,
    themeToggleButton(),
    el('div', { class: 'user-menu' }, button, menu)
  ];
}

/** Fills the #sidebar and #topbar placeholders, wires up menus, and starts the command palette. */
export function renderAppShell(user, { active, title }) {
  document.getElementById('sidebar').replaceChildren(...renderSidebar(user, active));
  document.getElementById('topbar').replaceChildren(...renderTopbar(user, title));
  document.title = `${title} \u00b7 SupportDesk`;

  const go = (href) => () => { window.location.href = href; };
  const actions = [
    ...(NAVIGATION[user.role] || [DASHBOARD]).map((item) => ({ label: item.label, icon: item.icon, run: go(item.href), keywords: 'page open go' })),
    { group: 'Actions', label: 'Change password', icon: 'key', run: go('/change-password.html'), keywords: 'security' },
    { group: 'Actions', label: 'Switch light / dark theme', icon: 'moon', run: () => toggleTheme(), keywords: 'theme dark light mode appearance' },
    { group: 'Actions', label: 'Sign out', icon: 'logout', run: signOut, keywords: 'logout exit' }
  ];
  openPalette = initPalette(actions);

  const closeSidebar = () => document.body.classList.remove('sidebar-open');
  document.getElementById('menu-toggle').addEventListener('click', () => document.body.classList.toggle('sidebar-open'));
  document.getElementById('sidebar-backdrop').addEventListener('click', closeSidebar);

  const dropdown = document.getElementById('user-dropdown');
  const trigger = document.getElementById('user-menu-btn');
  const setMenu = (open) => {
    dropdown.classList.toggle('hidden', !open);
    trigger.setAttribute('aria-expanded', String(open));
  };
  trigger.addEventListener('click', (event) => {
    event.stopPropagation();
    setMenu(dropdown.classList.contains('hidden'));
  });
  document.addEventListener('click', () => setMenu(false));
  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape') {
      setMenu(false);
      closeSidebar();
    }
  });
  document.getElementById('sign-out-btn').addEventListener('click', signOut);
}
