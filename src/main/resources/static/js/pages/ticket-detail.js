import { api, ApiError } from '/js/api.js';
import { ROLE_LABELS, requireAuth } from '/js/auth.js';
import { describeEvent, priorityBadge, statusBadge, statusLabel } from '/js/badges.js';
import { renderAppShell } from '/js/layout.js';
import {
  applyApiError, avatar, clearFormErrors, el, formatDateTime, icon, relativeTime, renderError, renderLoading,
  setFieldError, setLoading, stagger, toast
} from '/js/ui.js';

const user = await requireAuth();
renderAppShell(user, { active: 'tickets', title: 'Ticket' });

const root = document.getElementById('ticket-root');
const ticketId = Number(new URLSearchParams(window.location.search).get('id'));
const isStaff = user.role !== 'CUSTOMER';
const POLL_MS = 15000;

let current = null;       // the ticket as last loaded
let commentCount = 0;     // used to notice new messages

// What the note box means for each target status
const NOTE_RULES = {
  RESOLVED: { label: 'Resolution details (required, visible to the customer)', required: true },
  REOPENED: { label: 'Why are you reopening this ticket? (required)', required: true },
  ESCALATED: { label: 'Escalation note (internal, optional)', required: false },
  PENDING_CUSTOMER: { label: 'Question for the customer (optional, visible to the customer)', required: false },
  IN_PROGRESS: { label: 'Note (optional, visible to the customer)', required: false },
  CLOSED: { label: 'Note (optional, visible to the customer)', required: false }
};

// The happy path shown in the progress stepper
const FLOW = [['OPEN', 'Open'], ['ASSIGNED', 'Assigned'], ['IN_PROGRESS', 'In progress'], ['RESOLVED', 'Resolved'], ['CLOSED', 'Closed']];
const FLOW_INDEX = { OPEN: 0, ASSIGNED: 1, IN_PROGRESS: 2, PENDING_CUSTOMER: 2, ESCALATED: 2, REOPENED: 2, RESOLVED: 3, CLOSED: 4 };

async function fetchAll() {
  const [ticket, comments, history] = await Promise.all([
    api.get(`/api/tickets/${ticketId}`),
    api.get(`/api/tickets/${ticketId}/comments`),
    api.get(`/api/tickets/${ticketId}/history`)
  ]);
  return { ticket: ticket.data, comments: comments.data, history: history.data };
}

async function loadAll() {
  renderLoading(root, 6);
  try {
    const { ticket, comments, history } = await fetchAll();
    document.title = `${ticket.ticketNumber} - SupportDesk`;
    render(ticket, comments, history);
  } catch (error) {
    if (error instanceof ApiError && error.status === 404) {
      renderError(root, 'This ticket does not exist, or you do not have access to it.');
    } else {
      renderError(root, error.message, loadAll);
    }
  }
}

/** Runs an action; on a version conflict reloads the page data so the user sees the latest state. */
async function perform(button, loadingText, action, successMessage) {
  setLoading(button, true, loadingText);
  try {
    await action();
    toast(successMessage, 'success');
    await loadAll();
  } catch (error) {
    setLoading(button, false);
    if (error instanceof ApiError && error.status === 409) {
      toast(error.message, 'error');
      await loadAll();
      return false;
    }
    throw error;
  }
  return true;
}

function render(ticket, comments, history) {
  current = ticket;
  commentCount = comments.length;

  const header = el('div', { class: 'ticket-head' },
    el('div', { class: 'ticket-heading' },
      el('span', { class: 'ticket-number', text: ticket.ticketNumber }),
      statusBadge(ticket.status),
      priorityBadge(ticket.priority),
      el('span', { class: 'text-muted small', title: formatDateTime(ticket.createdAt), text: `Opened ${relativeTime(ticket.createdAt)}` })),
    el('h2', { text: ticket.subject }),
    stepper(ticket));

  const main = el('div', { class: 'stack' }, descriptionCard(ticket), conversationCard(ticket, comments));
  const side = el('div', { class: 'stack' }, detailsCard(ticket));
  if (ticket.canAssign) side.append(assignCard(ticket));
  if (ticket.allowedStatuses.length > 0) side.append(statusCard(ticket));
  side.append(historyCard(history));

  root.replaceChildren(header, el('div', { class: 'detail-grid' }, main, side));
  document.getElementById('thread')?.lastElementChild?.scrollIntoView?.({ block: 'nearest' });
}

// ---------------- progress stepper ----------------
function stepper(ticket) {
  const closed = ticket.status === 'CLOSED';
  const position = FLOW_INDEX[ticket.status] ?? 0;
  return el('ol', { class: 'stepper', 'aria-label': 'Ticket progress' }, ...FLOW.map(([, label], index) => {
    const done = closed || index < position;
    const isCurrent = !closed && index === position;
    return el('li', { class: `step-item${done ? ' done' : ''}${isCurrent ? ' current' : ''}`, 'aria-current': isCurrent ? 'step' : false },
      el('span', { class: 'step-dot' }, done ? icon('check', 15) : String(index + 1)),
      label);
  }));
}

