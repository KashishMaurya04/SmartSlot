# Phase 2 — Final Acceptance Report

**Project:** SmartSlot — Explainable Academic Scheduling Engine
**Date:** 2026-12-01
**Decision:** Phase 2 is **FORMALLY ACCEPTED AND CLOSED**.

## Objectives

Provision a dedicated MySQL schema, seed a feasible academic dataset, and deliver a secure JDBC + DAO foundation suitable for Phase 3 UI and Phase 5 scheduling — without UNRELATED_COHOSTED_APP impact.

## Stage acceptance

| Stage | Focus | Status |
|---|---|---|
| 2A | Design | **Accepted** |
| 2B | Schema (V001, 16 tables) | **Accepted** |
| 2C | Provisioning (`smartslot_db`, `smartslot_app`) | **Accepted** |
| 2D | Academic seed (687 records) | **Accepted** |
| 2E | JDBC foundation | **Accepted** |
| 2F | DAOs + SchedulingSnapshot | **Accepted** |
| 2G | Live integration tests | **Accepted** (operator Failsafe 2026-12-01 00:29:42 IST) |
| 2H | Documentation / acceptance | **Accepted** |

## Operator verification evidence (authoritative)

Live command: `mvn -Pdb-it verify` (1 December 2026, 00:29:42 IST)

| Suite | Tests | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|
| Surefire | 41 | 0 | 0 | 0 |
| Failsafe | 22 | 0 | 0 | 0 |
| **Combined** | **63** | **0** | **0** | **0** |

`BUILD SUCCESS`, total time 9.214 s, `INTEGRATION_EXIT_CODE=0`.

Independent post-integration smoke (`ReadOnlyJdbcSmokeProbe`):

| Check | Result |
|---|---|
| Database | `smartslot_db` |
| Account | `smartslot_app@localhost` |
| MySQL | 26.10.0 |
| Tables | 16/16 matched |
| Total records | **687 / 687** |
| `timetables` / `timetable_entries` / `users` / `substitutions` / `solver_runs` | **0** |
| Result | `SMOKE_OK`, `SMOKE_EXIT_CODE=0` |

Agent-shell offline `mvn clean verify` was used during remediation; **formal live closure evidence is the operator Failsafe + smoke above**.

## Historical failure and recovery (preserved)

1. First live IT: AssertionError leak → 5 timetable fixtures; remediated (rollback-on-Error).
2. Operator targeted recovery COMMIT → `timetables=0`, smoke 687.
3. FK diagnostic: `FK_DIAGNOSTIC_RESULT=ACCEPTED` (exit 1); baseline rolled back to 687.
4. Failsafe 1 failure: raw SQL `ck_solver_runs_status` expected wrong exception type; corrected; re-run green.

## ADR-025

**Accepted** by operator as temporary MCA demonstration mitigation (2026-12-01): retain composite DB FK; enforce same-term / missing / self-parent at DAO with transactional `FOR UPDATE`; document direct-SQL limitation; defer permanent DB remediation. Not a production-grade integrity guarantee.

## Known limitations / deferred rules

- Composite self-FK may accept cross-term parents under current MySQL settings (`innodb_native_foreign_keys=OFF`); app guard does not cover direct SQL.
- Multi-record ancestry-cycle validation and academic-term immutability on versioned timetables are **mandatory before user-facing timetable versioning**.
- Auth UI, RBAC bootstrap, scheduling engine, explanations/repairs, leave/substitute workflows: deferred to later phases.
- Parent-cycle service rules beyond self-parent: deferred (`TimetableService`).

## Phase 3 readiness

**Ready to begin Phase 3** (auth UI / dashboard / theme) under separate authorization. Do not implement Phase 3 in the Phase 2 checkpoint commit beyond documentation status updates.

## Proposed / used Git commit message

`feat: implement SmartSlot database schema and JDBC persistence foundation`
