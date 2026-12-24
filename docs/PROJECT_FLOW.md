# SupportDesk: how everything works together (Milestone 0 + 1)

## 1. The big picture
One Spring Boot application does two jobs: it serves the web pages (`static/`) and a JSON API (`/api/...`).
The browser never touches the database. Every action follows this chain:

    Browser page (HTML + JS)
      -> api.js (fetch, adds CSRF header)
      -> Spring Security filters (CSRF, session, account check, access rules)
      -> Controller  (receives request, validates JSON)
      -> Service     (business rules, transactions)
      -> Repository  (JPA -> MySQL)
      <- DTO wrapped in ApiResponse {success, message, data, timestamp}

Each feature (company, user, auth, category) has its own controller / service / repository / entity / dto / mapper.
Rule: a feature calls another feature's SERVICE, never its repository.

## 2. Security pipeline for every API request
1. CSRF check: POST/PUT/PATCH/DELETE must send header X-XSRF-TOKEN equal to the XSRF-TOKEN cookie, else 403.
2. CsrfCookieFilter: makes sure the CSRF cookie exists on every response.
3. Session lookup: SUPPORTDESK_SESSION cookie restores the logged-in user.
4. AccountStatusFilter: re-reads user + company from the database:
   deactivated user -> 401; suspended company -> 403;
   must_change_password = true -> only /api/auth/me, change-password, logout, csrf are allowed (403 otherwise).
