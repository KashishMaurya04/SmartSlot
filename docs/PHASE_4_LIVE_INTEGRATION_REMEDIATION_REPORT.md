# Phase 4 — Live Integration Remediation Report

**Date:** 2026-12-02  
**HEAD:** `61bfb76` (Phase 3; Phase 4 still uncommitted)  
**Scope:** Fix Failsafe `Phase4AcademicCrudIT` errors only — no Phase 5, no schema/seed changes

## Operator pre-evidence (before this fix)

- Smoke `phase3-admin`: healthy, 16 tables, **688** rows, users=1, `SMOKE_EXIT_CODE=0`
- Surefire: **122** / 0 fail
- Failsafe: **35** tests, **32** passed, **3** errors (`INTEGRATION_EXIT_CODE=1`)
- All errors confined to `Phase4AcademicCrudIT`

## 1. Root cause (Errors A, B, C — same harness defect)

| Error | Symptom | Trigger sequence |
|---|---|---|
| A | `Department was not found` after successful create | create dept → `assertThrows` duplicate → faculty.create(deptId) |
| B | `Subject was not found` | create faculty/subject/qual → `assertThrows` duplicate qual → requirement.create(subjectId) |
| C | `Batch was not found` | create subject/batch/faculty → `assertThrows` unqualified assign → flexible requirement.create(batchId) |

**Confirmed cause (test harness, not production business rules):**

`Phase4ServiceTestContext` uses one shared physical JDBC connection via `SharedRollbackConnectionProvider`. Proxy no-oped `commit`/`close`/`setAutoCommit` so fixtures stayed uncommitted. It still **forwarded `rollback()`** to the real connection.

Production `TransactionManager` calls `connection.rollback()` whenever a unit of work throws (including expected `ValidationException`). That real rollback discarded **all prior uncommitted fixtures** on the shared session. Later steps then correctly reported missing parents.

Not caused by: wrong generated keys, wrong DI, missing inserts on success paths, advisory-lock early release, or production DAO find bugs.

## 2. Evidence

- Stack traces land in service validators (`FacultyService.validateDepartment`, `TeachingRequirementService.validateGraph`) after earlier successful creates returning positive IDs.
- Six other Phase4AcademicCrudIT tests without a mid-test failing write still passed.
- `TransactionManager.rollbackQuietly` invokes `connection.rollback()` on failure (production-correct).
- Shared proxy previously intercepted commit but not rollback.

## 3. Transaction lifecycle

**Before (bug):** open shared TX → insert fixtures (commit no-op) → failed service call → **real full rollback** → fixtures gone.

**Interim (rollback no-op):** failed units left their own DML visible (atomicity gap).

**Final (savepoint isolation):**
1. Outer physical TX stays open for the test (`autoCommit=false`; proxy never commits / never enables auto-commit mid-test).
2. Each TM unit: `setAutoCommit(false)` while idle → `setSavepoint`.
3. Logical `commit()` → `releaseSavepoint` (keep work in outer TX).
4. Logical `rollback()` → `rollback(savepoint)` (discard only that unit; prior fixtures survive).
5. TM post-commit/rollback `setAutoCommit(false)` + `close()` are lifecycle bookkeeping (`BETWEEN`→`IDLE`).
6. `@AfterEach` `rollbackAll()` / `close()` → clear logical state, `RELEASE_ALL_LOCKS`, physical `rollback`, then close.

Production `TransactionManager` unchanged.

## 4. Files modified

- `src/test/java/com/smartslot/it/support/SharedRollbackConnectionProvider.java` — JDBC savepoint isolation (replaces unconditional rollback no-op)
- `src/test/java/com/smartslot/db/SharedRollbackConnectionProviderTest.java` — savepoint regressions
- Docs: this report, `TESTING_STRATEGY.md`, `PROJECT_STATUS.md`, `CHANGELOG.md`, checklists

## 5. Production business-rule preservation

No production service/DAO/schema changes. Duplicate, dependency, qualification, flexible-NULL, weekly-demand, term, availability, and auth rules unchanged. ADR-025 unchanged.

## 6. Regression tests

- No physical commit / no mid-test autoCommit=true
- Successful fixtures remain across subsequent TM units
- Expected validation failure does not erase earlier fixtures
- Failed unit with prior DML rolls back only its savepoint
- Unexpected Error uses savepoint rollback; final cleanup physically rolls back all
- Advisory locks released on `rollbackAll`/`close`

## 7. Offline Maven results (this agent)

`mvn clean verify` → **BUILD SUCCESS** — Surefire **126** / 0 fail / 0 error / 0 skip  
`git diff --check` → clean (exit 0)

## 8. Live integration results

**CRED_ABSENT** in agent shell (`SMARTSLOT_DB_PASSWORD` not available to the agent). Operator must re-run Failsafe.

## 9. Database baseline

Reference **688 / users=1** preserved by design (still non-committing fixtures + AfterEach rollback). No seed/admin changes.

## 10. Git

- Root: `<SmartSlot-repo-root>`
- Branch: `main`
- HEAD: `61bfb76`
- Working tree: dirty Phase 4 changes; **no commit/push**

## 11. Remaining blockers

- Operator: `mvn -Pdb-it verify` expecting Failsafe **35/35**
- Operator: smoke probe still **688**
- Manual GUI checklist (availability 5×7, labels, chrome)
- Formal acceptance before Git commit / Phase 5

## 12. Operator commands

```powershell
mvn clean verify
mvn -Pdb-it verify
Write-Host "INTEGRATION_EXIT_CODE=$LASTEXITCODE"
mvn -q exec:java "-Dexec.mainClass=com.smartslot.tools.ReadOnlyJdbcSmokeProbe" "-Dsmartslot.smoke.mode=phase3-admin"
Write-Host "SMOKE_EXIT_CODE=$LASTEXITCODE"
```

## 13. Acceptance recommendation

**Ready for operator live re-verification.** Do not mark Phase 4 formally accepted until Failsafe is green and manual GUI checks complete. Do not start Phase 5.