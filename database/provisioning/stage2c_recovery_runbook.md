# Stage 2C — Forward-Only Recovery Runbook

**Status:** Executed successfully in Stage 2C. Keep as the audited recovery procedure; do not re-run without a new incident and approval.

| Artifact | SHA-256 |
|---|---|
| Canonical V001 (corrected) | `D38967B686EAAECEDDAAC8F6F8C27A3307F4E5D985AB0EA51DD72429BA5236B8` |
| Recovery script `stage2c_recovery_v001.sql` | `D3FE9DFD6F8C6DA7192696ED1D93BD168514C11F8C2010FF329AA4C71917D76F` |

Recovery creates only: `timetables`, `timetable_entries`, `faculty_leaves`, `substitutions`, `solver_runs` (+ their indexes).

---

## Pre-apply checks (PowerShell)

```powershell
Get-FileHash "<SmartSlot-repo-root>\database\migrations\V001__initial_schema.sql" -Algorithm SHA256
Get-FileHash "<SmartSlot-repo-root>\database\provisioning\stage2c_recovery_v001.sql" -Algorithm SHA256
mysql_config_editor print --login-path=smartslot_stage2c_admin
```

Expect V001 and recovery hashes to match the table above.
Login-path must **not** already exist (do not overwrite).

---

## Temporary login-path

```powershell
mysql_config_editor set --login-path=smartslot_stage2c_admin --host=127.0.0.1 --port=3306 --user=local_mysql_admin --password
```

Enter `local_mysql_admin` password privately. Never paste into Cursor.

```powershell
mysql_config_editor print --login-path=smartslot_stage2c_admin
```

---

## Apply recovery (batch, no `--force`, immediate exit code)

```powershell
cmd.exe /c 'mysql --login-path=smartslot_stage2c_admin --database=smartslot_db --batch --raw --default-character-set=utf8mb4 < "<SmartSlot-repo-root>\database\provisioning\stage2c_recovery_v001.sql"'
$migrationExitCode = $LASTEXITCODE
Write-Host "MYSQL_EXIT_CODE=$migrationExitCode"
```

Recorded Stage 2C result: `MYSQL_EXIT_CODE=0`. On any future non-zero: **STOP**. Do not re-run blindly. Capture error text and partial table list.

---

## Mandatory login-path cleanup (success or failure)

```powershell
mysql_config_editor remove --login-path=smartslot_stage2c_admin
mysql_config_editor print --login-path=smartslot_stage2c_admin
```

---

## Post-recovery verification (admin)

```powershell
mysql -u local_mysql_admin -p --host=127.0.0.1 --port=3306
```

```sql
SOURCE <SmartSlot-repo-root>/database/provisioning/stage2c_post_recovery_verify.sql;
```

Expected Stage 2C acceptance target: **16** tables, InnoDB, utf8mb4_unicode_ci, all `COUNT(*)` = 0.

---

## Runtime connectivity (new PowerShell window)

```powershell
mysql -u smartslot_app -p --host=127.0.0.1 --port=3306 --database=smartslot_db
```

```sql
SELECT DATABASE(), USER(), CURRENT_USER(), VERSION();
SELECT 1 AS connectivity_test;
SHOW GRANTS;
```

---

## Failure handling

1. Stop immediately.
2. Report MySQL error code/message (no secrets).
3. List `smartslot_db` base tables actually present.
4. Do not DROP/TRUNCATE/recreate existing objects.
5. Do not disable FK checks or use `--force`.
6. Still remove the temporary login-path.
7. Wait for an approved targeted repair plan.

## Historical note

- Temporary login-path `smartslot_stage2c_admin` was removed after the successful Stage 2C recovery.
- Runtime account connectivity was later re-verified successfully after a private password reset.
