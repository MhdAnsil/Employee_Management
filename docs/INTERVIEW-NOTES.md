# Interview Notes

Use this to prepare. For each JD keyword: where it lives in the code, and what to say.

## JD keyword → proof in the code

| JD item | Where it's demonstrated | One-liner to say |
|---------|-------------------------|------------------|
| **Core Java / OOP** | `domain/*` (encapsulation, enums), `service/*` (interfaces of behaviour), records in `dto/*` | "Entities encapsulate state; services hold behaviour; enums and records model fixed types and immutable carriers." |
| **Spring (Boot)** | `WorkSphereApplication`, constructor injection everywhere, `@Service`/`@Repository`/`@Controller` | "Spring Boot auto-configures the server, JPA and security; I use constructor injection for testability." |
| **Spring MVC** | `web/*` controllers + Thymeleaf templates | "Controllers map requests to views; forms bind to validated DTOs." |
| **Hibernate / JPA** | `domain/*` entities, `repository/*` Spring Data | "Hibernate maps objects to Oracle; Spring Data generates repositories; I use JOIN FETCH to avoid N+1 / lazy issues." |
| **PL/SQL** | `db/migration/V2__plsql.sql`, `service/PlsqlService` | "A package with a function, procedures and triggers; approval + balance + audit run in the DB with user-defined exceptions." |
| **Oracle Database** | `V1` schema, Flyway, least-privilege user | "Flyway versions the schema; the app connects as a non-DBA user." |
| **Security** (priority) | `security/*`, `config/SecurityConfig`, `docs/SECURITY.md` | "Session+CSRF for the UI, JWT for the API, BCrypt, lockout, IDOR checks, hardened headers, audit trail." |
| **Version control (Git)** | repo + `.gitignore` excluding secrets | "Secrets live in a git-ignored local file, never committed." |

## Likely questions & answers

**Q: Session auth or JWT — why both?**
The browser UI uses a server session (with CSRF protection) because it's stateful and cookie-based. The REST API is stateless, so it uses a signed JWT bearer token — no session to forge, so CSRF is disabled only there. Same `AuthenticationManager` underneath, so lockout/audit apply to both.

**Q: How do you prevent SQL injection?**
Everything is parameterized: Spring Data/JPA queries use bind parameters, and PL/SQL is invoked with `SimpleJdbcCall` bind variables. There is no string concatenation of user input into SQL anywhere.

**Q: What stops one employee reading another's data (IDOR)?**
Authorization isn't only on the URL. The service layer compares the target id against the authenticated principal's `employeeId` (from `CurrentUser`) and throws `AccessDenied` if they differ — and the id comes from the security context, never from the request body.

**Q: Why enforce the leave balance in a trigger instead of Java?**
So the invariant holds no matter who updates the row. The procedure validates and approves; the trigger adjusts the balance atomically in the same transaction. Java can't accidentally approve without updating the balance.

**Q: `ddl-auto` — create, update, validate or none?**
Never `create`/`update` in anything but throwaway dev. Flyway owns the schema. I run `none` by default and document `validate` as the stricter option (it can trip on Oracle's `LocalTime`→`DATE` mapping).

**Q: How is the password stored?**
Only a BCrypt hash (strength 12), which is salted and deliberately slow. The plaintext is never stored, logged, or returned anywhere.

**Q: How does account lockout work?**
`AuthenticationEventListener` listens for Spring Security auth events; `LoginAttemptService` counts consecutive failures and sets `locked_until` after the threshold. `SecurityUser.isAccountNonLocked()` then blocks login until the cooldown passes. A per-IP `RateLimitFilter` throttles the endpoint itself.

**Q: What's the N+1 problem and did you hit it?**
Loading a list and then lazily fetching each row's association issues one query per row. With `open-in-view=false`, lazy access in the view also fails. I use `JOIN FETCH` in the leave-approval queries and map to DTOs inside the transaction for the employee list.

**Q: How would you productionise this?**
Enable TLS + secure cookies, move the rate limiter to Redis, externalise all secrets to a vault, force password change on first login, add integration tests against a real Oracle (Testcontainers), and wire Dependency-Check into CI.

## Things to be honest about

- The in-memory rate limiter is single-instance (documented).
- Demo passwords are well-known for convenience.
- Tests run on H2; the PL/SQL is verified against Oracle manually (see DATABASE.md) because H2 has no PL/SQL.
