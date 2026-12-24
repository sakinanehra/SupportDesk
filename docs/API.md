# SupportDesk API reference

Base URL: `http://localhost:8080`. Every response uses the same envelope:

```json
{ "success": true, "message": "...", "data": { }, "timestamp": "2026-12-11T10:15:30Z", "errors": [ {"field": "email", "message": "..."} ] }
```
(`errors` only appears for validation or field-specific problems.)

**Rules for every request**
- Sign in first (`POST /api/auth/login`); the session cookie `SUPPORTDESK_SESSION` is sent automatically by browsers and Postman.
- Every POST/PUT/PATCH/DELETE must carry the header `X-XSRF-TOKEN` with the value of the `XSRF-TOKEN` cookie (call `GET /api/auth/csrf` once to get it).
- A company id is **never** sent by the client. The server takes it from the session.
- Unknown JSON fields are rejected with 400.

**Status codes**: 200 OK, 201 created, 400 invalid input, 401 not signed in, 403 not allowed, 404 not found (or not yours), 409 conflict / outdated version, 422 business rule broken, 429 too many requests, 500 unexpected.

## System
| Method | Path | Access | Notes |
|---|---|---|---|
| GET | /api/system/health | public | DB status; schema version hidden in production |

## Authentication
| Method | Path | Access | Body / notes |
|---|---|---|---|
| GET | /api/auth/csrf | public | sets the CSRF cookie |
| POST | /api/auth/register | public | `{companySlug, name, email, password}` creates a CUSTOMER |
| POST | /api/auth/login | public | `{email, password}`; 5 failures lock the email+address for 15 min (429) |
| POST | /api/auth/logout | signed in | ends the session |
| GET | /api/auth/me | signed in | current user |
| POST | /api/auth/change-password | signed in | `{currentPassword, newPassword}`; allowed while a temporary password is active |

## Company
| Method | Path | Access | Notes |
|---|---|---|---|
| POST | /api/companies | public | `{companyName, slug, companyEmail, adminName, adminEmail, adminPassword}` creates company, admin, 5 categories |
| GET | /api/companies/public/{slug} | public | `{name, slug}` for the customer sign-up page |
| GET | /api/companies/me | signed in | own company |
| PUT | /api/companies/me | admin | `{name, email}` |

## Team (admin only)
| Method | Path | Notes |
|---|---|---|
| GET | /api/users | filters `role`, `status`, `q`, `page`, `size` |
| POST | /api/users | `{name, email, role: SUPPORT_AGENT or COMPANY_ADMIN}`; returns the temporary password once |
| PUT | /api/users/{id} | `{name, status: ACTIVE or INACTIVE}`; cannot deactivate yourself |
| POST | /api/users/{id}/reset-password | new temporary password (shown once) |

## Categories
| Method | Path | Access | Notes |
|---|---|---|---|
| GET | /api/categories | signed in | active only; admins can add `?includeInactive=true` |
| POST | /api/categories | admin | `{name, description?}` |
| PUT | /api/categories/{id} | admin | `{name, description?, status}` |

## Tickets
| Method | Path | Access | Notes |
|---|---|---|---|
| POST | /api/tickets | customer | `{subject, description, categoryId, priority}`; starts OPEN with a number like SD-0001 |
| GET | /api/tickets | signed in | admin: all, agent: assigned, customer: own. Filters: `statuses` (comma list), `priority`, `categoryId`, `assignedAgentId`, `unassigned`, `q`; paging `page`, `size`; `sort` (createdAt or updatedAt), `direction` |
| GET | /api/tickets/{id} | role-scoped | includes `version`, `allowedStatuses`, `canAssign` |
| PATCH | /api/tickets/{id}/assign | admin | `{agentId, version}`; OPEN becomes ASSIGNED |
| PATCH | /api/tickets/{id}/status | role + workflow | `{status, version, note?}`; note required for RESOLVED and REOPENED |
| GET | /api/tickets/{id}/comments | role-scoped | customers never receive internal notes |
| POST | /api/tickets/{id}/comments | role-scoped | `{message, visibility?: PUBLIC or INTERNAL}`; customers cannot post INTERNAL |
| GET | /api/tickets/{id}/history | role-scoped | chronological audit trail |

### Status workflow
OPEN -> ASSIGNED (assign action only) -> IN_PROGRESS -> PENDING_CUSTOMER / RESOLVED / ESCALATED.
PENDING_CUSTOMER -> IN_PROGRESS / RESOLVED. ESCALATED -> IN_PROGRESS (admin only). RESOLVED -> CLOSED (agent/admin) or REOPENED (customer, within 7 days). REOPENED -> IN_PROGRESS.
A customer reply on a PENDING_CUSTOMER ticket moves it back to IN_PROGRESS automatically.

## Dashboard
| Method | Path | Notes |
|---|---|---|
| GET | /api/dashboard/summary | `total, open, inProgress, pending, resolved, byStatus` for what the caller may see |
| GET | /api/dashboard/recent-activity?limit=10 | newest history events the caller may see |
