# Architecture

## Layered design

```
          Browser (Thymeleaf, session + CSRF)      REST client (JWT bearer)
                     │                                       │
   web/  ── @Controller (thin)                 api/ ── @RestController (thin)
                     └──────────────────┬────────────────────┘
        service/ ── business rules, @Transactional, ownership (IDOR) checks,
                    audit, PL/SQL invocation
                                        │
        repository/ ── Spring Data JPA (parameterized queries only)
                                        │
                              Hibernate / JPA
                                        │
          Oracle XE 21c + PL/SQL (procedures, function, triggers, audit)
                    accessed via a least-privilege schema user
```

**Key idea:** the Thymeleaf UI and the REST API are both *thin entry points* onto one **service layer**, so business logic is written once. Data integrity is pushed down into the database (constraints + PL/SQL triggers) so it holds regardless of the caller.

## Request flow (example: approving a leave request)

1. `POST /leave/{id}/approve` hits `web/LeaveController` (session + CSRF checked; URL restricted to ADMIN/MANAGER).
2. `service/LeaveService.approve(id)` loads the request, verifies it is `PENDING`, and checks the approver is allowed to decide it (admin, or a manager of that department; not the applicant).
3. It calls `service/PlsqlService.approveLeave(id, approverId)`, which runs `PKG_WORKSPHERE.PRC_APPROVE_LEAVE` via `SimpleJdbcCall` (bind variables).
4. The procedure validates the balance (raises `ORA-20001` if short → translated to a clean message) and sets the status to `APPROVED`.
5. Trigger `TRG_UPDATE_LEAVE_BALANCE` fires and decrements the employee's balance; `TRG_AUDIT_LEAVE` writes an audit row.
6. `AuditService` also records the approval from the application side.

## Package map

| Package | Responsibility |
|---------|----------------|
| `config` | `SecurityConfig` (two filter chains), `DataInitializer` (seed users) |
| `security` | `SecurityUser`, `CustomUserDetailsService`, `JwtService`, `JwtAuthenticationFilter`, `RateLimitFilter`, `LoginAttemptService`, `AuthenticationEventListener`, `AuditService`, `CurrentUser` |
| `domain` | JPA entities + enums |
| `repository` | Spring Data JPA repositories |
| `dto` | request/response objects (validation + API shape) |
| `service` | business logic, transactions, PL/SQL calls |
| `web` | Thymeleaf MVC controllers |
| `api` | JWT-secured REST controllers |
| `exception` | custom exceptions + web/REST error handlers |

## Why these choices

- **Thymeleaf + a REST API**: Thymeleaf is the idiomatic "Spring MVC" the JD asks for; the REST layer shows `@RestController` + token auth without duplicating logic.
- **Flyway** owns the schema (versioned, repeatable, reviewable) — better than letting Hibernate auto-create it.
- **DTOs at the boundary** keep the API explicit and defend against mass assignment.
- **PL/SQL for approval/balance/audit**: enforces rules at the data tier and directly satisfies the JD's PL/SQL requirement.