5. SecurityConfig access rules: public endpoints pass, every other /api/** needs login.
6. Controller -> Service -> Repository.
Errors: GlobalExceptionHandler (controllers/services) and SecurityErrorWriter (filters) both produce the ApiResponse envelope.

## 3. Files

### Project setup
- pom.xml: dependencies (web, JPA, validation, security, Flyway, MySQL), Java 21
- .env.example / .env: DB_PASSWORD and profile (never committed)
- application.properties: env-based datasource, Flyway + ddl-auto=validate, reject unknown JSON fields, session settings
- application-dev.properties: dev defaults, debug logging, serves static/ live from disk
- V1__init_schema.sql: all 6 tables, constraints, indexes (never edit after first run)

### common/
- ApiResponse, FieldErrorDetail: standard response envelope
- ApiException + ResourceNotFound(404), Conflict(409), BusinessRule(422), Unauthorized(401), Forbidden(403); Conflict/BusinessRule can carry a field name
- GlobalExceptionHandler: every exception -> ApiResponse; unknown errors -> generic 500
- AuditableEntity: created_at / updated_at
- PasswordRules: the single password policy (8-72 chars, letter + number)
- InputNormalizer: trim, lowercase emails and slugs

### system/ (Milestone 0)
- SystemController/Service/HealthResponse: /api/system/health (DB + Flyway version)
- DevDiagnosticsController: dev profile only; triggers test errors

### security/ and config/
- SecurityConfig: password encoder (BCrypt), AuthenticationManager, CSRF cookie, public URLs, logout, JSON 401/403, CSP header, filter order
- CustomUserDetails: identity in the session (userId, companyId, role...), hash wiped after login
- CustomUserDetailsService: loads a user by email for Spring Security
- SessionAuthenticator: stores the login in the session, rotates the session id first
- CurrentUser: the only way code learns who is calling (id(), companyId(), role())
- CsrfCookieFilter, AccountStatusFilter, SecurityErrorWriter

### company/
- Company, CompanyStatus, CompanyRepository, CompanyRegistrationRequest, CompanyResponse,
  PublicCompanyResponse, CompanyRegistrationResponse, CompanyMapper
- CompanyService: registerCompany (one transaction: company + admin + default categories),
  public lookup, active-company-by-slug, getCompany
- CompanyController: POST /api/companies, GET /public/{slug}, GET /me

### user/
- User, Role, UserStatus, UserRepository, UserResponse, AccountState, UserMapper
- UserService: createUser (hash, duplicate email check), changePassword, recordLogin, findAccountState

### category/
- Category, CategoryStatus, CategoryRepository, CategoryService: seeds 5 default categories (management comes in Milestone 2)

### auth/
- LoginRequest, CustomerRegistrationRequest, ChangePasswordRequest, CsrfInfo
- AuthService: registerCustomer, login, me, changePassword
- AuthController: register, login, change-password, me, csrf (logout is handled by Spring Security)

### Frontend (src/main/resources/static)
- index.html, login.html, register-company.html, register.html, change-password.html, app/dashboard.html
- css/variables.css (tokens), base.css, components.css, layout.css
- js/api.js (only place that calls the backend), auth.js (guards, sign out), layout.js (role-aware sidebar/top bar),
  ui.js (DOM helpers, toasts, states; textContent only), validators.js
- js/pages/: login.js, register-company.js, register.js, change-password.js, dashboard.js

## 4. Five end-to-end flows
A. Create workspace: register-company.js -> POST /api/companies -> CompanyService.registerCompany (company, admin with BCrypt hash,
   5 categories, one transaction) -> 201 -> login page.
B. Login: login.js -> POST /api/auth/login -> AuthManager checks email/password (generic error on failure) -> user/company active checks
   -> last login recorded -> identity stored in session -> cookie.
C. Dashboard: requireAuth -> GET /api/auth/me -> (401 -> login, mustChangePassword -> change-password page) -> layout.js draws the
   role-based sidebar -> GET /api/companies/me -> workspace card; admins also get the registration link card.
D. Customer registration: register.js reads ?company=slug -> GET /api/companies/public/{slug} -> POST /api/auth/register ->
   AuthService.registerCustomer creates a CUSTOMER (role is fixed on the server).
E. Temporary password: AccountStatusFilter blocks everything except the password endpoints; UserService.changePassword verifies the
   current password, rejects reuse, saves the new hash; AuthService rebuilds the session identity.

## 5. Tenant isolation so far
- Database: composite foreign keys (company_id + parent id).
- Identity: companyId comes only from the session (CurrentUser); no endpoint accepts it from the client; unknown JSON fields are rejected.
- Next: company-filtered queries for users (Milestone 2) and tickets (Milestone 3).

## 6. Added in Milestones 2-7

### Packages
- user/: UserAdminService (list, create staff with temporary password, update, reset password), TemporaryPasswordGenerator, UserSpecifications
- category/: CategoryAdminService (create, update); CategoryController (list for everyone, changes for admins)
- ticket/: Ticket entity (with @Version), TicketService (all ticket rules), TicketStatusTransitionPolicy (the state machine), TicketSpecifications (list filters), TicketController
- comment/: TicketComment, CommentService (the internal-note rule when reading), CommentController
- history/: TicketHistory (append-only audit), HistoryService, HistoryController
- dashboard/: DashboardService (real counts + recent activity)
- security/: LoginAttemptService (lockout), RateLimitFilter

### How a ticket action stays safe
1. TicketService reads the company id and role from CurrentUser (session), never from the request.
2. requireAccessible(id) loads "by id AND company id", then checks the role scope (admin: all, agent: assigned, customer: own). Anything else is a 404.
3. The request carries the ticket `version` it was built from. If it does not match, 409; Hibernate's @Version is the second guard against two simultaneous saves.
4. The transition policy decides if the move is valid (422) and if this role may do it (403).
5. Ticket change + history row + comment are saved in ONE transaction.
6. Customers read comments through a query that cannot return INTERNAL rows, plus a final filter.

### Ticket numbers
CompanyService.nextTicketNumber locks the company row (SELECT ... FOR UPDATE), increments tickets sequence, and returns SD-0001, SD-0002... inside the ticket-creation transaction, so numbers are unique and gap-free per company.

### Frontend pages
tickets.html (search, filters, sort, paging), ticket-new.html, ticket-detail.html (details, assign, status, conversation, history), users.html, categories.html, and a dashboard with live statistics. badges.js holds status/priority labels and colours.
