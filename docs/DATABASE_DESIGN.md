# SmartSlot — Database Design Blueprint

> **Stage 2C status:** `smartslot_db` + `smartslot_app@localhost` provisioned; first V001 apply failed (ERROR 3818).
> Canonical V001 corrected (ADR-016): self-parent CHECK removed; Java TimetableService planned.
> Forward-only recovery was executed successfully with exit code `0`; runtime client authentication for `smartslot_app@localhost` was later re-verified successfully after a private password reset.
> UNRELATED_COHOSTED_APP and shared MySQL server config remain untouched.

## Objectives

- Persist academic masters, term-scoped demand/availability, timetable versions, leaves, substitutions, solver runs.
- Enforce occupancy uniqueness and active-version uniqueness in MySQL where possible.
- Keep runtime account least-privilege (`SELECT/INSERT/UPDATE/DELETE` only).

## Connection profile (planned)

| Setting | Value |
|---|---|
| Host / Port | 127.0.0.1:3306 |
| Database | `smartslot_db` |
| Charset / Collation | utf8mb4 / utf8mb4_unicode_ci |
| Engine | InnoDB |
| Runtime user | `'smartslot_app'@'localhost'` |
| Admin DDL | `local_mysql_admin` (manual ops only; never in Java) |

## Approved decisions (Phase 2 supersedes Phase 1.2 where noted)

| ID | Decision |
|---|---|
| DB-DEC-001 | Dedicated `academic_terms`; availability, requirements, timetables, solver_runs are term-scoped |
| DB-DEC-002 | Lightweight versioning on `timetables` (`version_number`, `parent_timetable_id`, generated one-ACTIVE-per-term key) — **corrected** |
| DB-DEC-003 | Leaves support multi-day full-day and single-day partial with slot FKs — **corrected** |
| DB-DEC-004 | Missing availability = unavailable; explicit term+faculty+slot rows |
| DB-DEC-005 | Store sessions/week + periods/session; expand in Phase 5 engine |
| DB-DEC-006 | One entry row per occupied period + `session_group_id`; occupancy UNIQUEs |
| DB-DEC-007 | No `preferences` / `audit_log` tables (still deferred) |

## Final 16-table inventory

1. `users` — auth store (empty until Phase 3 secure bootstrap)
2. `academic_terms` — year/term lifecycle
3. `departments` — dept masters
4. `batches` — student groups
5. `faculty` — faculty masters (workload in occupied periods/week)
6. `subjects` — THEORY/PRACTICAL subjects
7. `faculty_subjects` — qualifications
8. `rooms` — CLASSROOM/LABORATORY
9. `time_slots` — weekly periods
10. `faculty_availability` — term-scoped availability
11. `teaching_requirements` — term-scoped demand
12. `timetables` — versions + ACTIVE uniqueness
13. `timetable_entries` — occupied periods
14. `faculty_leaves` — full/partial leaves
15. `substitutions` — date-specific exceptions
16. `solver_runs` — algorithm execution records

## Related documents

| Document | Purpose |
|---|---|
| [DATABASE_ERD.md](DATABASE_ERD.md) | Mermaid ER diagram |
| [DATA_DICTIONARY.md](DATA_DICTIONARY.md) | Column-level dictionary |
| [DATABASE_NORMALIZATION.md](DATABASE_NORMALIZATION.md) | 1NF/2NF/3NF + denormalization |
| [DATABASE_CONSTRAINT_MATRIX.md](DATABASE_CONSTRAINT_MATRIX.md) | DB vs Java vs scheduler |
| `database/migrations/V001__initial_schema.sql` | Canonical DDL |
| `database/provisioning/*` | Create-DB + runtime user instructions |
| `database/seeds/*` | Synthetic academic demo data (Stage 2D committed: 687 records) |
| `database/verification/*` | Post-apply checks |

## Migration tracking (no 17th table)

- Canonical version: **V001** filename under `database/migrations/`.
- Verification: table count = 16 + constraint/index scripts.
- Do not add Flyway/Liquibase or a migration-history table without approval.
- DDL is **not** rollback-safe (MySQL implicit commits).

## Integrity strengthenings (pre-provisioning review)

- `timetable_entries.academic_term_id` + composite FKs to `timetables` and `teaching_requirements`
- Composite FK aligning entry `(teaching_requirement_id, batch_id, subject_id)` with the requirement
- Same-term parent via composite self-FK on `timetables`
- DAO safeguard `TimetableParentConsistency` (cross-term / missing / self-parent) — does not replace DB FK; raw-SQL diagnostic: `CompositeForeignKeyDiagnostic`
- Operator diagnostic confirmed composite self-FK can accept cross-term parents under `innodb_native_foreign_keys=OFF` with `foreign_key_checks=1` (`FK_DIAGNOSTIC_RESULT=ACCEPTED`; rolled back)
- ADR-025 accepted temporary MCA mitigation: retain DB FK + DAO guard; not a production integrity guarantee; ancestry-cycle + term-immutability required before user-facing versioning
- Substitutions carry `time_slot_id` FK-tied to the original entry; generated UNIQUEs for effective (SUGGESTED/ACCEPTED) rows only

## Stage 2C migration incident (ERROR 3818)

| Item | Value |
|---|---|
| Original V001 SHA-256 | `C3D03BDA405B30E504D4682C52841891A942067B061B20A5EFA7F143B93FBD7C` |
| Corrected V001 SHA-256 | `D38967B686EAAECEDDAAC8F6F8C27A3307F4E5D985AB0EA51DD72429BA5236B8` |
| Failure | `ck_timetables_not_self_parent` → ERROR 3818 (CHECK vs AUTO_INCREMENT `id`) |
| Exit code | `1` |
| Correction | Remove CHECK; Java enforces self-parent / cycles (planned, not implemented) |
| Incident record | `database/provisioning/stage2c_migration_incident_3818.md` |
| Recovery script | `stage2c_recovery_v001.sql` / exit code `0` |
- Still **planned Java** (not implemented yet): ancestry cycles, leave overlaps, slot weekday/order, lab clock-contiguity, qualification/capacity

## Timetable activation (transactional plan for Stage 2E+)

Within one connection/transaction (DML only):

1. Lock/select current ACTIVE for term (if any).
2. Set previous ACTIVE → ARCHIVED.
3. Set target DRAFT → ACTIVE (unique generated key enforces single ACTIVE).
4. Commit; rollback on conflict.

Do not rely solely on race-prone SELECT-before-INSERT without the generated unique key.

## Security

- No passwords in SQL/Git/docs.
- Runtime grants DML-only on `smartslot_db.*`.
- Never target UNRELATED_COHOSTED_APP schemas.
