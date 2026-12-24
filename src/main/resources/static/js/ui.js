// Small UI helpers shared by every page. User-supplied text is ALWAYS inserted with textContent
// (never innerHTML), which prevents cross-site scripting (XSS).

export function el(tag, attrs = {}, ...children) {
  const node = document.createElement(tag);
  for (const [key, value] of Object.entries(attrs)) {
    if (value === false || value == null) continue;
    if (key === 'class') node.className = value;
    else if (key === 'text') node.textContent = value;
    else if (key.startsWith('on') && typeof value === 'function') node.addEventListener(key.slice(2).toLowerCase(), value);
    else if (value === true) node.setAttribute(key, '');
    else node.setAttribute(key, value);
  }
  for (const child of children.flat()) {
    if (child == null || child === false) continue;
    node.append(child.nodeType ? child : document.createTextNode(String(child)));
  }
  return node;
}

// Static, trusted SVG markup only (no user data ever goes through innerHTML).
const ICONS = {
  logo: '<path d="M9 11a3 3 0 0 1 3-3h8a3 3 0 0 1 3 3v6a3 3 0 0 1-3 3h-4l-4 3.5V20h0a3 3 0 0 1-3-3z" fill="currentColor"/>',
  grid: '<rect x="3" y="3" width="7" height="7" rx="1"/><rect x="14" y="3" width="7" height="7" rx="1"/><rect x="3" y="14" width="7" height="7" rx="1"/><rect x="14" y="14" width="7" height="7" rx="1"/>',
  inbox: '<path d="M22 12h-6l-2 3h-4l-2-3H2"/><path d="M5.5 5h13l3.5 7v6a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2v-6z"/>',
  plus: '<path d="M12 5v14M5 12h14"/>',
  users: '<path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75"/>',
  tag: '<path d="M20.6 13.4 13.4 20.6a2 2 0 0 1-2.8 0L2 12V2h10l8.6 8.6a2 2 0 0 1 0 2.8z"/><circle cx="7" cy="7" r="1.5"/>',
  menu: '<path d="M3 6h18M3 12h18M3 18h18"/>',
  check: '<path d="M20 6 9 17l-5-5"/>',
  shield: '<path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/>',
  chart: '<path d="M18 20V10M12 20V4M6 20v-6"/>',
  alert: '<circle cx="12" cy="12" r="10"/><path d="M12 8v4M12 16h.01"/>',
  clipboard: '<rect x="8" y="2" width="8" height="4" rx="1"/><path d="M16 4h2a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2"/>',
  eye: '<path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/>',
  'eye-off': '<path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24"/><path d="M1 1l22 22"/>',
  activity: '<polyline points="22 12 18 12 15 21 9 3 6 12 2 12"/>',
  'check-circle': '<path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/>',
  clock: '<circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/>',
  layers: '<polygon points="12 2 2 7 12 12 22 7 12 2"/><polyline points="2 17 12 22 22 17"/><polyline points="2 12 12 17 22 12"/>',
  message: '<path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>',
  pause: '<circle cx="12" cy="12" r="10"/><line x1="10" y1="15" x2="10" y2="9"/><line x1="14" y1="15" x2="14" y2="9"/>',
  zap: '<polygon points="13 2 3 14 12 14 11 22 21 10 12 10 13 2"/>',
  lock: '<rect x="3" y="11" width="18" height="11" rx="2" ry="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/>',
  sun: '<circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M6.34 17.66l-1.41 1.41M19.07 4.93l-1.41 1.41"/>',
  moon: '<path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/>',
  search: '<circle cx="11" cy="11" r="8"/><path d="M21 21l-4.35-4.35"/>',
  refresh: '<path d="M23 4v6h-6"/><path d="M20.49 15a9 9 0 1 1-2.12-9.36L23 10"/>',
  list: '<path d="M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01"/>',
  columns: '<rect x="3" y="3" width="7" height="18" rx="1"/><rect x="14" y="3" width="7" height="12" rx="1"/>',
  arrow: '<path d="M5 12h14M12 5l7 7-7 7"/>',
  'arrow-left': '<path d="M19 12H5M12 19l-7-7 7-7"/>',
  user: '<path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/>',
  key: '<path d="M21 2l-2 2m-7.61 7.61a5.5 5.5 0 1 1-7.78 7.78 5.5 5.5 0 0 1 7.78-7.78zm0 0L15.5 7.5m0 0l3 3L22 7l-3-3m-3.5 3.5L19 4"/>',
  logout: '<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4M16 17l5-5-5-5M21 12H9"/>'
};

export function icon(name, size = 20) {
  const wrapper = document.createElement('span');
  const filled = name === 'logo';
  wrapper.innerHTML = `<svg xmlns="http://www.w3.org/2000/svg" width="${size}" height="${size}" viewBox="${filled ? '0 0 32 32' : '0 0 24 24'}" fill="${filled ? 'currentColor' : 'none'}" stroke="${filled ? 'none' : 'currentColor'}" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${ICONS[name] || ''}</svg>`;
  return wrapper.firstChild;
}

