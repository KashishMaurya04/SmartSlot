# SmartSlot — Security Guidelines

## Password Hashing

- Use PBKDF2-HMAC-SHA256 with unique random salt (≥16 bytes), adequate iterations (tune for ~100ms verify on target hardware), and constant-time comparison
- Or a reviewed Argon2id library if approved later
- Never store plaintext, MD5, SHA-1, or unsalted SHA-256 passwords

## Credential Management

- DB credentials via environment variables:
  - `SMARTSLOT_DB_URL`
  - `SMARTSLOT_DB_USER`
  - `SMARTSLOT_DB_PASSWORD`
- `.env.example` contains placeholders only
- Real `.env` / secret files are Gitignored
- Java does not auto-load `.env` unless an explicit loader is added

## SQL Injection Prevention

- Prepared statements for all parameterized SQL
- No string concatenation of user input into queries

## Least-Privilege Database Access

- Runtime: `smartslot_app` with SELECT/INSERT/UPDATE/DELETE on `smartslot_db` only
- DDL/migrations: administrator account outside the application
- Never embed `root` or `local_mysql_admin` in runtime code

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
- Operate only in `<SmartSlot-repo-root>`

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
