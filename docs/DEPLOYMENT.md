# Deploying SupportDesk

SupportDesk is one Spring Boot jar plus a MySQL 8 database. Static pages are inside the jar, so there is nothing else to host.

## Option A: Docker Compose (simplest: app + database together)
1. Install Docker Desktop (or Docker Engine + the compose plugin).
2. `cp .env.example .env` and set `DB_PASSWORD` and `DB_ROOT_PASSWORD` to strong values.
3. `docker compose up --build`
4. Open http://localhost:8080. The first start takes a few minutes (it downloads Maven dependencies and builds). Flyway creates the schema automatically.
5. Data lives in the `db_data` volume and survives restarts. `docker compose down` keeps it, `docker compose down -v` deletes it.

For HTTPS, put a reverse proxy in front (see below) and set `SESSION_COOKIE_SECURE=true` in `.env`.

## Option B: a plain server (VM / VPS)
1. Install JDK 21 and MySQL 8.4. Create the database and the restricted user (see README).
2. Build: `mvn -DskipTests package` produces `target/supportdesk.jar`.
3. Run it with environment variables:
   ```bash
   export SPRING_PROFILES_ACTIVE=prod
   export DB_URL='jdbc:mysql://localhost:3306/supportdesk?serverTimezone=UTC'
   export DB_USERNAME=supportdesk_app
   export DB_PASSWORD='...'
   java -jar target/supportdesk.jar
   ```
4. Run it as a service (systemd) so it restarts after reboots.

## HTTPS and reverse proxy (required for real use)
Browsers send the session cookie only over HTTPS when it is marked Secure, which production does by default (`SESSION_COOKIE_SECURE` defaults to true in the `prod` profile). Put nginx, Caddy or your cloud load balancer in front, terminate TLS there, and forward to port 8080. Pass the `X-Forwarded-For` and `X-Forwarded-Proto` headers. Caddy example:
```
support.example.com {
    reverse_proxy localhost:8080
}
```

## Environment variables
| Variable | Required | Meaning |
|---|---|---|
| SPRING_PROFILES_ACTIVE | yes | `prod` in production, `dev` locally |
| DB_URL | prod | JDBC URL of MySQL |
| DB_USERNAME | prod | database user |
| DB_PASSWORD | yes | database password |
| SESSION_COOKIE_SECURE | no | `true` (default in prod) for HTTPS; `false` only for a plain-http test |
| SERVER_PORT | no | change the HTTP port (default 8080) |

Tunable settings (properties, override with env vars such as `SUPPORTDESK_TICKETS_REOPEN_WINDOW_DAYS=14`): reopen window, login lockout, rate limit.

## Pre-launch checklist
- [ ] Strong, unique database passwords; the app user has rights only on the `supportdesk` schema
- [ ] HTTPS in front, `SESSION_COOKIE_SECURE=true`
- [ ] `SPRING_PROFILES_ACTIVE=prod` (hides dev endpoints, error details and the schema version)
- [ ] Daily database backups, with a restore test: `mysqldump --single-transaction supportdesk > backup.sql`
- [ ] Never edit an applied Flyway file: add `V2__...sql` for schema changes
- [ ] Monitor `GET /api/system/health`
- [ ] Rate limits and lockouts are kept in memory: with more than one app instance, move them to Redis or the database

## Known limits of this version
- Not covered yet (in the SRS, deferred): attachments, email notifications, SLA/overdue, feedback ratings, password reset by email, subscriptions/payments, Super Admin portal.
- Lockout and rate limiting are per server instance.
- Changing a password does not sign out the user's other sessions.
