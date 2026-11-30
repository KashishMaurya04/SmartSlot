# SmartSlot Database Artifacts

Version-controlled SQL and provisioning docs for **Phase 2**.

## Layout

```text
database/
  README.md
  provisioning/
    01_create_database.sql
    02_runtime_user_instructions.md
  migrations/
    V001__initial_schema.sql          # canonical 16-table DDL
  seeds/
    00_stage2d_seed_bundle.sql       # operator-reviewed transaction wrapper
    01_academic_master_data.sql       # proposed (not executed)
    02_demo_scheduling_data.sql       # proposed (not executed)
    SEED_RUNBOOK.md
  fixtures/
    feasibility/
      primary_dataset_witness.csv
      validate_primary_dataset_witness.ps1
  verification/
    01_schema_checks.sql
    02_data_integrity_checks.sql
    03_index_checks.sql
    04_seed_data_integrity_checks.sql
```

## Migration tracking

- Canonical schema version: **V001** (filename-based).
- No migration-history table (approved base table count is 16).
- After apply: expect exactly 16 base tables in `smartslot_db`.
- MySQL DDL may implicitly commit — not rollback-safe.

## Safety rules

- Never store passwords in SQL or markdown executed as scripts.
- Admin DDL: `local_mysql_admin` only (private auth).
- Runtime DML: `smartslot_app@localhost` with SELECT/INSERT/UPDATE/DELETE only.
- Never target UNRELATED_COHOSTED_APP or other schemas.
- Do not execute provisioning/migration/seeds until the corresponding approval gate.

## Current execution status

| Artifact | Authored | Executed |
|---|---|---|
| Design docs | Yes | N/A |
| Create `smartslot_db` | Yes | **Yes** (Stage 2C) |
| `smartslot_app@localhost` + DML grants | Yes | **Yes** (Stage 2C; password rotated privately) |
| V001 DDL (original hash) | Yes | **Failed** ERROR 3818 / exit 1 |
| V001 DDL (corrected, ADR-016) | Yes | Applied via forward-only recovery path |
| Forward-only recovery `stage2c_recovery_v001.sql` | Yes | **Yes** (`MYSQL_EXIT_CODE=0`) |
| Seeds | Engineered and executed | **Yes** (687 records committed; Gate 2D-B) |

### Migration hashes

| Version | SHA-256 |
|---|---|
| Original (failed apply) | `C3D03BDA405B30E504D4682C52841891A942067B061B20A5EFA7F143B93FBD7C` |
| Corrected (self-parent CHECK removed) | `D38967B686EAAECEDDAAC8F6F8C27A3307F4E5D985AB0EA51DD72429BA5236B8` |
| Recovery script | `D3FE9DFD6F8C6DA7192696ED1D93BD168514C11F8C2010FF329AA4C71917D76F` |

Incident: `provisioning/stage2c_migration_incident_3818.md`
Inventory (read-only): `provisioning/stage2c_partial_schema_inventory.sql`
Post-recovery verify script: `provisioning/stage2c_post_recovery_verify.sql`

## Stage 2C closure notes

- `smartslot_db` and `smartslot_app@localhost` are provisioned.
- Runtime password was reset privately after a forgotten-password authentication failure; no password is stored here.
- Temporary login-path `smartslot_stage2c_admin` was removed after successful recovery.
- Runtime MySQL client verification succeeded with `smartslot_app@localhost` and DML-only grants.
- Final post-recovery verification confirmed 16 expected base tables, zero rows in all 16 tables, InnoDB throughout, `utf8mb4_unicode_ci`, 150 columns, 104 constraints, and 72 distinct table indexes.

## Stage 2D closure notes

- Stage 2D seed files use business-code lookups instead of assumed AUTO_INCREMENT values.
- Synthetic dataset constructive feasibility is backed by `fixtures/feasibility/primary_dataset_witness.csv` (offline witness only; not a production Java solver).
- Offline witness validator result: 25 requirements, 63 occupied periods, 0 validation errors.
- Controlled dual-session seed completed: Session A committed 687 records; Session B independently verified the same committed counts.
- Transaction confirmation used Session A controls plus independent Session B empty-visibility checks; `innodb_trx` was not used under DML-only grants.
- Incidents resolved without privilege expansion: ERROR 1227 (`innodb_trx`/PROCESS) and ERROR 1064 (reserved `current_user` alias; first attempt rolled back, then restarted).
- Operational tables remain empty. Stage 2D is closed at Gate 2D-B pending Stage 2E authorization.
