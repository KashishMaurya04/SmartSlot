# SmartSlot — Permanent Database Connection and Startup Configuration Remediation

**Date:** 2026-12-05
**Workspace:** `<SmartSlot-repo-root>`
**Verdict (pending operator verification):** `SMARTSLOT_PERMANENT_DATABASE_STARTUP_REMEDIATION_COMPLETE_PENDING_OPERATOR_VERIFICATION`

**Launcher compatibility (2026-12-05):** `SMARTSLOT_WINDOWS_LAUNCHER_COMPATIBILITY_FIX_COMPLETE_PENDING_OPERATOR_VERIFICATION`

## 1. Verified root cause

| Finding | Evidence | Status |
|---|---|---|
| Application loads DB config only from `SMARTSLOT_DB_*` environment variables | `AppConfig.fromEnvironment()` (pre-remediation) | **Verified** |
| Fresh PowerShell sessions have no `SMARTSLOT_DB_PASSWORD` (or URL/USER) | Agent shell: `PWD_SET=False; USER=; URL_SET=False` | **Verified** |
| MySQL service running | `MySQL2610` Status=`Running` | **Verified** |
| Port 3306 reachable on loopback | `Test-NetConnection 127.0.0.1:3306` → `TcpTestSucceeded=True` | **Verified** |
| No prior `%LOCALAPPDATA%\SmartSlot` store | Directory absent before remediation | **Verified** |
| Login path surfaces infrastructure failures as unreachable-database text | `AuthenticationService` PersistenceException → user message | **Verified** |
| Incorrect stored DB password as sole cause | Not evidenced in this investigation | Suspected only when env was set wrongly |
| Maven vs Cursor launch difference | Both inherit process env; neither persisted secrets | **Verified** (same mechanism) |

**Why the error repeated:** Environment variables set in one PowerShell session do not survive a new terminal, Cursor agent shell, or Explorer-launched process. Without a per-user persistent store, every fresh launch lacked a password → JDBC failure or incomplete config at sign-in.

## 2. Architecture implemented

```text
SMARTSLOT_DB_* env (any var present)
        │
        ▼
 AppConfigResolver ──► ENVIRONMENT (no local fallback if incomplete)
        │
        │ (no env vars)
        ▼
 %LOCALAPPDATA%\SmartSlot\database-settings.json  (non-secret)
 %LOCALAPPDATA%\SmartSlot\secrets\database-password.dpapi  (Windows DPAPI)
        │
        ▼
 AppConfig → JdbcDataSourceFactory → DatabaseStartupVerifier → Login
```

- Non-secret settings: JSON under `%LOCALAPPDATA%\SmartSlot`
- Password: Windows DPAPI (`CryptProtectData` / `CryptUnprotectData`) via JNA
- Setup UI: `DatabaseSetupDialog` (Test / Save / Retry) off the EDT
- Launcher: `Start-SmartSlot.ps1` (no hardcoded secrets; Windows PowerShell 5.1 / PowerShell 7 compatible native capture)

## 3. Configuration precedence

1. **Explicit environment** — if any of `SMARTSLOT_DB_URL`, `SMARTSLOT_DB_USER`, `SMARTSLOT_DB_PASSWORD` is present → use environment only. Incomplete/invalid env does **not** fall back to the local store.
2. **Local persistent** — otherwise load JSON + DPAPI secret when complete.
3. **Missing** — show Database settings for one-time configuration.

## 4. Startup health verification

`DatabaseStartupVerifier` (read-only):

- Configuration completeness
- Bounded JDBC connect (existing 5s connect / 30s socket timeouts)
- `DATABASE()` = `smartslot_db` and `CURRENT_USER()` starts with `smartslot_app@`
- Presence of all 16 approved base tables via `information_schema`

No provisioning, migration, seeding, account creation, or MySQL restart.

## 5. User-facing error categories

- Database configuration missing / incomplete
- Database server unavailable
- Database credentials rejected
- SmartSlot database not found
- Required schema unavailable
- Database connection timed out
- Administrator username or password incorrect

Sanitized SQLState/vendor may append for diagnostics. Passwords never appear in UI or logs.

## 6. Isolation confirmation

- UNRELATED_COHOSTED_APP not accessed
- MySQL not restarted; global settings unchanged
- No schema/migration/seed/privilege changes
- No academic data, leave, timetable activation, or AdminBootstrap changes
- No commit/push; Phase 7 not started

## 7. Remaining limitations

- Secure save requires Windows DPAPI availability (normal on the operator’s Windows 11 host)
- Explicit incomplete env blocks local fallback by design
- Live GUI first-time save and fresh-terminal login require operator verification
- Thin JAR still needs Maven/`exec:java` (or future fat JAR) for dependencies

## 8. Windows PowerShell launcher compatibility fix (2026-12-05)

**Verified defect:** under `$ErrorActionPreference = 'Stop'`, `& java -version 2>&1` wraps stderr as `ErrorRecord` and terminates with `NativeCommandError` even when Java exits 0 (version text is intentionally written to stderr).

**Fix:** `Start-SmartSlot.ps1` now uses `System.Diagnostics.Process` capture for version probes (stdout + stderr + exit code). `.cmd`/`.bat` (Maven) probes are wrapped via `cmd.exe`. Build/launch use `Start-Process -Wait -PassThru` and fail only on non-zero exit codes. `-SkipBuild` and `-DetectOnly` retained. DPAPI / config precedence unchanged.

| Check | Result |
|---|---|
| Launcher syntax (`Parser::ParseFile`) | OK |
| Fresh Windows PowerShell 5.1 `.\Start-SmartSlot.ps1 -DetectOnly` (no `SMARTSLOT_DB_*`) | exit **0** — Java/Maven lines printed |
| `scripts\Verify-SmartSlotLauncher.ps1` | exit **0** |
| `mvn clean verify` (post-fix) | **290** · Failures **0** · Errors **0** · Skipped **0** · ~31s · exit **0** |
| `git --no-pager diff --check` | exit **0** |
| Full GUI launch after DetectOnly | **Not claimed** — pending operator |

## 9. Offline verification (agent)

| Check | Result |
|---|---|
| `mvn clean verify` (startup remediation) | **290** tests · Failures **0** · Errors **0** · Skipped **0** · ~21.9s · exit **0** |
| `mvn clean verify` (launcher compatibility) | **290** · Failures **0** · Errors **0** · Skipped **0** · ~31s · exit **0** |
| `git --no-pager diff --check` | exit **0** |
| Live GUI / fresh-terminal login | **Not claimed** — pending operator |

## 10. Operator checklist

See `docs/SMARTSLOT_STARTUP_AND_CONFIGURATION_GUIDE.md`.
