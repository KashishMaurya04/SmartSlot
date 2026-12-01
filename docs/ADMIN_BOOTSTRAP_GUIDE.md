# SmartSlot — Administrator Bootstrap Guide

## Purpose

Create the **first** `ADMIN` / `ACTIVE` row in `smartslot_db.users` using PBKDF2 password hashing.

Do **not** run this utility without explicit operator authorization.

## Prerequisites

- Phase 2 baseline intact (users=0, total=687) unless intentionally post-bootstrap.
- Environment variables set privately: `SMARTSLOT_DB_URL`, `SMARTSLOT_DB_USER`, `SMARTSLOT_DB_PASSWORD`
- Do not paste passwords into Cursor chat.

## Command

```powershell
mvn -q exec:java "-Dexec.mainClass=com.smartslot.tools.AdminBootstrap"
```

If Maven has no secure console, a Swing dialog collects username, display name, and passwords (masked).

Confirm with `YES` (console) or the confirmation dialog (Swing).

## Password policy

- Minimum 15 characters; maximum 128
- Passphrases allowed
- Not trimmed; not silently truncated
- No hardcoded or default password

## After success

- Expected: `users=1`, total records **688**
- Verify:

```powershell
mvn -q exec:java "-Dexec.mainClass=com.smartslot.tools.ReadOnlyJdbcSmokeProbe" "-Dsmartslot.smoke.mode=phase3-admin"
```

## Current environment (2026-12-02)

Bootstrap already completed successfully:

- Administrator id **62**, username `admin`, display name SmartSlot Administrator
- Baseline **688** / users=1 verified by dual Failsafe runs and `phase3-admin` smoke

**Do not re-run AdminBootstrap** against this database.

## Safety

- Refuses if any user already exists
- Uses MySQL `GET_LOCK('smartslot.first_admin_bootstrap')` serialization
- Does not overwrite accounts
- Does not auto-run from `SmartSlotApplication`
