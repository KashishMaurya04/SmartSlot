# Stage 2C Operator Runbook (Corrected — Native Authentication)

**Canonical migration SHA-256 (corrected after ERROR 3818 / ADR-016):**

`D38967B686EAAECEDDAAC8F6F8C27A3307F4E5D985AB0EA51DD72429BA5236B8`

**Original failed apply SHA-256 (historical):**

`C3D03BDA405B30E504D4682C52841891A942067B061B20A5EFA7F143B93FBD7C`

**File:** `database/migrations/V001__initial_schema.sql`
**Incident:** `stage2c_migration_incident_3818.md` — do not re-apply full V001 against a partial schema.

**Security rules**

- Use native MySQL password prompts only (`mysql -p`, `mysql_config_editor --password`).
- Never put passwords in Cursor chat, SQL files, PowerShell scripts, command-line arguments, `MYSQL_PWD`, plaintext `.cnf` files, logs, or Git.
- Do not use `mysql --force`.
- Do not use interactive `SOURCE` as the migration apply mechanism (this client has no `--abort-source-on-error`).
- Do not create `'smartslot_app'@'%'`.
- Stop before Stage 2D (no seeds).

Optional local preflight (no credentials):

```powershell
cd <SmartSlot-repo-root>
powershell -NoProfile -ExecutionPolicy Bypass -File .\database\provisioning\stage2c_provision.ps1
```

---

## Stage 1 — Verify workspace and migration hash (PowerShell)

```powershell
cd <SmartSlot-repo-root>
Get-FileHash .\database\migrations\V001__initial_schema.sql -Algorithm SHA256
(Select-String -Path .\database\migrations\V001__initial_schema.sql -Pattern 'CREATE TABLE' -AllMatches).Matches.Count
```

Expect hash `C3D03BDA...B93FBD7C` and count `16`.

---

## Stage 2 — Authenticate privately as local_mysql_admin (PowerShell → MySQL)

```powershell
mysql -u local_mysql_admin -p --host=127.0.0.1 --port=3306
```

Enter the password at the MySQL prompt only.

```sql
SELECT VERSION(), USER(), CURRENT_USER(), @@port;
```

Expected pattern: `VERSION()` = `26.10.0`, `USER()` = `local_mysql_admin@localhost`, `CURRENT_USER()` = `local_mysql_admin@%`, port `3306`.

---

## Stage 3 — Recheck SmartSlot existence (MySQL interactive)

```sql
SELECT SCHEMA_NAME
FROM INFORMATION_SCHEMA.SCHEMATA
WHERE SCHEMA_NAME = 'smartslot_db';

SELECT User, Host
FROM mysql.user
WHERE User = 'smartslot_app';
```

| Result | Action |
|---|---|
| Either query returns rows | **STOP.** Do not DROP/overwrite. Report for recovery proposal. |
| Both empty | Continue |

---

## Stage 4 — Create database (MySQL interactive)

```sql
CREATE DATABASE smartslot_db
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;

SELECT SCHEMA_NAME,
       DEFAULT_CHARACTER_SET_NAME,
       DEFAULT_COLLATION_NAME
FROM INFORMATION_SCHEMA.SCHEMATA
WHERE SCHEMA_NAME = 'smartslot_db';

SELECT COUNT(*) AS base_table_count
FROM INFORMATION_SCHEMA.TABLES
WHERE TABLE_SCHEMA = 'smartslot_db'
  AND TABLE_TYPE = 'BASE TABLE';
```

Expect `utf8mb4` / `utf8mb4_unicode_ci` and `base_table_count = 0`.

You may exit the interactive session after Stage 5 if preferred (`exit`).

---

## Stage 5 — Create runtime account + grants (MySQL interactive)

```sql
CREATE USER 'smartslot_app'@'localhost' IDENTIFIED BY RANDOM PASSWORD;

GRANT SELECT, INSERT, UPDATE, DELETE
ON smartslot_db.*
TO 'smartslot_app'@'localhost';

SHOW GRANTS FOR 'smartslot_app'@'localhost';
```