// ---------- Toasts ----------
export function toast(message, type = 'info') {
  let container = document.getElementById('toast-container');
  if (!container) {
    container = el('div', { id: 'toast-container', class: 'toast-container', 'aria-live': 'polite' });
    document.body.append(container);
  }
  const node = el('div', { class: `toast toast-${type}`, role: 'status', text: message });
  container.append(node);
  setTimeout(() => node.remove(), 4000);
}

// ---------- Buttons ----------
export function setLoading(button, loading, loadingText = 'Please wait...') {
  if (loading) {
    button.dataset.label = button.textContent;
    button.disabled = true;
    button.replaceChildren(el('span', { class: 'spinner', 'aria-hidden': 'true' }), loadingText);
  } else {
    button.disabled = false;
    button.textContent = button.dataset.label || button.textContent;
  }
}

// ---------- Form errors ----------
export function clearFormErrors(form) {
  form.querySelectorAll('.field-error').forEach((n) => n.remove());
  form.querySelectorAll('.is-invalid').forEach((n) => {
    n.classList.remove('is-invalid');
    n.removeAttribute('aria-invalid');
    n.removeAttribute('aria-describedby');
  });
  const banner = form.querySelector('[data-form-error]');
  if (banner) {
    banner.textContent = '';
    banner.classList.add('hidden');
  }
}

export function setFieldError(form, name, message) {
  const input = form.elements[name];
  if (!input) return false;
  const field = input.closest('.field');
  if (!field || field.querySelector('.field-error')) return true; // keep the first message only
  const error = el('p', { class: 'field-error', id: `${name}-error`, role: 'alert', text: message });
  input.classList.add('is-invalid');
  input.setAttribute('aria-invalid', 'true');
  input.setAttribute('aria-describedby', error.id);
  field.append(error);
  return true;
}

export function showFormError(form, message) {
  const banner = form.querySelector('[data-form-error]');
  if (!banner) return toast(message, 'error');
  banner.textContent = message;
  banner.classList.remove('hidden');
}

/** Shows server-side validation errors next to their fields; falls back to a banner. */
export function applyApiError(form, error) {
  let mapped = 0;
  for (const item of error.errors || []) {
    if (setFieldError(form, item.field, item.message)) mapped += 1;
  }
  if (mapped === 0) showFormError(form, error.message);
  else if (!error.errors?.length) showFormError(form, error.message);
}

// ---------- Page states ----------
export function renderLoading(container, lines = 3) {
  container.replaceChildren(
    ...Array.from({ length: lines }, (_, i) => el('div', { class: `skeleton ${i === 0 ? 'w-60' : i === 1 ? 'w-80' : ''}` }))
  );
}

export function renderEmpty(container, title, message, iconName = 'clipboard') {
  container.replaceChildren(
    el('div', { class: 'state' },
      el('span', { class: 'state-icon' }, icon(iconName, 28)),
      el('h3', { text: title }),
      el('p', { text: message }))
  );
}

export function renderError(container, message, onRetry) {
  const children = [
    el('span', { class: 'state-icon is-error' }, icon('alert', 28)),
    el('h3', { text: 'Something went wrong' }),
    el('p', { text: message })
  ];
  if (onRetry) children.push(el('button', { class: 'btn btn-secondary btn-sm', type: 'button', onclick: onRetry, text: 'Try again' }));
  container.replaceChildren(el('div', { class: 'state' }, ...children));
}

export function formatDateTime(iso) {
  if (!iso) return '-';
  return new Date(iso).toLocaleString(undefined, { dateStyle: 'medium', timeStyle: 'short' });
}

/** Delays a function until the user stops typing (used by search boxes). */
export function debounce(fn, delay = 300) {
  let timer;
  return (...args) => {
    clearTimeout(timer);
    timer = setTimeout(() => fn(...args), delay);
  };
}

/** "Alice Admin" -> "AA" */
export function initials(name) {
  return String(name || '?').split(/\s+/).filter(Boolean).slice(0, 2)
    .map((part) => part[0].toUpperCase()).join('') || '?';
}

// ---------- Password fields: show/hide eye button (+ live rules for "new password" fields) ----------
const PASSWORD_RULES = [
  { label: '8+ characters', test: (v) => v.length >= 8 && v.length <= 72 },
  { label: 'A letter', test: (v) => /[A-Za-z]/.test(v) },
  { label: 'A number', test: (v) => /\d/.test(v) }
];

