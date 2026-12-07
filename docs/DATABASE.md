# Database & PL/SQL

Schema and PL/SQL are created by Flyway migrations in `src/main/resources/db/migration`:

- `V1__tables.sql` — tables, constraints (PK/FK/UNIQUE/CHECK), indexes.
- `V2__plsql.sql` — the `PKG_WORKSPHERE` package, triggers, exception handling.
- `V3__seed_data.sql` — hypothetical departments, employees, attendance, leave.

## ER overview

```
DEPARTMENT 1───* EMPLOYEE 1───1 APP_USER
                   │  │  │
                   │  │  └──* LEAVE_REQUEST
                   │  └─────* ATTENDANCE
                   └────────* LEAVE_BALANCE
AUDIT_LOG (standalone; written by the app and by DB triggers)
```

- `APP_USER` is separate from `EMPLOYEE` so security data (password hash, lock state, role) is isolated from HR data. Named `APP_USER` because `USER` is reserved in Oracle.
- Integrity is enforced in the DB: foreign keys, `UNIQUE (EMP_ID, ATT_DATE)`, `UNIQUE (EMP_ID, BAL_YEAR)`, `CHECK` constraints on enums and `END_DATE >= START_DATE`.

## PL/SQL objects (`PKG_WORKSPHERE`)

| Object | Kind | Purpose |
|--------|------|---------|
| `FN_GET_LEAVE_BALANCE(emp, year)` | function | returns remaining leave days (0 if none) |
| `PRC_CALCULATE_MONTHLY_ATTENDANCE(emp, month, year, OUT present, absent, half)` | procedure | monthly tallies via OUT params |
| `PRC_APPROVE_LEAVE(leave_id, approver_id)` | procedure | validates balance, approves; raises `ORA-20001` if short |
| `TRG_UPDATE_LEAVE_BALANCE` | trigger | on approval, decrements the leave balance |
| `TRG_INIT_LEAVE_BALANCE` | trigger | gives each new employee a current-year balance |
| `TRG_AUDIT_EMPLOYEE` | trigger | audits insert/update/delete on EMPLOYEE |
| `TRG_AUDIT_LEAVE` | trigger | audits leave status changes |

**Exception handling:** `PRC_APPROVE_LEAVE` uses `RAISE_APPLICATION_ERROR` with user-defined codes (`-20001` insufficient balance, `-20002` not pending, `-20003` not found). `PlsqlService` catches the Spring `DataAccessException`, detects `ORA-20001`, and rethrows a clean `BusinessException` the UI/API can display.

## How Java calls PL/SQL

In `service/PlsqlService.java`:

- Procedures → `SimpleJdbcCall` with `.withCatalogName("PKG_WORKSPHERE")`, declared parameters, **bind variables only** (no string concatenation → no SQL injection).
- The function → a plain `SELECT PKG_WORKSPHERE.FN_GET_LEAVE_BALANCE(?, ?) FROM dual` via `JdbcTemplate`.

## Verify PL/SQL directly (SQL*Plus / SQL Developer)

```sql
-- remaining balance for employee 3, year 2026
SELECT PKG_WORKSPHERE.FN_GET_LEAVE_BALANCE(3, 2026) FROM dual;

-- monthly attendance
SET SERVEROUTPUT ON
DECLARE p NUMBER; a NUMBER; h NUMBER;
BEGIN
  PKG_WORKSPHERE.PRC_CALCULATE_MONTHLY_ATTENDANCE(3, 12, 2026, p, a, h);
  DBMS_OUTPUT.PUT_LINE('present=' || p || ' absent=' || a || ' half=' || h);
END;
/

-- approving beyond the balance raises ORA-20001
BEGIN PKG_WORKSPHERE.PRC_APPROVE_LEAVE(999999, 1); END;
/
```

## `ddl-auto`: `none` vs `validate`

The app defaults to `spring.jpa.hibernate.ddl-auto: none` — Flyway owns the schema and Hibernate trusts it, so startup never fails on a type nuance.

`validate` (Hibernate also asserts the schema matches the entity mappings) is stricter and good production practice, but Oracle maps a few Java types in ways that can trip validation (notably `LocalTime` → `DATE`). To try it, set `ddl-auto: validate`; if it complains about `CHECK_IN`/`CHECK_OUT`, either revert to `none` or change those columns/fields to align. Flyway always owns the schema either way.