Store the generated password privately. Do not paste it into Cursor.

Expected grants: only `SELECT`, `INSERT`, `UPDATE`, `DELETE` on `smartslot_db.*`.

---

## Stage 6 — Apply V001 in batch without `--force` (Windows CMD + login-path)

### Why not `mysql -p < V001.sql`?

With stdin redirected from a file, MySQL client `-p` (password prompt) reads the **password from the redirected stdin** (the SQL file), not from the console. That is unsafe and fails authentication. Do **not** use that pattern.

### Why not interactive `SOURCE`?

This MySQL 26.10 client does not advertise `--abort-source-on-error`. Interactive `SOURCE` can continue after SQL errors. Stage 2C requires abort-on-error batch apply.

### Approved batch procedure (encrypted login-path; no project plaintext password file)

In a **new** PowerShell window:

```powershell
mysql_config_editor set --login-path=smartslot_stage2c_admin --host=127.0.0.1 --port=3306 --user=local_mysql_admin --password
```

Enter the `local_mysql_admin` password when `mysql_config_editor` prompts.

Then apply from **PowerShell** (CMD redirection for the SQL file; capture exit code immediately — do **not** append `& echo %ERRORLEVEL%` on the same `cmd /c` line):

```powershell
cmd.exe /c 'mysql --login-path=smartslot_stage2c_admin --database=smartslot_db --batch --raw --default-character-set=utf8mb4 < "<SmartSlot-repo-root>\database\migrations\V001__initial_schema.sql"'
$migrationExitCode = $LASTEXITCODE
Write-Host "MYSQL_EXIT_CODE=$migrationExitCode"
```

Or run `database\provisioning\stage2c_apply_v001.cmd` (captures `%ERRORLEVEL%` on the next line after `mysql`).

Expect `MYSQL_EXIT_CODE=0`.

On non-zero: **STOP.** Capture MySQL error text, list tables already created in `smartslot_db`, and wait for an approved recovery plan. Do not re-run the full migration blindly. DDL may have partially committed.

Remove the temporary login path:

```powershell
mysql_config_editor remove --login-path=smartslot_stage2c_admin
```

---

## Stage 7 — Verify 16 tables, constraints, empty baseline (MySQL interactive)

```powershell
mysql -u local_mysql_admin -p --host=127.0.0.1 --port=3306
```

```sql
SOURCE <SmartSlot-repo-root>/database/provisioning/stage2c_post_schema_verify.sql
SOURCE <SmartSlot-repo-root>/database/provisioning/stage2c_empty_baseline.sql
```

Expect:

- Exactly **16** base tables
- Engine **InnoDB**
- Collation **utf8mb4_unicode_ci** (or table collation consistent with utf8mb4_unicode_ci)
- All `COUNT(*)` = **0**

Optional deeper checks (read-only):

```sql
SOURCE <SmartSlot-repo-root>/database/verification/01_schema_checks.sql
```

---

## Stage 8 — Runtime connectivity (new PowerShell window)

```powershell
mysql -u smartslot_app -p --host=127.0.0.1 --port=3306 --database=smartslot_db
```

```sql
SELECT DATABASE(), USER(), CURRENT_USER(), VERSION();
SELECT 1 AS connectivity_test;
SHOW GRANTS;
```

Expect `DATABASE()` = `smartslot_db` and identity `smartslot_app@localhost` (TCP may show `USER()` as `smartslot_app@localhost`). Grants must remain DML-only on `smartslot_db.*`.

If authentication resolves to a non-localhost account shape unexpectedly: **STOP.** Do not create `@%`.

---

## Stage 9 — Stop (Mandatory Approval Gate 2)

- Do not execute seed scripts.
- Do not begin JDBC / DAO / Stage 2D.
- Do not commit or push.
- Paste **non-secret** results into Cursor only.
