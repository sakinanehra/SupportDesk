import { api } from './api.js';
import { statusLabel } from './badges.js';
import { debounce, el, icon } from './ui.js';

let overlay = null;

/**
 * Command palette (Ctrl+K / Cmd+K): jump to pages, run actions and search tickets from anywhere.
 * actions: [{ label, hint?, icon, keywords?, run() }]
 */
export function initPalette(actions) {
  document.addEventListener('keydown', (event) => {
    const isShortcut = (event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k';
    if (isShortcut) {
      event.preventDefault();
      overlay ? close() : open(actions);
    }
  });
  return () => open(actions);
}

function close() {
  if (!overlay) return;
  overlay.remove();
  overlay = null;
  document.body.style.removeProperty('overflow');
}

function open(actions) {
  if (overlay) return;
  const previouslyFocused = document.activeElement;
  let results = [];
  let active = 0;
  let searchCounter = 0;

  const input = el('input', {
    class: 'palette-input', type: 'text', placeholder: 'Search pages and tickets...',
    'aria-label': 'Search pages and tickets', autocomplete: 'off', spellcheck: 'false'
  });
  const list = el('div', { class: 'palette-list', role: 'listbox' });
  const panel = el('div', { class: 'palette', role: 'dialog', 'aria-modal': 'true', 'aria-label': 'Command palette' },
    el('div', { class: 'palette-input-row' }, icon('search', 20), input, el('span', { class: 'kbd', text: 'Esc' })),
    list,
    el('div', { class: 'palette-foot' },
      el('span', {}, el('span', { class: 'kbd', text: 'Up' }), ' ', el('span', { class: 'kbd', text: 'Down' }), ' to move'),
      el('span', {}, el('span', { class: 'kbd', text: 'Enter' }), ' to open'),
      el('span', {}, 'Type a ticket number or subject to search tickets')));

  overlay = el('div', { class: 'palette-overlay' }, panel);
  overlay.addEventListener('mousedown', (event) => { if (event.target === overlay) close(); });
  document.body.append(overlay);
  input.focus();

  const finish = () => {
    close();
    previouslyFocused?.focus?.();
  };

  function render() {
    if (results.length === 0) {
      list.replaceChildren(el('div', { class: 'palette-empty', text: 'Nothing found. Try another word.' }));
      return;
    }
    const nodes = [];
    let lastGroup = null;
    results.forEach((item, index) => {
      if (item.group !== lastGroup) {
        nodes.push(el('div', { class: 'palette-group', text: item.group }));
        lastGroup = item.group;
      }
      const row = el('button', { class: `palette-item${index === active ? ' active' : ''}`, type: 'button', role: 'option' },
        el('span', { class: 'pi-icon' }, icon(item.icon || 'arrow', 17)),
        el('span', { class: 'pi-text' }, el('strong', { text: item.label }), item.hint ? el('span', { text: item.hint }) : null));
      row.addEventListener('mouseenter', () => { active = index; highlight(); });
      row.addEventListener('click', () => { finish(); item.run(); });
      nodes.push(row);
    });
    list.replaceChildren(...nodes);
  }

  function highlight() {
    const rows = list.querySelectorAll('.palette-item');
    rows.forEach((row, index) => row.classList.toggle('active', index === active));
    rows[active]?.scrollIntoView({ block: 'nearest' });
  }

  function staticMatches(query) {
    const q = query.trim().toLowerCase();
    return actions
      .filter((a) => !q || `${a.label} ${a.keywords || ''}`.toLowerCase().includes(q))
      .map((a) => ({ ...a, group: a.group || 'Go to' }));
  }

  const searchTickets = debounce(async (query) => {
    const current = ++searchCounter;
    try {
      const { data } = await api.get(`/api/tickets?q=${encodeURIComponent(query)}&size=6`);
      if (current !== searchCounter || !overlay) return;
      const tickets = data.items.map((t) => ({
        group: 'Tickets',
        label: `${t.ticketNumber} · ${t.subject}`,
        hint: `${statusLabel(t.status)} · ${t.categoryName}`,
        icon: 'inbox',
        run: () => { window.location.href = `/app/ticket-detail.html?id=${t.id}`; }
      }));
      results = [...staticMatches(input.value), ...tickets];
      active = Math.min(active, Math.max(results.length - 1, 0));
      render();
    } catch {
      // searching is a convenience; ignore network errors
    }
  }, 250);

  function refresh() {
    results = staticMatches(input.value);
    active = 0;
    render();
    if (input.value.trim().length >= 2) searchTickets(input.value.trim());
  }

  input.addEventListener('input', refresh);
  input.addEventListener('keydown', (event) => {
    if (event.key === 'Escape') { event.preventDefault(); finish(); }
    else if (event.key === 'ArrowDown') { event.preventDefault(); active = (active + 1) % Math.max(results.length, 1); highlight(); }
    else if (event.key === 'ArrowUp') { event.preventDefault(); active = (active - 1 + results.length) % Math.max(results.length, 1); highlight(); }
    else if (event.key === 'Enter') { event.preventDefault(); const item = results[active]; if (item) { finish(); item.run(); } }
  });

  refresh();
}
