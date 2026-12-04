# Scheduling Persistence Design (Phase 5)

## Tables (unchanged schema)

- `timetables` — header, version_number, status DRAFT/ACTIVE/ARCHIVED, optional quality_score
- `timetable_entries` — one row per occupied period; `session_group_id` + `period_offset` for multi-period
- `solver_runs` — metrics + config_snapshot_json + diagnostic_summary

## Preview vs save

| Action | Database writes |
|---|---|
| Prepare / Generate / Compare | **None** (in-memory only) |
| Save Draft | Explicit user action only |

## Save Draft gates

1. Administrator session required
2. `result.isCompleteAndValid()` (independent validation already applied by solvers)
3. Quality kind must be **FINAL** (rejects empty/provisional/invalid presentation)
4. Academic term eligibility rechecked with stored `SchedulingPurpose` + `AppClock`
5. Snapshot fingerprint must match freshly loaded inputs
6. Advisory lock `smartslot.timetable.version.{termId}` held through commit
7. Next `version_number` = max(existing)+1 within the locked TX
8. Insert header (`parent_timetable_id = NULL`), all period rows, solver run — one TM transaction
9. Entry count must equal required occupied periods or the TX fails/rolls back

## Fingerprint coverage

SHA-256 over: term id/status/end date; active batches (strength/active); faculty (max load/active); subjects; rooms (type/capacity/active); teaching slots (weekday/period/times/active); qualifications; availability flags; full teaching requirement definitions.

## Guarantees (application path)

- Concurrent Save Draft for the same term is serialized via MySQL advisory lock on the application connection
- Partial insert failure rolls back header/entries/solver_run together
- ADR-025 parent consistency remains for any non-null parent (MVP always null)
- Preview never mutates the 688-record baseline

## Limitations

- Does **not** protect against arbitrary external direct-SQL writers
- Advisory locks are connection-scoped SmartSlot application coordination only
- Fingerprint cannot detect every conceivable out-of-band mutation timing race outside the locked TX
- Operational activation is out of Phase 5 scope