// ---------------- cards ----------------
function card(title, ...children) {
  return el('section', { class: 'card' },
    el('div', { class: 'card-header' }, el('h2', { text: title })),
    el('div', { class: 'card-body' }, ...children));
}

function descriptionCard(ticket) {
  return card('Description', el('p', { class: 'description', text: ticket.description }));
}

function detailsCard(ticket) {
  const row = (label, value) => [el('dt', { text: label }), el('dd', {}, value)];
  return card('Details', el('dl', { class: 'details' },
    ...row('Customer', el('span', { class: 'person' }, avatar(ticket.customerName, true),
      el('span', {}, ticket.customerName, el('div', { class: 'text-muted small', text: ticket.customerEmail })))),
    ...row('Category', ticket.categoryName),
    ...row('Assigned to', ticket.assignedAgentName
      ? el('span', { class: 'person' }, avatar(ticket.assignedAgentName, true), ticket.assignedAgentName)
      : el('span', { class: 'text-muted', text: 'Unassigned' })),
    ...row('Created', formatDateTime(ticket.createdAt)),
    ...row('Last updated', formatDateTime(ticket.updatedAt)),
    ...(ticket.resolvedAt ? row('Resolved', formatDateTime(ticket.resolvedAt)) : []),
    ...(ticket.closedAt ? row('Closed', formatDateTime(ticket.closedAt)) : [])));
}

function assignCard(ticket) {
  const select = el('select', { class: 'input', name: 'agentId', id: 'assign-agent', 'aria-label': 'Agent' },
    el('option', { value: '', text: 'Loading agents...' }));
  const button = el('button', { class: 'btn btn-primary', type: 'submit', text: ticket.assignedAgentId ? 'Reassign' : 'Assign' });
  const form = el('form', { novalidate: true },
    el('div', { 'data-form-error': true, class: 'alert alert-error hidden', role: 'alert' }),
    el('div', { class: 'field' }, el('label', { for: 'assign-agent', text: 'Agent' }), select),
    button);

  api.get('/api/users?role=SUPPORT_AGENT&status=ACTIVE&size=100').then(({ data }) => {
    if (data.items.length === 0) {
      select.replaceChildren(el('option', { value: '', text: 'No active agents' }));
      button.disabled = true;
      form.append(el('p', { class: 'field-hint' }, 'Add an agent on the ',
        el('a', { href: '/app/users.html', text: 'Team page' }), ' first.'));
      return;
    }
    select.replaceChildren(el('option', { value: '', text: 'Select an agent' }),
      ...data.items.map((a) => el('option', { value: String(a.id), text: a.name })));
    if (ticket.assignedAgentId) select.value = String(ticket.assignedAgentId);
  }).catch((error) => {
    select.replaceChildren(el('option', { value: '', text: 'Could not load agents' }));
    toast(error.message, 'error');
  });

  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    clearFormErrors(form);
    if (!select.value) {
      setFieldError(form, 'agentId', 'Please select an agent');
      return;
    }
    try {
      await perform(button, 'Saving...', () => api.patch(`/api/tickets/${ticket.id}/assign`,
        { agentId: Number(select.value), version: ticket.version }), 'Ticket assigned');
    } catch (error) {
      applyApiError(form, error);
    }
  });
  return card('Assignment', form);
}

function statusCard(ticket) {
  const select = el('select', { class: 'input', name: 'status', id: 'status-select', 'aria-label': 'New status' },
    ...ticket.allowedStatuses.map((s) => el('option', { value: s, text: statusLabel(s) })));
  const noteLabel = el('label', { for: 'status-note' });
  const note = el('textarea', { class: 'input', name: 'note', id: 'status-note', maxlength: '2000', rows: '3' });
  const button = el('button', { class: 'btn btn-primary', type: 'submit', text: 'Update status' });
  const form = el('form', { novalidate: true },
    el('div', { 'data-form-error': true, class: 'alert alert-error hidden', role: 'alert' }),
    el('div', { class: 'field' }, el('label', { for: 'status-select', text: 'Change status to' }), select),
    el('div', { class: 'field' }, noteLabel, note),
    button);

  const syncNote = () => {
    const rule = NOTE_RULES[select.value] || { label: 'Note (optional)', required: false };
    noteLabel.textContent = rule.label;
  };
  select.addEventListener('change', syncNote);
  syncNote();

  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    clearFormErrors(form);
    const rule = NOTE_RULES[select.value] || { required: false };
    if (rule.required && !note.value.trim()) {
      setFieldError(form, 'note', 'This field is required');
      note.focus();
      return;
    }
    try {
      await perform(button, 'Saving...', () => api.patch(`/api/tickets/${ticket.id}/status`,
        { status: select.value, version: ticket.version, note: note.value.trim() || null }), 'Status updated');
    } catch (error) {
      applyApiError(form, error);
    }
  });
  return card('Update status', form);
}

function historyCard(history) {
  const list = el('ul', { class: 'timeline' }, ...history.map((h) => el('li', {},
    el('span', { text: describeEvent(h) }),
    el('span', { class: 'when', title: formatDateTime(h.changedAt), text: `${h.changedByName} \u00b7 ${relativeTime(h.changedAt)}` }))));
  stagger(list.children);
  return card('History', list);
}

