# SmartSlot — Security Guidelines

## Password Hashing

- Use PBKDF2-HMAC-SHA256 with unique random salt (≥16 bytes), adequate iterations (tune for ~100ms verify on target hardware), and constant-time comparison
- Or a reviewed Argon2id library if approved later
- Never store plaintext, MD5, SHA-1, or unsalted SHA-256 passwords

## Credential Management

- Desktop persistence (preferred for operator demos):
  - Non-secret settings: `%LOCALAPPDATA%\SmartSlot\database-settings.json`
  - Password: Windows DPAPI blob under `%LOCALAPPDATA%\SmartSlot\secrets\` (never plaintext JSON)
  - Save is disabled when DPAPI/secure store is unavailable
- Environment variables remain supported for development and live IT:
  - `SMARTSLOT_DB_URL`
  - `SMARTSLOT_DB_USER`
  - `SMARTSLOT_DB_PASSWORD`
- Precedence: if any `SMARTSLOT_DB_*` variable is present → environment only (no silent local fallback when incomplete)
- `.env.example` contains placeholders only
- Real `.env` / secret files / `*.dpapi` are Gitignored
- Java does not auto-load `.env`
- Never paste passwords into chat or Cursor prompts
- Never implement custom encryption with a hardcoded key
- `AppConfig` preserves database passwords exactly as supplied, including legitimate leading/trailing whitespace
- `AppConfig.requireCompleteDatabaseConfig()` rejects blank password, non-`smartslot_db` URLs, `useSSL=false`, and `allowPublicKeyRetrieval=true`
- JDBC diagnostics print sanitized SQLState/vendorCode/category; never credentials or credential length
- Live IT profile (`-Pdb-it`) verifies runtime grants are DML-only on `smartslot_db` via `SHOW GRANTS`
- `UserAccount.toString()` must omit password hashes
- Guides: `docs/SMARTSLOT_STARTUP_AND_CONFIGURATION_GUIDE.md`, `docs/SMARTSLOT_DATABASE_STARTUP_REMEDIATION_REPORT.md`

## SQL Injection Prevention

- Prepared statements for all parameterized SQL
- No string concatenation of user input into queries

## Least-Privilege Database Access

- Runtime: `smartslot_app` with SELECT/INSERT/UPDATE/DELETE on `smartslot_db` only
- DDL/migrations: administrator account outside the application
- Never embed MySQL administrative account names or passwords in runtime code (use `smartslot_app` only at runtime)

## Session Handling

- Server-side/in-memory session for desktop app
- Clear on logout
- Do not persist raw passwords in session objects

## Logging Restrictions

- Never log passwords, connection strings with credentials, or hashes suitable for offline attack beyond necessity
- Prefer `hasDatabasePassword=true/false` style flags

## Git Secret Protection

- `.gitignore` excludes `.env`, credential files, local property secrets
- Review `git status` before any future commit
- Operate only inside the SmartSlot repository root (never the parent home directory Git scope)

## Database Transport Security

- Prefer TLS when talking beyond trusted localhost
- Default Phase 1 URL does **not** set `useSSL=false` or `allowPublicKeyRetrieval=true`
- If local MySQL requires insecure flags, document risk and limit to loopback before enabling

## Exception Messages

- User dialogs: safe summaries
- Logs: technical detail without secrets
- No raw stack traces in UI

## Secure Defaults

- Fail closed on auth
- Validate all external/UI input (length, format, ranges)
- Disable unused dangerous operations in MVP

## Backup and Recovery

- Recommend periodic mysqldump of `smartslot_db` only
- Store backups outside Git
- Do not dump unrelated schemas

## UNRELATED_COHOSTED_APP Isolation

- No shared application users with UNRELATED_COHOSTED_APP
- No password resets of shared server accounts for SmartSlot convenience
- No cross-database queries

## Phase 2 closure notes (2026-12-01)

- Runtime remains `smartslot_app@localhost` DML-only against `smartslot_db`
- ADR-025 app-side timetable parent checks do not replace DB integrity for direct SQL
- Do not enable/disable `foreign_key_checks` or change `innodb_native_foreign_keys` for SmartSlot convenience
- Credentials stay in the private environment only; never commit `.env` or passwords

## Phase 3 authentication notes

- Store only PBKDF2-HMAC-SHA256 encodings (`pbkdf2-sha256$1$iterations$salt$key`)
- Default 600,000 iterations; 16-byte salt; 32-byte key; constant-time compare
- Minimum password length 15; never trim or silently truncate
- Generic invalid-credentials messages; process-local throttle is not distributed protection
- First admin via `AdminBootstrap` only with explicit authorization; no default passwords
- Never log passwords, hashes, or raw credentials
- Phase 3 closed 2026-12-02 with one legitimate ACTIVE ADMIN (id=62, username=`admin`); do not re-bootstrap or delete
- ADR-025 composite FK / DAO parent-consistency limitations remain in force
