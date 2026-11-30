# Stage 2C Migration Incident — MySQL ERROR 3818

| Field | Value |
|---|---|
| Date | 2026-11-29 |
| MySQL version | 26.10.0 |
| Target database | `smartslot_db` |
| Original migration | `database/migrations/V001__initial_schema.sql` |
| Original SHA-256 | `C3D03BDA405B30E504D4682C52841891A942067B061B20A5EFA7F143B93FBD7C` |
| Corrected SHA-256 | `D38967B686EAAECEDDAAC8F6F8C27A3307F4E5D985AB0EA51DD72429BA5236B8` |
| Error | `ERROR 3818 (HY000) at line 285` |
| Message | Check constraint `ck_timetables_not_self_parent` cannot refer to an auto-increment column |
| Migration exit code | `1` |
| Login-path cleanup | `smartslot_stage2c_admin` removed after failure |
| Rerun of full V001 | **Not performed** (partial schema likely remains) |

## Root cause

MySQL rejects CHECK constraints that reference `AUTO_INCREMENT` columns.
`ck_timetables_not_self_parent` compared `parent_timetable_id` to `id` (`AUTO_INCREMENT` PK).

## Correction

- Removed `ck_timetables_not_self_parent` from canonical V001.
- Preserved `parent_timetable_id`, composite same-term parent FK, versioning, ACTIVE uniqueness, and all other tables/constraints.
- Self-parent / cycle prevention → planned Java `TimetableService` (ADR-016). Not implemented yet.

## Partial DDL risk

MySQL DDL may implicitly commit. Tables created before the failing `CREATE TABLE timetables` are expected to remain. Forward-only recovery required after inventory confirmation.

## Inventory confirmation (2026-11-29)

| Metric | Actual | Expected (V001 tables 1–11) |
|---|---|---|
| Base tables | 11 | 11 |
| Columns | 88 | 88 |
| Named constraints | 61 | 61 |
| Indexes (STATISTICS) | 34 | 34 (includes InnoDB FK supporting indexes) |
| Engines / collation | InnoDB / utf8mb4_unicode_ci | Match |
| Row counts | 0 on all 11 | Empty baseline |

Missing tables: `timetables`, `timetable_entries`, `faculty_leaves`, `substitutions`, `solver_runs`.

## Forward-only recovery artifact

| File | SHA-256 |
|---|---|
| `stage2c_recovery_v001.sql` | `D3FE9DFD6F8C6DA7192696ED1D93BD168514C11F8C2010FF329AA4C71917D76F` |
| Runbook | `stage2c_recovery_runbook.md` |
| Post-verify | `stage2c_post_recovery_verify.sql` |

Five `CREATE TABLE` bodies verified **byte-identical** to corrected canonical V001.

## Recovery execution result

| Field | Value |
|---|---|
| Recovery execution | Successful |
| Recovery exit code | `0` |
| Login-path cleanup after recovery | Removed successfully |
| Runtime authentication | `smartslot_app@localhost` authenticated successfully after private password reset |
| Runtime grants | `USAGE` + `SELECT, INSERT, UPDATE, DELETE` on `smartslot_db.*` |
| Final schema verification | 16 base tables, 0 missing, 0 unexpected, InnoDB, `utf8mb4_unicode_ci`, zero rows |
| Final metadata totals | 150 columns, 104 constraints, 72 distinct table indexes |

The runtime password reset was performed privately after a forgotten-password authentication failure. No password was captured in project files or chat.
