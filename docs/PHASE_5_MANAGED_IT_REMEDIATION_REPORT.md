# Phase 5 Managed IT Infrastructure Remediation Report

**Date:** 2026-12-04
**Git:** `main` @ `43a9cbc` (uncommitted remediation)
**Verdict:** **PHASE_5_MANAGED_IT_REMEDIATION_COMPLETE_PENDING_OPERATOR_RETEST**

---

## 1. Executive summary

Operator managed Failsafe against the **818** demonstration dataset failed because most IT classes called `IntegrationDbSupport.assertSafeDatabase`, which hard-required the strict **688** reference map via `AcceptedBaselines.resolve`. Only `Phase5SchedulingIT` (4/4) was managed-aware.

Database preservation was independently proven by the operator (`COMPARE_OK`, drafts 184/185 unchanged).

This remediation centralizes dataset mode selection (`DatasetModeContext`), makes all 10 IT classes use it, corrects baseline preservation for managed captures, hardens committed fixtures, extends credential-safe fingerprints to 16 tables, and documents an operator retest that stores audits **outside** `target/`.

Offline: **`mvn clean verify` → 197 tests, 0 failures, 0 errors, 0 skipped, BUILD SUCCESS** (~14.2 s). Live IT not run from the agent shell.

---

## 2. Actual root causes

1. **`assertSafeDatabase` always resolved strict baselines** (687/688) and rejected total 818 (`AcceptedBaselines.resolve` → `IllegalStateException`).
2. **`BaselinePreservationIT` / `DatabaseSafetyGuardIT` asserted empty timetable/solver tables** and exact `EXPECTED_BASELINE` (688).
3. Failsafe property propagation was already sufficient for Phase5 (managed props reached the JVM); the defect was shared guards, not missing `-D` flags. Propagation is now also explicit in `pom.xml`.
4. Surefire excludes `**/it/**`, so offline tests must not live under `com.smartslot.it` (corrected for new offline suites).

---

## 3. Complete integration test inventory (10 classes)

| Class | Role |
|---|---|
| AuthIntegrationIT | Auth/dashboard rollback fixtures |
| BaselinePreservationIT | End-of-suite baseline vs mode capture |
| ConstraintIntegrationIT | DB constraint/check enforcement |
| DaoIntegrationIT | DAO CRUD reads/writes in rollback |
| DatabaseSafetyGuardIT | Health + mode baseline |
| Phase4AcademicCrudIT | Phase 4 service CRUD rollback |
| Phase5SchedulingIT | Scheduling prepare/solve/save/list |
| SchedulingSnapshotIT | Snapshot repository |
| SecurityVerificationIT | Security/JDBC safety |
| TransactionManagerIT | TX commit/rollback (test-owned dept cleanup in `finally`) |

---

## 4. Strict vs managed architecture

| Mode | Activation | Expected counts |
|---|---|---|
| REFERENCE_PHASE3 | Observed map equals PHASE3 (688) | Exact `AcceptedBaselines.PHASE3_POST_BOOTSTRAP` |
| MANAGED | Both auth properties; non-reference (or explicit managed on reference-shaped DB) | **Captured** immutable snapshot — **not** hard-coded 818 |

Invalid/incomplete managed auth → fail closed (no silent fallback).

---

## 5. Files created / modified

**Created:** `DatasetModeContext.java`, `DatasetModeContextOfflineTest.java`, `IntegrationTestInventoryOfflineTest.java`, `MANAGED_DATASET_TESTING_STRATEGY.md`, this report.

**Modified:** `IntegrationDbSupport`, `BaselinePreservationIT`, `DatabaseSafetyGuardIT`, `Phase5SchedulingIT`, Auth/Dao/Constraint/Phase4/TransactionManager ITs, `pom.xml` (Failsafe property forward), `.gitignore` (`_evidence/`), operator procedure + status/checklist/decision docs.

**Evidence preserved (pre-clean):** `_evidence/phase5-managed-it-20261204-000818/` (SHA-256 manifest; gitignored).

---

## 6. Before / after behavior

| Before | After |
|---|---|
| 9 IT classes error on 818 | All 10 enter via `DatasetModeContext` |
| Baseline IT requires empty timetables | Managed compares captured counts/fingerprints |
| Strict 688 rewritten? | **No** — constants remain 688 |
| TransactionManagerIT cleanup fragile | `finally` deletes only test dept codes |

---

## 7. Fixture / rollback safety

- Shared rollback + `runInRollback` still roll back before auto-commit restore (including `AssertionError`).
- TransactionManagerIT committed path: test-owned `TA*`/`TB*` codes only; never deletes timetable/solver rows.
- No schema/privilege changes.

---

## 8. Offline test results (actual)

```text
mvn clean verify
Tests run: 197, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
Total time: ~14.2 s
```

Prior operator offline before this remediation: 189. Added focused offline suites (+8 net after Surefire package placement fix).

---

## 9. Expected live inventory for retest

Failsafe should execute all **10** IT classes above under:

`mvn -Pdb-it clean verify "-Dsmartslot.it.dataset=managed" "-Dsmartslot.it.dataset.confirm=I_CONFIRM_MANAGED_DATASET"`

Exact method counts depend on class contents; do not invent Failsafe totals until the operator run completes.

---

## 10. Preserved audit evidence

Operator post-test audit (accepted): COMPARE_OK, VERIFY_OK 818, drafts 184/185 + solvers 109/110 unchanged.
Agent backup: `_evidence/phase5-managed-it-20261204-000818/` (before/after + failsafe/surefire reports + SHA-256 manifest).

---

## 11. Operator retest commands

See **`docs/PHASE_5_OPERATOR_MANAGED_IT_PROCEDURE.md`** (evidence dir outside `target/`).

---

## 12. Remaining limitations

- Live Failsafe retest still required for acceptance.
- `TransactionManagerIT` still uses rare committed inserts (mitigated with `finally`).
- Fingerprints exclude password hashes and some volatile JSON/text fields (documented).
- GUI acceptance checks remain separate.

---

## 13. Git status

Dirty working tree on `main` @ `43a9cbc`. **No commit/push.** `_evidence/` gitignored.

---

## 14. Verdict

**PHASE_5_MANAGED_IT_REMEDIATION_COMPLETE_PENDING_OPERATOR_RETEST**
