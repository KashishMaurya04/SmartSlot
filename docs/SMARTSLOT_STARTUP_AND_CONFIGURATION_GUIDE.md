# SmartSlot — Startup and Database Configuration Guide

## First-time configuration (recommended)

1. Confirm MySQL is running (service `MySQL2610` or equivalent) and port `3306` is listening.
2. Open a PowerShell window and run:

```powershell
cd <SmartSlot-repo-root>
.\Start-SmartSlot.ps1
```

3. When Database settings appears:
   - Host: `127.0.0.1`
   - Port: `3306`
   - Database: `smartslot_db` (fixed)
   - Username: `smartslot_app`
   - Password: enter the runtime account password exactly (whitespace preserved)
   - Enable **Remember configuration**
   - Click **Test connection**, then **Save configuration**
4. Sign in with the administrator username/password (application auth — not the DB password).

Credentials are stored under `%LOCALAPPDATA%\SmartSlot` with the password protected by Windows DPAPI. Nothing is written to Git or launcher scripts.

## Subsequent launches

```powershell
cd <SmartSlot-repo-root>
.\Start-SmartSlot.ps1
```

Or, after a prior build:

```powershell
.\Start-SmartSlot.ps1 -SkipBuild
```

Expected flow: automatic configuration load → startup verification → administrator login. No need to re-enter `SMARTSLOT_DB_*` variables.

### Launcher notes (Windows PowerShell 5.1)

- Works under Windows PowerShell 5.1 and PowerShell 7.
- `java -version` / `mvn -version` write to stderr by design; the launcher captures that output without treating stderr alone as failure.
- Optional toolchain check (no UI): `.\Start-SmartSlot.ps1 -DetectOnly`
- Regression helper: `.\scripts\Verify-SmartSlotLauncher.ps1`

## Updating saved credentials

On the login screen, click **Database settings…**, enter the new password, Test, then Save.

## Development / Maven / integration tests

Environment variables remain supported and take precedence:

```powershell
$env:SMARTSLOT_DB_URL = "jdbc:mysql://127.0.0.1:3306/smartslot_db?serverTimezone=Asia/Kolkata&characterEncoding=UTF-8"
$env:SMARTSLOT_DB_USER = "smartslot_app"
$env:SMARTSLOT_DB_PASSWORD = "<password>"   # set privately; do not paste into chat
mvn -q exec:java
```

If any `SMARTSLOT_DB_*` variable is set but incomplete, SmartSlot will **not** silently use the local store — fix or unset the env vars.

Offline `mvn clean verify` does not require a live database.

Live Failsafe (`-Pdb-it`) still expects env credentials as documented in the managed IT procedures.

## Troubleshooting

| Symptom | Action |
|---|---|
| Database configuration missing | Open Database settings and save |
| Database server unavailable | Start MySQL; confirm port 3306 |
| Database credentials rejected | Re-enter `smartslot_app` password in Database settings |
| SmartSlot database not found | Ensure schema `smartslot_db` exists (admin provisioning — not done by the app) |
| Required schema unavailable | Apply approved migrations (admin-only) |
| Connection timed out | Check host/port/firewall; confirm MySQL listens on loopback |
| Explicit env incomplete | Unset `SMARTSLOT_DB_*` or supply a complete env set |
| `NativeCommandError` on `java -version` in older launcher | Update to current `Start-SmartSlot.ps1` (Process-based capture); or run `-DetectOnly` to confirm |
| Maven/Java not found | Install Java 21 and Maven 3.9+ on PATH, then retry |

## Security notes

- Never commit `.env`, DPAPI blobs, or passwords
- Never paste passwords into chat or Cursor prompts
- Do not enable `useSSL=false` or `allowPublicKeyRetrieval=true` merely to bypass errors
- Administrator bootstrap (`AdminBootstrap`) is separate and must not be re-run after the admin exists
