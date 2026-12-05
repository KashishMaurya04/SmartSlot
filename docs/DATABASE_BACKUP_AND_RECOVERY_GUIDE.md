# SmartSlot — Database Backup and Recovery Guide

**Scope:** `smartslot_db` only
**Safety:** Never restore over the live demonstration database without separate authorization.
**Sensitivity:** Dumps may contain PBKDF2 password hashes and academic data — treat as confidential; never commit; never place under `docs/`, `src/`, or public submission packages.

---

## B1 — Read-only verification (authorized)

Uses existing managed audit tooling and `AppConfigResolver` (env or DPAPI). Passwords are not printed.

```powershell
cd <SmartSlot-repo-root>
Remove-Item Env:SMARTSLOT_DB_URL,Env:SMARTSLOT_DB_USER,Env:SMARTSLOT_DB_PASSWORD -ErrorAction SilentlyContinue
mvn -q -DskipTests package exec:java "-Dexec.mainClass=com.smartslot.tools.ManagedDatasetAudit" "-Dsmartslot.audit.mode=verify"
```

**Expected baseline (accepted 2026-12-05 / re-verified Phase 8):** `VERIFY_OK demonstration_dataset=883` across **16** tables; drafts **184 / 185 / 212**; solvers **109 / 110 / 155**; `timetable_entries_total=189`; `substitutions=0`.

If counts differ, report the difference and **do not** modify records to match.

---

## B2 — Logical backup method (selected)

### Why JDBC logical dump

| Method | Notes |
|---|---|
| `mysqldump` | Requires client binary + interactive auth; may need privileges beyond DML |
| **JDBC logical backup** (`LogicalDatabaseBackup`) | Uses existing `smartslot_app` SELECT/DML grants; credentials via AppConfigResolver; no password on CLI |

Tool: `com.smartslot.tools.LogicalDatabaseBackup`
Output recommendation: `<SmartSlot-repo-root>\_backups\` (gitignored). Tool refuses paths under `target/`, `src/`, or `docs/`.

### Backup command

```powershell
cd <SmartSlot-repo-root>
$stamp = Get-Date -Format "yyyyMMdd-HHmmss"
$out = "<SmartSlot-repo-root>\_backups\smartslot_db-logical-$stamp.sql"
New-Item -ItemType Directory -Force -Path (Split-Path $out) | Out-Null
mvn -q -DskipTests package exec:java `
  "-Dexec.mainClass=com.smartslot.tools.LogicalDatabaseBackup" `
  "-Dsmartslot.backup.out=$out"
```

Successful console markers include `BACKUP_OK`, `tables=16`, `total_rows=…`, `sha256=…`, `bytes=…`.

### Phase 8 executed backup (operator machine)

| Field | Value |
|---|---|
| Path | `<SmartSlot-repo-root>\_backups\smartslot_db-logical-20261205-131055.sql` |
| Tables | 16 |
| Rows | 883 |
| Size | 215965 bytes |
| SHA-256 | `cad680667b8257ef2907af2a0fa0bf36466713331270b1fc4b56378b3285eb4b` |
| Git | Ignored via `_backups/` |

Verify hash later:

```powershell
Get-FileHash "<SmartSlot-repo-root>\_backups\smartslot_db-logical-20261205-131055.sql" -Algorithm SHA256
```

---

## Backup scope and limitations

- **Included:** Data rows for the approved 16 base tables (INSERT reconstruction from SELECT).
- **Not a binary InnoDB physical backup.**
- **Does not** dump MySQL users/grants, server config, or other databases (UNRELATED_COHOSTED_APP must never be included).
- **Restore capability** depends on an account that can `INSERT` into an empty/compatible schema; the runtime app user may lack `CREATE` / `DROP`. Schema recreation remains admin-only.

---

## B3 — Recovery documentation (not executed against live DB)

### Prerequisites (restore drill — separate authorization)

1. Isolated MySQL instance or separately named database (never UNRELATED_COHOSTED_APP).
2. Schema applied from `database/migrations/V001__initial_schema.sql` by an authorized admin account.
3. Runtime grants for `smartslot_app` as documented in provisioning guides.
4. Backup file integrity confirmed via SHA-256.
5. Application DPAPI/env credentials reconfigured to the restore target.

### Conceptual restore procedure (operator-controlled)

1. Create empty target database (admin).
2. Apply V001 DDL (admin).
3. Load logical dump with `FOREIGN_KEY_CHECKS` handling as in the dump header (admin or sufficiently privileged account).
4. Re-run read-only `ManagedDatasetAudit` verify against the restore target.
5. Point SmartSlot Database settings at the restored database; Test → Save.

### Post-restore integrity checks

- `VERIFY_OK` row totals and draft/solver identities as expected for that backup.
- Application login with known admin account.
- Spot-check timetable draft load.

### Credential reconfiguration

After restore to a new machine/user: open **Database settings…**, enter URL/user/password for the restore target, Test, Save (DPAPI). Do not transplant another user’s DPAPI files.

### Explicit claim boundary

**Restore was not executed** over the current live `smartslot_db` during Phase 8. Do not claim restore testing unless performed in an authorized isolated environment.

---

## Authorization gate (mysqldump alternative)

If an operator prefers `mysqldump` and the current account lacks required privileges, stop and request admin-assisted dump of **`smartslot_db` only**, using interactive authentication that does not place passwords on the command line or in scripts committed to Git.
