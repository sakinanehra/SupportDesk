# Testing SupportDesk

None of the code in Milestones 2-7 had been run when this was written: test in this order and report anything that fails.

## 1. Start the app
```powershell
$env:SPRING_PROFILES_ACTIVE="dev"
$env:DB_PASSWORD="your-password"
mvn clean spring-boot:run
```
Expected in the log: `Started SupportDeskApplication`, no `Schema-validation` error. A schema-validation message means an entity does not match `V1__init_schema.sql`: send me the full line.

## 2. Automated API suite (Postman)
1. Import `docs/postman/SupportDesk.postman_collection.json`.
2. Right-click the collection -> **Run collection**. Run all requests in order. Clear cookies first (Cookies link under the Send button) so the suite starts signed out.
3. It creates its own company, users and tickets (unique names each run) and checks about 95 behaviours: validation, permissions, tenant isolation, workflow, internal notes, temporary password, lockout.
4. Everything should be green. For any red test, open the request and read the failure text.
Note: the lockout requests (folder L) lock the throw-away email used by the suite only. Restart the app to clear lockouts and rate limits (they are in memory).

## 3. Manual browser checklist
Use two browsers (or one normal + one private window) so two people can be signed in.

**Admin**
- [ ] Create a workspace, sign in, see the dashboard with five stat cards (all 0) and the registration link card
- [ ] Team page: add an agent; a 12-character temporary password appears once with a Copy button
- [ ] Categories page: add, rename, deactivate and re-activate a category
- [ ] Deactivate a category, then confirm customers no longer see it in New ticket

**Agent**
- [ ] Sign in with the temporary password: you are sent to the change-password page and cannot open anything else
- [ ] After changing the password the dashboard opens and shows no tickets

**Customer**
- [ ] Register through the copied link, sign in, create a ticket (empty form shows errors first)
- [ ] The ticket appears in My tickets with status Open; the sidebar shows only customer pages
- [ ] Add a message on the ticket; the "Internal note" checkbox does not exist for customers

**Workflow**
- [ ] Admin opens the ticket, assigns the agent: status becomes Assigned, history shows two events
- [ ] Agent sees the ticket, moves it to In progress, adds an internal note (yellow dashed box)
- [ ] Customer's page does NOT show the internal note
- [ ] Agent asks a question (Pending customer); customer replies; status returns to In progress by itself
- [ ] Agent resolves (details required); customer sees Reopen; reopen needs a reason
- [ ] Agent resolves again and closes; nobody can add messages to the closed ticket
- [ ] Dashboard cards and recent activity update, and clicking a card opens the filtered ticket list

**Conflict handling**
- [ ] Open the same ticket in two windows as admin and agent. Change the status in one, then in the other: the second shows "modified by someone else" and refreshes

**Security spot checks**
- [ ] Open a ticket URL of another company (change the id): "does not exist or you do not have access"
- [ ] A customer opening `/app/users.html` sees "Only company admins..."
- [ ] Five wrong passwords for one email: the sixth attempt says "Too many failed sign-in attempts"

## 4. Database spot checks
```sql
SELECT ticket_number, status, version, resolved_at, closed_at FROM tickets;
SELECT event_type, old_value, new_value FROM ticket_history ORDER BY id;
SELECT visibility, COUNT(*) FROM ticket_comments GROUP BY visibility;
SELECT email, LEFT(password_hash,7), must_change_password FROM users;   -- hashes start with $2a$10$
```
