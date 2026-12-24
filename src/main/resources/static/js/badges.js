import { el } from './ui.js';

export const STATUS_LABELS = {
  OPEN: 'Open',
  ASSIGNED: 'Assigned',
  IN_PROGRESS: 'In progress',
  PENDING_CUSTOMER: 'Pending customer',
  ESCALATED: 'Escalated',
  RESOLVED: 'Resolved',
  CLOSED: 'Closed',
  REOPENED: 'Reopened'
};

export const PRIORITY_LABELS = { LOW: 'Low', MEDIUM: 'Medium', HIGH: 'High', CRITICAL: 'Critical' };

const STATUS_CLASS = {
  OPEN: 'badge-info',
  ASSIGNED: 'badge-primary',
  IN_PROGRESS: 'badge-warning',
  PENDING_CUSTOMER: 'badge-purple',
  ESCALATED: 'badge-danger',
  RESOLVED: 'badge-success',
  CLOSED: 'badge-muted',
  REOPENED: 'badge-orange'
};

const PRIORITY_CLASS = { LOW: 'badge-muted', MEDIUM: 'badge-info', HIGH: 'badge-warning', CRITICAL: 'badge-danger' };

// The same groups the dashboard cards use (must match DashboardService on the server)
export const STATUS_GROUPS = {
  open: 'OPEN,ASSIGNED,REOPENED',
  inProgress: 'IN_PROGRESS,ESCALATED',
  pending: 'PENDING_CUSTOMER',
  resolved: 'RESOLVED,CLOSED'
};

export const statusLabel = (status) => STATUS_LABELS[status] || status;

export const statusBadge = (status) =>
  el('span', { class: `badge badge-dot ${STATUS_CLASS[status] || ''}`, text: statusLabel(status) });

export const priorityBadge = (priority) =>
  el('span', { class: `badge badge-dot ${PRIORITY_CLASS[priority] || ''}`, text: PRIORITY_LABELS[priority] || priority });

/** Plain-language sentence for one history event. */
export function describeEvent(event) {
  switch (event.eventType) {
    case 'CREATED':
      return 'Ticket created';
    case 'STATUS_CHANGED':
      return `Status changed from ${statusLabel(event.oldValue)} to ${statusLabel(event.newValue)}`;
    case 'ASSIGNED':
      return `Assigned to ${event.newValue}`;
    case 'REASSIGNED':
      return `Reassigned from ${event.oldValue} to ${event.newValue}`;
    case 'PRIORITY_CHANGED':
      return `Priority changed from ${event.oldValue} to ${event.newValue}`;
    default:
      return event.eventType;
  }
}
