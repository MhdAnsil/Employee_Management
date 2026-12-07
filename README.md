# WorkSphere — Secure Employee Management & Leave Approval System

A Java backend portfolio project built to match the **Telious (Infopark Kochi) Java Fresher** role: it demonstrates **Core Java, Spring Boot, Spring MVC, Hibernate/JPA, Oracle PL/SQL, and Spring Security** in one realistic business application. **Security is the #1 design priority** (see [docs/SECURITY.md](docs/SECURITY.md)).

> All data in this project is **hypothetical** — invented employees, departments and credentials for a fictional company. The UI is an original build inspired by a reference dashboard design; it is not affiliated with any real product.

---

## What it does

- **Employees** — admin CRUD, searchable / filterable / sortable / paginated table, KPI cards (matches the reference dashboard look).
- **Attendance** — employees mark their own daily attendance and view history.
- **Leave** — employees apply; managers/admins approve or reject; **approval runs through an Oracle PL/SQL procedure**, and a **database trigger** keeps the leave balance correct.
- **Dashboard** — headcount, active employees, present-today, pending leaves, department breakdown.
- **Audit log** — every security-relevant action is recorded (by the app *and* by DB triggers).
- **REST API** — a JWT-secured JSON API (`/api/**`) over the same service layer.

## Roles

| Role | Can do |
|------|--------|
| ADMIN | Everything: manage employees, view audit log, approve any leave |
| MANAGER | Approve/reject leave for their own department |
| EMPLOYEE | Mark own attendance, apply for leave, view own records |

## Tech stack

Java 17 · Spring Boot 3.3 · Spring MVC + Thymeleaf · Spring Data JPA / Hibernate · **Oracle XE 21c + PL/SQL** · Spring Security 6 (session + **JWT**) · Flyway · Maven.

---

## Quick start

Prerequisites: **JDK 17**, **Maven**, **Oracle XE 21c** (full steps in [docs/SETUP.md](docs/SETUP.md)).

```bash
# 1. Create the Oracle schema user (see docs/SETUP.md for the exact grants)
# 2. Provide secrets locally:
cp src/main/resources/application-local.yml.example src/main/resources/application-local.yml
#    then edit it: set the DB password and a Base64 JWT secret (>= 32 bytes)

# 3. Run
mvn spring-boot:run
# App: http://localhost:8080   (Flyway builds the schema + PL/SQL + seed on first run)

# Run tests (uses in-memory H2 — no Oracle needed):
mvn test
```

### Run the UI without Oracle (demo profile)

To see the full web UI on a machine that has **no Oracle installed**, use the
`demo` profile. It boots on in-memory **H2**, builds the schema from the JPA
entities (Flyway's Oracle PL/SQL is skipped), and seeds the same hypothetical
data in Java:

```bash
mvn -Pdemo spring-boot:run -Dspring-boot.run.profiles=demo
# App: http://localhost:8080   (log in with the demo accounts below)
```

What differs from the real Oracle run: leave **approval** uses a Java fallback
in `LeaveService` instead of the `PRC_APPROVE_LEAVE` procedure + trigger
(`worksphere.plsql.enabled=false`). Everything else — security filter chains,
CSRF, hardened headers, account lockout, the JWT API, auditing, IDOR checks and
the Thymeleaf UI — is identical. For the genuine PL/SQL package/triggers/audit,
run against Oracle with the Quick start above.

### Demo logins (hypothetical)

| Username | Password | Role |
|----------|----------|------|
| `admin` | `Admin@12345` | ADMIN |
| `manager` | `Manager@12345` | MANAGER |
| `employee` | `Employee@12345` | EMPLOYEE |

---

## Security highlights

BCrypt password hashing · account lockout + login rate-limiting · role-based **and** object-level (IDOR) authorization · CSRF on the web, **JWT** on the API · strict security headers (CSP, HSTS, X-Frame-Options…) · Bean Validation + DTO boundaries · parameterized queries & bind-variable PL/SQL · least-privilege DB account · secrets kept out of git · app + DB-trigger audit trail. Full OWASP Top 10 mapping in [docs/SECURITY.md](docs/SECURITY.md).

## Documentation

- [docs/SETUP.md](docs/SETUP.md) — install JDK, Maven, Oracle XE; create the schema; run.
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) — layers, request flow, package map.
- [docs/DATABASE.md](docs/DATABASE.md) — schema, ERD, and every PL/SQL object explained.
- [docs/SECURITY.md](docs/SECURITY.md) — OWASP Top 10 control-to-code map.
- [docs/INTERVIEW-NOTES.md](docs/INTERVIEW-NOTES.md) — JD keyword → where it's proven + likely Q&A.

## Résumé bullet (use after you've built & understood it)

> **WorkSphere — Secure Employee Management & Leave Approval System** · *Java, Spring Boot, Spring MVC, Hibernate/JPA, Oracle PL/SQL, Spring Security*
> - Built a role-based HR web application (Admin/Manager/Employee) with Spring Boot, Spring MVC (Thymeleaf) and a JWT-secured REST API.
> - Modelled the schema with Hibernate/JPA and managed it with Flyway migrations on Oracle.
> - Implemented Oracle **PL/SQL** stored procedures, a function and triggers for leave approval, balance accounting and audit logging, with user-defined exception handling.
> - Applied security throughout: BCrypt, account lockout, CSRF, JWT, object-level authorization, hardened headers and an audit trail.
