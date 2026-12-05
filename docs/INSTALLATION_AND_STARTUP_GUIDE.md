# SmartSlot — Installation and Startup Guide

**Audience:** Examiner / operator installing for demonstration
**OS:** Windows 10/11
**Related:** `SMARTSLOT_STARTUP_AND_CONFIGURATION_GUIDE.md`, `RELEASE_PACKAGING_GUIDE.md`

---

## Prerequisites

| Component | Requirement |
|---|---|
| Java | **21** LTS on `PATH` (`java -version`) |
| MySQL | Local server with database `smartslot_db` and runtime user `smartslot_app@localhost` |
| Maven | **3.9+** only for development builds — **not** required to run the packaged JAR |
| Cursor / IDE | **Not** required for demonstration launch |

Java and MySQL must already be installed and provisioned for this project. Schema provisioning is an admin-only historical step (`database/migrations/V001__initial_schema.sql`); do not re-run destructive SQL for a demo.

---

## Option A — Packaged demonstration distribution (preferred for demo day)

1. Obtain folder `dist\SmartSlot-0.1.0-SNAPSHOT\` (contains `SmartSlot.jar`, `Start-SmartSlot.ps1`, docs, licenses).
2. Open PowerShell:

```powershell
cd <SmartSlot-repo-root>\dist\SmartSlot-0.1.0-SNAPSHOT
.\Start-SmartSlot.ps1
```

3. On first use for this Windows user: if connection fails, use **Database settings…** on the login screen → enter JDBC URL / user / password → **Test connection** → **Save** (password protected with Windows DPAPI under `%LOCALAPPDATA%\SmartSlot`).
4. Subsequent launches reuse the saved local store — no repeated password entry and no Maven compile.

---

## Option B — Development tree launcher

```powershell
cd <SmartSlot-repo-root>
.\Start-SmartSlot.ps1
```

Useful switches:

| Switch | Purpose |
|---|---|
| `-DetectOnly` | Check Java/Maven detection without launching UI |
| `-SkipBuild` | Skip Maven package when classes are already built |

---

## Database credentials (security)

- Runtime application uses **`smartslot_app@localhost`** only — never `root` in app config.
- Passwords are **never** bundled in the distribution.
- DPAPI files are **per Windows user / machine**. Do not copy another user’s `%LOCALAPPDATA%\SmartSlot` folder.
- Optional override: complete set of `SMARTSLOT_DB_URL`, `SMARTSLOT_DB_USER`, `SMARTSLOT_DB_PASSWORD` (incomplete env does not fall back silently).

---

## Startup troubleshooting (summary)

| Symptom | Action |
|---|---|
| `java` not found | Install/configure Java 21; reopen PowerShell |
| Connection refused | Start MySQL service; confirm port 3306 |
| Access denied / wrong DB | Database settings → Test → Save; confirm `smartslot_db` |
| Schema identity failure | Do not “fix” by pointing at another database; restore from approved backup only under separate authorization |
| Login fails | Confirm admin credentials; do not re-run `AdminBootstrap` during demo |

Full contingency: `DEMONSTRATION_FAILURE_RECOVERY_GUIDE.md`.

---

## Shutdown

Close the main window normally. The application lifecycle closes JDBC resources on exit. Prefer graceful close over killing the process mid-solve.