function attachPasswordRules(input, wrapper) {
  const field = wrapper.closest('.field');
  field?.querySelector('.field-hint')?.remove(); // the live list replaces the static hint
  const items = PASSWORD_RULES.map((rule) => el('li', { text: rule.label }));
  const list = el('ul', { class: 'password-rules', 'aria-label': 'Password requirements' }, ...items);
  wrapper.after(list);
  const update = () => PASSWORD_RULES.forEach((rule, i) => items[i].classList.toggle('met', rule.test(input.value)));
  input.addEventListener('input', update);
  update();
}

/** Adds an eye button to every password input on the page. Safe to call more than once. */
export function enhancePasswordFields(root = document) {
  root.querySelectorAll('input[type="password"]').forEach((input) => {
    if (input.closest('.password-field')) return;

    const wrapper = el('div', { class: 'password-field' });
    input.replaceWith(wrapper);
    wrapper.append(input);

    const button = el('button', {
      type: 'button', class: 'password-toggle', 'aria-label': 'Show password',
      'aria-pressed': 'false', title: 'Show password'
    }, icon('eye', 18));
    button.addEventListener('click', () => {
      const reveal = input.type === 'password';
      input.type = reveal ? 'text' : 'password';
      button.replaceChildren(icon(reveal ? 'eye-off' : 'eye', 18));
      button.setAttribute('aria-pressed', String(reveal));
      const label = reveal ? 'Hide password' : 'Show password';
      button.setAttribute('aria-label', label);
      button.setAttribute('title', label);
    });
    wrapper.append(button);

    if (input.hasAttribute('data-rules')) attachPasswordRules(input, wrapper);
  });
}

enhancePasswordFields(); // module scripts run after the page is parsed, so all password inputs exist

// ---------- Theme ----------
export function currentTheme() {
  return document.documentElement.getAttribute('data-theme') === 'dark' ? 'dark' : 'light';
}

export function toggleTheme() {
  const next = currentTheme() === 'dark' ? 'light' : 'dark';
  document.documentElement.setAttribute('data-theme', next);
  try { localStorage.setItem('sd-theme', next); } catch { /* ignore */ }
  document.dispatchEvent(new CustomEvent('themechange'));
  return next;
}

/** A round button that flips light/dark. Its icon follows the current theme. */
export function themeToggleButton() {
  const button = el('button', { class: 'icon-btn', type: 'button' });
  const sync = () => {
    const dark = currentTheme() === 'dark';
    button.replaceChildren(icon(dark ? 'sun' : 'moon', 19));
    button.setAttribute('aria-label', dark ? 'Switch to light mode' : 'Switch to dark mode');
    button.setAttribute('title', dark ? 'Switch to light mode' : 'Switch to dark mode');
  };
  button.addEventListener('click', () => toggleTheme());
  document.addEventListener('themechange', sync);
  sync();
  return button;
}

// ---------- Small display helpers ----------
const AVATAR_COLOURS = 8;

/** The same name always gets the same colour (class av-0 ... av-7). */
export function avatarClass(name) {
  let hash = 0;
  for (const ch of String(name || '')) hash = (hash * 31 + ch.charCodeAt(0)) >>> 0;
  return `av-${hash % AVATAR_COLOURS}`;
}

export function avatar(name, small = false) {
  return el('span', { class: `avatar ${small ? 'avatar-sm ' : ''}${avatarClass(name)}`, text: initials(name), title: name });
}

/** "just now", "5 min ago", "3 h ago", "2 d ago", or a date for older items. */
export function relativeTime(iso) {
  if (!iso) return '-';
  const seconds = Math.round((Date.now() - new Date(iso).getTime()) / 1000);
  if (seconds < 45) return 'just now';
  const minutes = Math.round(seconds / 60);
  if (minutes < 60) return `${minutes} min ago`;
  const hours = Math.round(minutes / 60);
  if (hours < 24) return `${hours} h ago`;
  const days = Math.round(hours / 24);
  if (days < 7) return `${days} d ago`;
  return new Date(iso).toLocaleDateString(undefined, { dateStyle: 'medium' });
}

/** Counts a number up from 0 (or from its previous value) so changes feel alive. */
export function countUp(node, target, duration = 900) {
  const start = Number(node.dataset.value || 0);
  node.dataset.value = String(target);
  const reduce = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  if (reduce || start === target) {
    node.textContent = String(target);
    return;
  }
  const t0 = performance.now();
  const step = (now) => {
    const progress = Math.min((now - t0) / duration, 1);
    const eased = 1 - Math.pow(1 - progress, 3);
    node.textContent = String(Math.round(start + (target - start) * eased));
    if (progress < 1) requestAnimationFrame(step);
  };
  requestAnimationFrame(step);
}

/** Gives each element a growing animation delay (--i) for a staggered entrance. */
export function stagger(nodes) {
  Array.from(nodes).forEach((node, index) => node.style.setProperty('--i', String(index)));
}

// Pages without the app shell (landing, sign in...) can drop in a theme switch with <span data-theme-toggle></span>
document.querySelectorAll('[data-theme-toggle]').forEach((slot) => slot.replaceChildren(themeToggleButton()));
