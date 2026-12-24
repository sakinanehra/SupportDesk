# SupportDesk: full project plan (all stages)

Source: SupportDesk SRS v1.0. Stack: Java 21, Spring Boot, Spring Security, Spring Data JPA, Maven, MySQL, HTML/CSS/vanilla JS (no frontend frameworks).

## 1. Goal
A realistic multi-tenant SaaS for customer support and ticket management: company workspaces, role-based access
(Company Admin, Support Agent, Customer), tickets with a strict status workflow, comments and private internal notes,
ticket history, and role-based dashboards.

## 2. MVP scope (from the SRS)
| Module | SRS requirements |
|---|---|
| A. Authentication and authorization | FR-001..005, 008; NFR-002, 003, 005 |
| B. Company workspace | FR-009, 010, 012, 013; BR-001, 004, 015; NFR-004 |
| C. Ticket management | FR-015..026; BR-001..003, 005..008, 010, 011 |
| D. Communication | FR-027..030, 032; BR-009 |
| E. Dashboard | FR-043, 044 (partial); US-007 (partial) |

Deferred to later phases: subscriptions and payments, attachments, notifications and email, SLA and overdue tickets,
feedback and ratings, Super Admin UI, password reset by email, reports and export, AI features, integrations.

## 3. Approved decisions
1. Server-side sessions with HttpOnly cookie + CSRF protection (no JWT).
2. Email is globally unique.
3. Flyway migrations with ddl-auto=validate.
4. Agents and admins can close resolved tickets; customers can reopen within 7 days.
5. Agents can escalate; only admins can move an escalated ticket back to In Progress.
6. Agents see only tickets assigned to them.
7. Company Admin creates agents with temporary passwords (must change on first login).
8. Package-by-feature with layers inside each feature.
9. Password: 8-72 characters, at least one letter and one number.
10. Session expires after 30 minutes of inactivity.
11. Customers register through the company's slug-based link.
12. Generic login error: "Invalid email or password".
13. Rate limiting and lockout in the security-hardening milestone.

## 4. Architecture
- One Spring Boot app serves the REST API (/api/**) and the static frontend (same origin, no CORS).
- Layers per feature: controller, service, repository, entity, dto, mapper. Features call each other's services only.
- Multi-tenancy: shared database, company_id on every tenant table, composite foreign keys (company_id, id).
- Tenant rule: company id is NEVER taken from the client; it comes from the session (CurrentUser).
- Out-of-scope or cross-tenant access returns 404 so existence is not leaked.
- Every error uses the ApiResponse envelope {success, message, data, timestamp, errors}.

## 5. Database (MySQL, Flyway V1)
companies, users, categories, tickets, ticket_comments, ticket_history, with CHECK constraints, unique keys,
composite tenant foreign keys, company-first indexes, and tickets.version for optimistic locking.

## 6. Ticket workflow (SRS 5.1)
OPEN -> ASSIGNED -> IN_PROGRESS -> (PENDING_CUSTOMER <-> IN_PROGRESS) | ESCALATED -> IN_PROGRESS | RESOLVED
RESOLVED -> CLOSED | REOPENED -> IN_PROGRESS. Invalid transitions return 422. Every change writes ticket_history.

## 7. API (target)
| Module | Endpoints | Status |
|---|---|---|
| System | GET /api/system/health | done (M0) |
| Auth | POST register, login, logout, change-password; GET me, csrf | done (M1) |
| Company | POST /api/companies; GET /api/companies/public/{slug}; GET /api/companies/me | done (M1) |
| Company | PUT /api/companies/me | planned |
| Users | GET, POST /api/users; PUT /api/users/{id} | M2 |
| Categories | GET, POST /api/categories; PUT /api/categories/{id} | M2 |
| Tickets | POST, GET /api/tickets; GET /{id}; PATCH /{id}/assign; PATCH /{id}/status | M3-M4 |
| Comments | POST, GET /api/tickets/{id}/comments | M5 |
| History | GET /api/tickets/{id}/history | M4 |
| Dashboard | GET /api/dashboard/summary, /recent-activity | M6 |

## 8. Milestones
| # | Milestone | Delivers | Status |
|---|---|---|---|
| 0 | Project setup | Maven project, MySQL, Flyway schema, ApiResponse, exception handler, health check | done and tested |
| 1 | Auth and company | Registration, login/logout, sessions + CSRF, change password, app shell | built; login and customer flow tested |
| 2 | Users and categories | Admin creates agents (temporary password), manages categories, with UI | code complete, NOT yet run |
| 3 | Ticket core | Create, list (search, filter, pagination), detail | code complete, NOT yet run |
| 4 | Assignment, status, history | Workflow engine, assign, optimistic locking, history timeline | code complete, NOT yet run |
| 5 | Communication | Public comments and internal notes, chronological thread | code complete, NOT yet run |
| 6 | Dashboards | Role-based statistics and recent activity from real data | code complete, NOT yet run |
| 7 | Polish and deployment | Login lockout, rate limiting, prod profile, Docker, Postman suite, docs | code complete, NOT yet run |

Everything after Milestone 1 was written in one pass and checked only for syntax. Test with docs/TESTING.md and the Postman suite, and report failures.
