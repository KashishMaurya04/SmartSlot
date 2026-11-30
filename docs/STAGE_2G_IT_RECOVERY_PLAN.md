# Stage 2G — Targeted Timetable Fixture Recovery Plan

**Status:** EXECUTED AND COMMITTED by operator (2026-11-30 / 2026-12-01).
**Related:** `docs/STAGE_2G_FK_ENFORCEMENT_INVESTIGATION.md`

## Recovery outcome (operator evidence)

Targeted deletion of the five leaked IT timetable fixtures completed successfully.

| Evidence | Result |
|---|---|
| Targeted DELETE order | 7 → 2,3 → 6 → 1 |
| Explicit `COMMIT` | Query OK |
| `remaining_timetables` | **0** |
| Independent JDBC smoke | `SMOKE_OK`, exit 0 |
| Tables checked | 16 / 16 PASS |
| `actual_total` / `expected_total` | **687 / 687** |
| Academic seed tables | Unchanged (no academic mutations during recovery) |

Operator smoke summary:

```text
tables_checked=16
actual_total=687
expected_total=687
passed_checks=16
failed_checks=0
COMMIT: Query OK
remaining_timetables=0
SMOKE_OK: read-only JDBC Phase 2 baseline probe passed.
SMOKE_EXIT_CODE=0
```

**Do not repeat recovery DELETE operations.**

## Historical fixture inventory (removed)

| id | academic_term_id | version | parent_timetable_id | name |
|---:|---:|---:|---:|---|
| 1 | 4 | 9101 | NULL | IT Timetable 9101 |
| 2 | 4 | 9102 | 1 | IT Timetable 9102 |
| 3 | 4 | 9103 | 1 | IT Timetable 9103 |
| 6 | 5 | 9201 | NULL | IT Timetable 9201 |
| 7 | 4 | 9105 | **6** | IT Timetable 9105 |

## Archived recovery SQL (reference only)

Previously approved transactional cleanup with identity predicates and baseline assertions lived in this document prior to execution. It must not be re-run against the restored baseline.
