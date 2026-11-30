# SmartSlot Runtime User Provisioning Instructions

**Execute only after Gate 1 approval and Stage 2C authorization.**
**Administrative identity:** `local_mysql_admin` (native MySQL password prompt only).
**Canonical operator sequence:** `database/provisioning/stage2c_runbook.md`
**Do not modify UNRELATED_COHOSTED_APP accounts or grants.**
**Do not use `mysql --force`.**
**Do not write passwords into plaintext option files, scripts, Git, or Cursor chat.**

## Preconditions (stop if unexpected)

Authenticate interactively:

```powershell
mysql -u local_mysql_admin -p --host=127.0.0.1 --port=3306
```

Then run:

```sql
SELECT SCHEMA_NAME
FROM INFORMATION_SCHEMA.SCHEMATA
WHERE SCHEMA_NAME = 'smartslot_db';

SELECT User, Host
FROM mysql.user
WHERE User = 'smartslot_app';
```

| Finding | Action |
|---|---|
| `smartslot_db` exists | **STOP.** Inspect only SmartSlot metadata with permission. Do **not** DROP/recreate. |
| `smartslot_app` exists (any host) | **STOP.** Review grants with permission. Do **not** silently reset password. |
| Neither exists | Continue |

Never access UNRELATED_COHOSTED_APP schemas.

## Step 1 — Create database

```sql
CREATE DATABASE smartslot_db
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;

SHOW CREATE DATABASE smartslot_db;
```

Verify charset `utf8mb4` and collation `utf8mb4_unicode_ci`.

## Step 2 — Create runtime user (server-generated password)

```sql
CREATE USER 'smartslot_app'@'localhost'
  IDENTIFIED BY RANDOM PASSWORD;

GRANT SELECT, INSERT, UPDATE, DELETE
  ON smartslot_db.*
  TO 'smartslot_app'@'localhost';
```

Store the generated password privately.
Do **not** grant CREATE/ALTER/DROP/FILE/SUPER/GRANT OPTION/global privileges.
Do **not** create `'smartslot_app'@'%'`.

## Step 3 — Verify grants

```sql
SHOW GRANTS FOR 'smartslot_app'@'localhost';
SELECT USER(), CURRENT_USER();
```

## Step 4 — Apply schema (admin only; batch abort-on-error)

Do **not** use interactive `SOURCE` for V001 on this client (no `--abort-source-on-error`).
Do **not** use `mysql -u local_mysql_admin -p ... < V001.sql` (stdin redirect steals the password prompt).

Approved Windows batch procedure:

```powershell
mysql_config_editor set --login-path=smartslot_stage2c_admin --host=127.0.0.1 --port=3306 --user=local_mysql_admin --password
```

```powershell
cmd.exe /c 'mysql --login-path=smartslot_stage2c_admin --database=smartslot_db --batch --raw --default-character-set=utf8mb4 < "<SmartSlot-repo-root>\database\migrations\V001__initial_schema.sql"'
$migrationExitCode = $LASTEXITCODE
Write-Host "MYSQL_EXIT_CODE=$migrationExitCode"
```

```powershell
mysql_config_editor remove --login-path=smartslot_stage2c_admin
```

Expect `MYSQL_EXIT_CODE=0`. On any error: **STOP.** Inventory objects in `smartslot_db` via `INFORMATION_SCHEMA`. Do not blindly re-run. Do not DROP without separate authorization.
Do not use `& echo MYSQL_EXIT_CODE=%ERRORLEVEL%` on the same `cmd /c` line (stale expansion).

Then verify:

```sql
SOURCE <SmartSlot-repo-root>/database/provisioning/stage2c_post_schema_verify.sql;
SOURCE <SmartSlot-repo-root>/database/provisioning/stage2c_empty_baseline.sql;
```

Expect **16** base tables and zero rows.

## Step 5 — Application environment (user machine; Stage 2D+ / JDBC later)

Set Windows user environment variables (not committed) only when JDBC work is authorized:

- `SMARTSLOT_DB_URL=jdbc:mysql://127.0.0.1:3306/smartslot_db?serverTimezone=Asia/Kolkata&characterEncoding=UTF-8`
- `SMARTSLOT_DB_USER=smartslot_app`
- `SMARTSLOT_DB_PASSWORD=<<private>>`

Java does not auto-load `.env`.

## Partial DDL recovery

1. Capture the failing statement and MySQL error.
2. List `smartslot_db` tables/constraints created so far.
3. Propose a controlled repair plan for approval (never auto-DROP).
