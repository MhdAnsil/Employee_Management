# Security — OWASP Top 10 control map

Security is this project's first priority. Below, each control is mapped to the file that enforces it and to its OWASP Top 10 (2021) category.

| OWASP | Control | Where |
|-------|---------|-------|
| **A01 Broken Access Control** | Two filter chains; URL role rules; `@PreAuthorize` method security | `config/SecurityConfig.java`, `service/*` |
| A01 | **Object-level (IDOR) checks** — a user can only touch their own records; a manager only their department | `service/AttendanceService.assertCanActFor`, `service/LeaveService.assertCanDecide`, `security/CurrentUser` |
| A01 | Stateless API authorization (role-gated `/api/employees`) | `config/SecurityConfig` (apiFilterChain) |
| **A02 Cryptographic Failures** | **BCrypt** password hashing (strength 12); only hashes stored, never plaintext | `config/SecurityConfig.passwordEncoder`, `domain/AppUser` |
| A02 | JWT signed with HS256, secret ≥ 32 bytes from env/config; short expiry | `security/JwtService` |
| A02 | TLS/HSTS supported (self-signed for dev) | `docs/SETUP.md`, `SecurityConfig` headers |
| **A03 Injection** | Parameterized JPA queries; **no string-built SQL/JPQL** | `repository/*` |
| A03 | PL/SQL called with **bind variables only** | `service/PlsqlService` |
| A03 | Bean Validation on all inputs; server-side authoritative | `dto/*`, `@Valid` in controllers |
| A03 | **XSS**: Thymeleaf auto-escaping + strict CSP (`script-src 'self'`, `object-src 'none'`) | templates, `SecurityConfig.applySecurityHeaders` |
| **A04 Insecure Design** | DTO boundaries (mass-assignment defence); integrity in DB constraints + triggers | `dto/*`, `db/migration/V1`, `V2` |
| A04 | Account lockout + per-IP login rate limiting (brute-force defence) | `security/LoginAttemptService`, `security/RateLimitFilter` |
| **A05 Security Misconfiguration** | Hardened headers: CSP, HSTS, `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy`, `Permissions-Policy` | `SecurityConfig.applySecurityHeaders` |
| A05 | CSRF protection on all web forms (Thymeleaf token) | web chain (CSRF enabled) |
| A05 | No stack traces to users; custom error pages | `exception/*`, `application.yml` (`include-stacktrace: never`) |
| A05 | Secure session cookie: `HttpOnly`, `Secure`, `SameSite=Strict`; session-fixation protection; concurrent-session limit; idle timeout | `application.yml`, `SecurityConfig` |
| **A06 Vulnerable Components** | OWASP Dependency-Check plugin; pinned Spring Boot BOM | `pom.xml` |
| **A07 Identification & Auth Failures** | Generic auth error (no user enumeration); lockout; strong password policy | `CustomUserDetailsService`, `login.html`, `dto` validation |
| A07 | Two auth models: session (web) + JWT (API); fresh user load on each API call rejects disabled/locked accounts | `SecurityConfig`, `JwtAuthenticationFilter` |
| **A08 Software & Data Integrity** | Server-side validation + DTOs; DB constraints and triggers enforce invariants | `dto`, `V1`, `V2` |
| **A09 Logging & Monitoring Failures** | Audit trail of auth events + sensitive actions (app side) **and** DB-level audit triggers | `security/AuditService`, `AuthenticationEventListener`, `TRG_AUDIT_*` |
| **A10 SSRF** | App makes no outbound requests from user input (no SSRF surface) | n/a by design |
| Least privilege | App connects as a non-DBA Oracle schema user with only required grants | `docs/SETUP.md` |
| Secrets | DB password + JWT secret from env/`application-local.yml` (git-ignored) | `application.yml`, `.gitignore` |

## How to demonstrate the controls

- **Lockout:** sign in with a wrong password 5 times → the account locks for 15 minutes (configurable). Check `AUDIT_LOG` for `LOGIN_FAILURE` then `LOGIN_BLOCKED`.
- **IDOR:** as `employee`, the service refuses to load another employee's attendance/leave (403).
- **CSRF:** submit any state-changing form without the token (e.g. via curl) → rejected.
- **Headers:** `curl -I http://localhost:8080/login` → see CSP, HSTS, X-Frame-Options, Permissions-Policy.
- **JWT:** `POST /api/auth/login` → token; `GET /api/employees` without it → 401, with it → 200.
- **No password leakage:** no API response, DTO, log line or template ever includes `passwordHash`.
- **DB audit:** approve a leave → a `DB_LEAVE_APPROVED` row appears in `AUDIT_LOG`, written by a trigger.

## Notes / production hardening

- The in-memory rate limiter is per-instance; a multi-node deployment would use a shared store (e.g. Redis + Bucket4j).
- Enable TLS (docs/SETUP.md) and set `server.servlet.session.cookie.secure: true` in production.
- Demo passwords are well-known for convenience; real deployments would force a change on first login and rotate the JWT secret.
- OWASP Dependency-Check needs a free NVD API key in recent versions: `mvn org.owasp:dependency-check-maven:check -Dnvd.api.key=YOUR_KEY`.
