import { api } from '/js/api.js';
import { ROLE_LABELS, requireAuth } from '/js/auth.js';
import { renderAppShell } from '/js/layout.js';
import {
  applyApiError, avatar, clearFormErrors, debounce, el, formatDateTime, relativeTime, renderEmpty, renderError,
  renderLoading, setLoading, stagger, toast
} from '/js/ui.js';
import { emailRule, required, validateForm } from '/js/validators.js';

const user = await requireAuth();
renderAppShell(user, { active: 'team', title: 'Team' });

if (user.role !== 'COMPANY_ADMIN') {
  document.querySelector('.content').replaceChildren(
    el('div', { class: 'alert alert-error', text: 'Only company admins can manage the team.' }));
} else {
  await init();
}

async function init() {
  const state = { page: 0, size: 15, q: '', role: '', status: '' };
  const body = document.getElementById('users-body');
  const pagination = document.getElementById('users-pagination');
  const secretSlot = document.getElementById('secret-slot');
  const addCard = document.getElementById('add-user-card');
  const form = document.getElementById('user-form');

  // ---- show a generated password exactly once ----
  function showSecret(heading, password) {
    const input = el('input', { class: 'input', type: 'text', readonly: true, value: password, 'aria-label': 'Temporary password' });
    secretSlot.replaceChildren(el('div', { class: 'secret-box', role: 'status' },
      el('p', {}, el('strong', { text: heading })),
      el('p', { class: 'small', text: 'Copy this temporary password now. It is shown only once and cannot be retrieved later. The person must change it when they sign in.' }),
      el('div', { class: 'copy-field' }, input,
        el('button', { class: 'btn btn-secondary', type: 'button', text: 'Copy',
          onclick: async () => {
            try { await navigator.clipboard.writeText(password); toast('Password copied', 'success'); }
            catch { input.select(); toast('Press Ctrl+C to copy the selected password', 'info'); }
          } }),
        el('button', { class: 'btn btn-ghost', type: 'button', text: 'Dismiss', onclick: () => secretSlot.replaceChildren() }))));
  }

  // ---- list ----
  let counter = 0;
  async function load() {
    const current = ++counter;
    renderLoading(body, 5);
    pagination.replaceChildren();
    const query = new URLSearchParams({ page: state.page, size: state.size });
    if (state.q) query.set('q', state.q);
    if (state.role) query.set('role', state.role);
    if (state.status) query.set('status', state.status);
    try {
      const { data } = await api.get(`/api/users?${query}`);
      if (current === counter) renderTable(data);
    } catch (error) {
      if (current === counter) renderError(body, error.message, load);
    }
  }

  function renderTable(data) {
    if (data.items.length === 0) {
      renderEmpty(body, 'No team members found', 'Try changing the filters, or add a team member.', 'users');
      return;
    }
    const rows = data.items.map((u) => {
      const self = u.id === user.id;
      const actions = self
        ? [el('span', { class: 'text-muted small', text: 'This is you' })]
        : [
            el('button', { class: 'btn btn-secondary btn-sm', type: 'button',
              text: u.status === 'ACTIVE' ? 'Deactivate' : 'Activate', onclick: () => toggleStatus(u) }),
            el('button', { class: 'btn btn-secondary btn-sm', type: 'button', text: 'Reset password',
              onclick: () => resetPassword(u) })
          ];
      return el('tr', {},
        el('td', {}, el('span', { class: 'person' }, avatar(u.name, true),
          el('span', {}, el('strong', { text: u.name }), u.mustChangePassword
            ? el('div', { class: 'small text-muted', text: 'Must change password' }) : null))),
        el('td', { text: u.email }),
        el('td', {}, el('span', { class: 'badge badge-primary', text: ROLE_LABELS[u.role] || u.role })),
        el('td', {}, el('span', { class: `badge ${u.status === 'ACTIVE' ? 'badge-success' : 'badge-muted'}`,
          text: u.status === 'ACTIVE' ? 'Active' : 'Inactive' })),
        el('td', { title: u.lastLoginAt ? formatDateTime(u.lastLoginAt) : '', text: u.lastLoginAt ? relativeTime(u.lastLoginAt) : 'Never' }),
        el('td', {}, el('div', { class: 'row-actions' }, ...actions)));
    });
    const tbody = el('tbody', {}, ...rows);
    stagger(tbody.children);
    body.replaceChildren(el('div', { class: 'table-wrap' }, el('table', { class: 'table' },
      el('thead', {}, el('tr', {}, ...['Name', 'Email', 'Role', 'Status', 'Last sign-in', 'Actions']
        .map((h) => el('th', { scope: 'col', text: h })))),
      tbody)));

    const from = data.page * data.size + 1;
    const to = data.page * data.size + data.items.length;
    pagination.replaceChildren(
      el('span', { class: 'text-muted small', text: `Showing ${from}-${to} of ${data.totalItems}` }),
      el('div', { class: 'row-actions' },
        el('button', { class: 'btn btn-secondary btn-sm', type: 'button', text: 'Previous', disabled: data.page === 0,
          onclick: () => { state.page -= 1; load(); } }),
        el('span', { class: 'small text-muted', text: `Page ${data.page + 1} of ${data.totalPages}` }),
        el('button', { class: 'btn btn-secondary btn-sm', type: 'button', text: 'Next',
          disabled: data.page + 1 >= data.totalPages, onclick: () => { state.page += 1; load(); } })));
  }

  async function toggleStatus(u) {
    const next = u.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE';
    const verb = next === 'INACTIVE' ? 'deactivate' : 'activate';
    if (!window.confirm(`Do you want to ${verb} ${u.name}?${next === 'INACTIVE' ? ' They will be signed out immediately and cannot sign in.' : ''}`)) return;
    try {
      await api.put(`/api/users/${u.id}`, { name: u.name, status: next });
      toast(`${u.name} was ${next === 'INACTIVE' ? 'deactivated' : 'activated'}`, 'success');
      await load();
    } catch (error) {
      toast(error.message, 'error');
    }
  }

  async function resetPassword(u) {
    if (!window.confirm(`Generate a new temporary password for ${u.name}? Their current password will stop working.`)) return;
    try {
      const { data } = await api.post(`/api/users/${u.id}/reset-password`);
      showSecret(`New temporary password for ${u.name}`, data.temporaryPassword);
      await load();
    } catch (error) {
      toast(error.message, 'error');
    }
  }

  // ---- add team member ----
  document.getElementById('add-user-btn').addEventListener('click', () => {
    addCard.classList.remove('hidden');
    form.elements.name.focus();
  });
  document.getElementById('user-cancel').addEventListener('click', () => {
    clearFormErrors(form);
    form.reset();
    addCard.classList.add('hidden');
  });

  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    if (!validateForm(form, { name: required('Name'), email: emailRule() })) return;
    const button = document.getElementById('user-submit');
    setLoading(button, true, 'Creating...');
    try {
      const { data } = await api.post('/api/users', {
        name: form.elements.name.value.trim(),
        email: form.elements.email.value.trim(),
        role: form.elements.role.value
      });
      showSecret(`${data.user.name} was added. Temporary password:`, data.temporaryPassword);
      form.reset();
      addCard.classList.add('hidden');
      await load();
    } catch (error) {
      clearFormErrors(form);
      applyApiError(form, error);
    } finally {
      setLoading(button, false);
    }
  });

  // ---- filters ----
  const search = document.getElementById('u-search');
  const role = document.getElementById('u-role');
  const status = document.getElementById('u-status');
  const onChange = () => {
    state.page = 0;
    state.q = search.value.trim();
    state.role = role.value;
    state.status = status.value;
    load();
  };
  search.addEventListener('input', debounce(onChange, 350));
  role.addEventListener('change', onChange);
  status.addEventListener('change', onChange);

  await load();
}
