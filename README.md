# SupportDesk

Customer support and ticket management SaaS: Java 21, Spring Boot, Spring Security (sessions + CSRF), JPA/Hibernate, Flyway, MySQL, vanilla JavaScript.

## What it does
- Company workspaces with strict tenant separation; roles: Company Admin, Support Agent, Customer
- Customers register through a company link and create tickets
- Admins manage the team (temporary passwords) and categories, and assign tickets
- Ticket workflow with enforced transitions, history, optimistic locking
- Public replies and internal notes (never visible to customers)
- Role-based dashboards with live statistics, an animated status chart and auto-refresh
- List and board views for tickets, a workflow progress bar, live message updates
- Light and dark themes, quick search (Ctrl+K), bundled fonts (DM Sans, Bricolage Grotesque)
- Login lockout and rate limiting; Docker deployment

## Documentation (docs/)
- PROJECT_PLAN.md: scope, decisions and milestone status
- PROJECT_FLOW.md: how every file fits together
- API.md: every endpoint
- TESTING.md and postman/: manual checklist and a 96-request automated suite
- DEPLOYMENT.md: Docker, plain server, HTTPS, checklist

## Quick start (development)
1. Create the database and user:
   ```sql
   CREATE DATABASE supportdesk CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
   CREATE USER 'supportdesk_app'@'localhost' IDENTIFIED BY 'choose-a-strong-password';
   GRANT ALL PRIVILEGES ON supportdesk.* TO 'supportdesk_app'@'localhost';
   FLUSH PRIVILEGES;
   ```
2. Copy `.env.example` to `.env` and set `DB_PASSWORD`.
3. Press F5 in VS Code ("SupportDesk (dev)"), or:
   ```powershell
   $env:SPRING_PROFILES_ACTIVE="dev"
   $env:DB_PASSWORD="your-password"
   mvn clean spring-boot:run
   ```
4. Open http://localhost:8080

## Quick start (Docker)
```
cp .env.example .env     # set DB_PASSWORD and DB_ROOT_PASSWORD
docker compose up --build
```

In the `dev` profile, frontend files are served from `src/main/resources/static`, so HTML/CSS/JS edits show on browser refresh. Java changes need a restart.
