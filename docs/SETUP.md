# Setup Guide

This machine currently has **no JDK, Maven or Oracle** installed. Follow these one-time steps, then run the app. (Tests need none of this — `mvn test` uses in-memory H2.)

---

## 1. Install the JDK (Java 17)

Download an OpenJDK 17 build (Eclipse Temurin is a good choice) and install it, or on Windows with winget:

```powershell
winget install EclipseAdoptium.Temurin.17.JDK
```

Verify in a **new** terminal:

```powershell
java -version    # should report 17.x
```

If `java` is not found, set `JAVA_HOME` to the JDK folder and add `%JAVA_HOME%\bin` to `PATH`.

## 2. Install Maven

```powershell
winget install Apache.Maven
mvn -version
```

(Alternatively use the Maven Wrapper if you add one later: `./mvnw`.)

## 3. Install Oracle Database XE 21c

1. Download **Oracle Database 21c Express Edition (XE)** for Windows from Oracle's website (free).
2. Run the installer. Note the password you set for the SYS/SYSTEM accounts.
3. XE creates a pluggable database with the service name **`XEPDB1`** on port **1521**.

Quick check with SQL*Plus:

```powershell
sqlplus sys/<your-sys-password>@localhost:1521/XEPDB1 as sysdba
```

## 4. Create the application's least-privilege schema user

The app must **not** connect as SYS/SYSTEM. Create a dedicated user with only the privileges it needs. Connected as SYSDBA to `XEPDB1`:

```sql
CREATE USER worksphere IDENTIFIED BY "Work$phere_123";

-- Least privilege: just enough to create its own objects and run.
GRANT CREATE SESSION,
      CREATE TABLE,
      CREATE SEQUENCE,
      CREATE PROCEDURE,
      CREATE TRIGGER,
      CREATE VIEW
  TO worksphere;

-- Space to store data (no system privileges granted).
ALTER USER worksphere QUOTA UNLIMITED ON USERS;
```

> We deliberately do **not** grant DBA. This is OWASP A01/least-privilege in practice.

## 5. Provide local secrets (never committed)

```powershell
copy src\main\resources\application-local.yml.example src\main\resources\application-local.yml
```

Edit `application-local.yml` and set:

- `spring.datasource.password` → the `worksphere` DB password (e.g. `Work$phere_123`).
- `worksphere.jwt.secret` → a Base64 string of at least 32 bytes. Generate one:

```powershell
[Convert]::ToBase64String((1..48 | % { Get-Random -Max 256 }))
```

(Alternatively set `DB_PASSWORD` and `JWT_SECRET` as environment variables instead of using the file.)

## 6. Run

```powershell
mvn spring-boot:run
```

On first start, **Flyway** applies `V1` (tables), `V2` (PL/SQL) and `V3` (seed data); the app then seeds the three demo login accounts. Open <http://localhost:8080> and sign in as `admin / Admin@12345`.

## 7. (Optional) Enable HTTPS/TLS locally

Generate a self-signed PKCS12 keystore with the JDK's `keytool`:

```powershell
keytool -genkeypair -alias worksphere -keyalg RSA -keysize 2048 -storetype PKCS12 ^
  -keystore keystore.p12 -validity 365 -dname "CN=localhost" -storepass changeit
```

Then add to `application-local.yml`:

```yaml
server:
  port: 8443
  ssl:
    enabled: true
    key-store: classpath:keystore.p12   # or an absolute path
    key-store-type: PKCS12
    key-store-password: changeit
    key-alias: worksphere
  servlet:
    session:
      cookie:
        secure: true    # cookies only sent over HTTPS
```

The app now serves on <https://localhost:8443> and the HSTS header becomes effective.

---

## Troubleshooting

- **`ORA-12541 / connection refused`** — the Oracle listener/service isn't up. Start the `OracleServiceXE` Windows service and confirm the service name is `XEPDB1`.
- **Flyway fails on a PL/SQL object** — check the object compiled; each PL/SQL block in `V2__plsql.sql` ends with a line containing only `/`.
- **Hibernate schema validation error** — the app defaults to `spring.jpa.hibernate.ddl-auto: none` to avoid this. See [DATABASE.md](DATABASE.md) if you want to turn on `validate`.
- **`worksphere.jwt.secret is not set`** — you skipped step 5; the secret must be present and Base64-encoded.
