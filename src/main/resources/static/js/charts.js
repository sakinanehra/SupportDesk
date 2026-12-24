import { STATUS_LABELS } from './badges.js';
import { countUp, el } from './ui.js';

const SVG_NS = 'http://www.w3.org/2000/svg';
const RADIUS = 70;
const CIRCUMFERENCE = 2 * Math.PI * RADIUS;

function svgEl(tag, attrs = {}) {
  const node = document.createElementNS(SVG_NS, tag);
  Object.entries(attrs).forEach(([key, value]) => node.setAttribute(key, value));
  return node;
}

/**
 * Animated donut chart with an interactive legend.
 * counts: { STATUS_NAME: number }. Hovering a legend row or a segment highlights it,
 * and clicking calls onSelect(statusName).
 */
export function renderDonut(container, counts, onSelect) {
  const entries = Object.entries(counts).filter(([, value]) => value > 0);
  const total = entries.reduce((sum, [, value]) => sum + value, 0);

  const donut = el('div', { class: 'donut' });
  const svg = svgEl('svg', { viewBox: '0 0 200 200', role: 'img', 'aria-label': `${total} tickets by status` });
  svg.append(svgEl('circle', { class: 'donut-track', cx: 100, cy: 100, r: RADIUS }));

  const legend = el('ul', { class: 'legend' });
  const segments = new Map();
  const rows = new Map();
  let offset = 0;

  const focus = (status) => {
    donut.classList.toggle('has-focus', Boolean(status));
    segments.forEach((node, key) => node.classList.toggle('is-focus', key === status));
    rows.forEach((node, key) => node.classList.toggle('is-focus', key === status));
  };

  entries.forEach(([status, value]) => {
    const share = value / total;
    const length = Math.max(share * CIRCUMFERENCE - (entries.length > 1 ? 3 : 0), 0.5);

    const segment = svgEl('circle', { class: `donut-seg seg-${status}`, cx: 100, cy: 100, r: RADIUS });
    segment.style.strokeDasharray = `0 ${CIRCUMFERENCE}`;
    segment.style.strokeDashoffset = String(-offset);
    segment.dataset.target = `${length} ${CIRCUMFERENCE - length}`;
    segment.addEventListener('mouseenter', () => focus(status));
    segment.addEventListener('mouseleave', () => focus(null));
    segment.addEventListener('click', () => onSelect && onSelect(status));
    svg.append(segment);
    segments.set(status, segment);
    offset += share * CIRCUMFERENCE;

    const row = el('li', { tabindex: '0', role: 'button', 'aria-label': `${STATUS_LABELS[status] || status}: ${value}` },
      el('span', { class: `dot dot-${status}` }),
      el('span', { class: 'name', text: STATUS_LABELS[status] || status }),
      el('span', { class: 'count', text: String(value) }),
      el('span', { class: 'pct', text: `${Math.round(share * 100)}%` }));
    row.addEventListener('mouseenter', () => focus(status));
    row.addEventListener('mouseleave', () => focus(null));
    row.addEventListener('focus', () => focus(status));
    row.addEventListener('blur', () => focus(null));
    row.addEventListener('click', () => onSelect && onSelect(status));
    row.addEventListener('keydown', (event) => { if (event.key === 'Enter') onSelect && onSelect(status); });
    legend.append(row);
    rows.set(status, row);
  });

  const number = el('b', { text: '0' });
  donut.append(svg, el('div', { class: 'donut-center' }, number, el('span', { text: total === 1 ? 'ticket' : 'tickets' })));
  container.replaceChildren(el('div', { class: 'donut-wrap' }, donut, legend));
  countUp(number, total);

  // two animation frames so the browser paints the empty ring first, then animates to the final size
  requestAnimationFrame(() => requestAnimationFrame(() => {
    segments.forEach((node) => { node.style.strokeDasharray = node.dataset.target; });
  }));
}
