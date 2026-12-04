# Phase 5 — Final Managed Baseline Preparation Report

**Date:** 2026-12-04
**Workspace:** `<SmartSlot-repo-root>`
**Git:** branch `main` · HEAD `43a9cbc` (uncommitted Phase 5 tree)
**Verdict:** **PHASE_5_FINAL_MANAGED_BASELINE_READY_FOR_OPERATOR_TESTING**

---

## 1. Inspected files

| Area | Paths |
|---|---|
| Baselines | `AcceptedBaselines.java`, `AcceptedBaselineDefinitionTest.java` |
| Audit / verify | `ManagedDatasetAudit.java`, `ManagedDatasetVerifier.java`, `ManagedDatasetAuditOfflineTest.java` |
| IT support | `IntegrationDbSupport.java`, `ManagedDatasetSupport.java`, `DatasetModeContext.java`, `SharedRollbackConnectionProvider` |
| IT classes | `Phase5SchedulingIT`, `BaselinePreservationIT`, `DatabaseSafetyGuardIT` (+ remaining Failsafe suite) |
| Docs | `PHASE_5_OPERATOR_MANAGED_IT_PROCEDURE.md`, `MANAGED_DATASET_TESTING_STRATEGY.md`, `PROJECT_STATUS.md` |
| Safety | `.gitignore` (`_evidence/`) |

---

## 2. Necessary changes

| Change | Rationale |
|---|---|
| Added `DEMO_883_COUNTS` / `CURRENT_DEMO_*` to `ManagedDatasetAudit` | Current operator demonstration total **883** |
| Retained `DEMO_818_COUNTS` | Historical evidence; not used by verify |
| Verify drafts **184 / 185 / 212** and solvers **109 / 110 / 155** with link checks | Final GUI-accepted drafts |
| Capture refuses paths under `target/` | Before-test evidence must survive `mvn clean` |
| Capture/draft evidence includes three drafts/solvers | Matches 883 set |
| Updated offline audit tests + operator procedure | Exact PowerShell for operator live run |
| No UI / scheduling / schema changes | Scope protection |

`AcceptedBaselines.PHASE3_TOTAL` remains **688**. Failsafe managed mode still **captures** live counts (does not hard-code 883 into `AcceptedBaselines.resolve`).

---

## 3. Expected current baseline (883)

| Table | Count |
|---|---:|
| users | 1 |
| academic_terms | 2 |
| departments | 3 |
| batches | 5 |
| faculty | 15 |
| subjects | 17 |
| faculty_subjects | 47 |
| rooms | 8 |
| time_slots | 35 |
| faculty_availability | 525 |
| teaching_requirements | 25 |
| timetables | 3 |
| timetable_entries | 189 |
| faculty_leaves | 5 |
| substitutions | 0 |
| solver_runs | 3 |
| **TOTAL** | **883** |

### Saved drafts

| ID | Version | Algorithm | Quality | Solver run | Sessions | Periods | Status |
|---:|---:|---|---:|---:|---:|---:|---|
| 184 | 1 | Backtracking | 70.14 | 109 | 58 | 63 | DRAFT |
| 185 | 2 | Backtracking | 70.14 | 110 | 58 | 63 | DRAFT |
| 212 | 3 | Greedy | 74.67 | 155 | 58 | 63 | DRAFT |

Historical **818** (2 timetables / 126 entries / 2 solver runs) remains a preserved constant only.

---

## 4. Rollback safety

- Failsafe fixtures continue to use `SharedRollbackConnectionProvider` / rollback-before-restore patterns.
- Managed mode compares post-test state to the **immutable pre-test capture**, not a silent recapture.
- Audit tool is SELECT-only.
- Agent did **not** run live DB tests or modify rows.

---

## 5. Fingerprint coverage

All **16** tables: credential-safe `COUNT` + `CRC32(CONCAT_WS(...))`.

**Excluded / not hashed:** `users.password_hash`; diagnostic free text; `config_snapshot_json`; `session_group_id` (entries use requirement/resource/slot/`period_offset`); typical `created_at`/`updated_at` timestamps.

**Limitation:** fingerprints detect content drift for included columns only; excluded columns can change without FP mismatch.

---

## 6. Offline verification (agent)

| Command | Result |
|---|---|
| `mvn clean verify` | **exit 0** · **217** tests · **0** failures · **0** errors · **0** skipped |
| `git diff --check` | **exit 0** (after trailing-whitespace fix in `PROJECT_STATUS.md`) |
| Live Failsafe / audit against MySQL | **Not executed** from agent |

Prior offline polish suite was 214; +3 net from expanded audit offline coverage → **217**.

---

## 7. Git status

- HEAD: `43a9cbc`
- Phase 5 remains uncommitted
- `_evidence/` gitignored
- No commit / push

---

## 8. Exact operator commands

Follow **`docs/PHASE_5_OPERATOR_MANAGED_IT_PROCEDURE.md`** steps 0–9 in order (verify → before capture → backup → managed IT → after capture → integrity → compare → final verify). After-test auditing is mandatory even if IT fails.

---

## 9. Limitations

- Agent cannot confirm live 883 without credentials; operator SQL/audit must confirm.
- Managed Failsafe does not assert hard-coded 883 table map — it freezes whatever is present at capture after explicit authorization (verify mode separately asserts 883).
- Duplicate historical drafts 184/185 intentionally retained.
- Fingerprints omit password hashes, JSON snapshots, session_group_id, and timestamps as documented.

---

## 10. Readiness verdict

**PHASE_5_FINAL_MANAGED_BASELINE_READY_FOR_OPERATOR_TESTING**