// ---------------- conversation ----------------
function threadContent(comments) {
  return comments.length === 0
    ? [el('p', { class: 'text-muted', text: 'No messages yet. Start the conversation below.' })]
    : comments.map(commentBubble);
}

function conversationCard(ticket, comments) {
  const thread = el('div', { class: 'thread', id: 'thread', 'aria-live': 'polite' }, ...threadContent(comments));
  const children = [thread];

  if (ticket.canComment) {
    const message = el('textarea', { class: 'input', name: 'message', id: 'comment-message', maxlength: '5000', rows: '4',
      placeholder: isStaff ? 'Write a reply to the customer, or tick "Internal note" for the team only...' : 'Write a message...' });
    const internal = isStaff && ticket.canAddInternalNote
      ? el('input', { type: 'checkbox', id: 'comment-internal', name: 'internal' }) : null;
    const button = el('button', { class: 'btn btn-primary', type: 'submit' }, icon('message', 16), 'Send');
    const form = el('form', { novalidate: true },
      el('div', { 'data-form-error': true, class: 'alert alert-error hidden', role: 'alert' }),
      el('div', { class: 'field' }, el('label', { for: 'comment-message', class: 'sr-only', text: 'Message' }), message),
      internal ? el('div', { class: 'checkbox-row' }, internal,
        el('label', { for: 'comment-internal', text: 'Internal note (hidden from the customer)' })) : null,
      button);

    // Ctrl+Enter sends, like most chat tools
    message.addEventListener('keydown', (event) => {
      if (event.key === 'Enter' && (event.ctrlKey || event.metaKey)) form.requestSubmit();
    });

    form.addEventListener('submit', async (event) => {
      event.preventDefault();
      clearFormErrors(form);
      if (!message.value.trim()) {
        setFieldError(form, 'message', 'Please write a message');
        message.focus();
        return;
      }
      try {
        await perform(button, 'Sending...', () => api.post(`/api/tickets/${ticket.id}/comments`, {
          message: message.value.trim(),
          visibility: internal && internal.checked ? 'INTERNAL' : 'PUBLIC'
        }), 'Message sent');
      } catch (error) {
        applyApiError(form, error);
      }
    });
    children.push(form);
  } else {
    children.push(el('div', { class: 'alert alert-info', text: 'This ticket is closed. No more messages can be added.' }));
  }
  return card('Conversation', ...children);
}

function commentBubble(comment) {
  const internal = comment.visibility === 'INTERNAL';
  const staff = comment.authorRole !== 'CUSTOMER';
  return el('article', { class: `comment${internal ? ' internal' : staff ? ' staff' : ''}` },
    avatar(comment.authorName, true),
    el('div', { class: 'comment-main' },
      el('div', { class: 'comment-meta' },
        el('strong', { text: comment.authorName }),
        el('span', { text: ROLE_LABELS[comment.authorRole] || '' }),
        el('span', { title: formatDateTime(comment.createdAt), text: relativeTime(comment.createdAt) }),
        internal ? el('span', { class: 'badge badge-warning', text: 'Internal note' }) : null),
      el('p', { class: 'comment-body', text: comment.message })));
}

// ---------------- live updates ----------------
function hasUnsentText() {
  return [...root.querySelectorAll('textarea')].some((area) => area.value.trim() !== '');
}

function showUpdateBanner() {
  if (document.getElementById('update-banner')) return;
  const banner = el('div', { class: 'update-banner', id: 'update-banner', role: 'status' },
    el('span', { text: 'This ticket was updated by someone else.' }),
    el('button', { class: 'btn btn-secondary btn-sm', type: 'button', onclick: () => loadAll() }, icon('refresh', 15), 'Refresh now'));
  root.prepend(banner);
}

async function poll() {
  if (document.hidden || !current) return;
  try {
    const [ticket, comments] = await Promise.all([
      api.get(`/api/tickets/${ticketId}`),
      api.get(`/api/tickets/${ticketId}/comments`)
    ]);
    const changed = ticket.data.version !== current.version || ticket.data.status !== current.status;
    if (changed) {
      if (hasUnsentText()) {
        showUpdateBanner(); // never throw away something the user is typing
      } else {
        toast('This ticket was just updated', 'info');
        await loadAll();
      }
      return;
    }
    if (comments.data.length !== commentCount) {
      const thread = document.getElementById('thread');
      if (thread) {
        const added = comments.data.length - commentCount;
        commentCount = comments.data.length;
        thread.replaceChildren(...threadContent(comments.data));
        thread.lastElementChild?.scrollIntoView?.({ block: 'nearest', behavior: 'smooth' });
        if (added > 0) toast(added === 1 ? 'New message' : `${added} new messages`, 'info');
      }
    }
  } catch {
    // polling is best effort: a failed check is simply retried next time
  }
}

if (!Number.isInteger(ticketId) || ticketId <= 0) {
  renderError(root, 'This ticket link is not valid.');
} else {
  await loadAll();
  setInterval(poll, POLL_MS);
}
