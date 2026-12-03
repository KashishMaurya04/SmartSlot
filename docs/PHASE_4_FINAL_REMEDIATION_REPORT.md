# Phase 4 — Final GUI Remediation Report

**Date:** 2026-12-02  
**Starting checkpoint:** `61bfb76589d4403a38177f847088ea7305750b73`  
**Commit status:** Phase 4 remains **uncommitted** (no push)  
**Scope:** Focused remediation only — no Phase 5, no schema/seed changes

## 1. Exact availability matrix root cause

`AvailabilityManagementPanel.loadCombosAndMatrix()` completed via `AsyncUi.run` and then called `loadMatrix()` from the **success callback**.  
`AsyncUi` kept `busyFlag == 1` until the `finally` block after callbacks, so nested `AsyncUi.run` from `loadMatrix()` hit `compareAndSet(0,1)` failure and aborted with “Another operation is already in progress.”  

Result: term/faculty selectors populated, but the period columns never loaded — only the Day column remained.

Secondary concurrency issue found during the same pass: `MysqlAdvisoryLocks.withLock` released `GET_LOCK` in `finally` **before** `TransactionManager` committed, opening a race window for ACTIVE-term / weekday slot writers.

## 2. Functional corrections

- Clear AsyncUi busy flag **before** success/failure callbacks so nested reloads work.
- Initial availability load fetches matrix in the **same** background job as combos.
- Extract `AvailabilityGridSupport` for dynamic period columns, time-range headers, and slot-id mapping.
- Stale matrix responses ignored via `matrixRequestId`.
- CLOSED terms shown read-only; missing availability remains MISSING (scheduling-unavailable); absent day/period shows “—” (NOT_APPLICABLE).
- Advisory locks: `acquireForTransaction` held until connection close after commit/rollback; IT harness releases locks on rollback/close.

## 3. UI corrections

- `ManagementPagePanel`: fixed heading + filter toolbar; independently scrollable table; Add/Edit/Activate/Deactivate/Refresh always in the south action bar; truncation tooltips; preferred widths helper.
- Faculty table shows department **code — name** (IDs kept internally).
- Qualifications / teaching requirements show faculty and subject **code — name**.
- Term selector includes status; availability columns include period + time range.
- Login form constrained and centered in the white workspace; navy/white design preserved.

## 4. Concurrency and transaction safety findings

| Finding | Status |
|---|---|
| Advisory lock on same physical TX connection | Yes |
| Lock held through check/write until TM close (post-commit/rollback) | Fixed |
| Early RELEASE_LOCK before commit | Removed from service path |
| Lock acquisition timeout → PersistenceException | Preserved |
| IT proxy blocks commit/rollback/close/setAutoCommit | Confirmed (offline unit; rollback no-op required for fixture survival) |
| IT AfterEach releases advisory locks + rollback | Fixed |
| Production TransactionManager semantics | Unchanged |
| Live multi-client stress | **Not tested** — do not claim |

ADR-025 limitations unchanged.

## 5. Files modified (primary)

- `AsyncUi.java`, `AvailabilityManagementPanel.java`, `AvailabilityGridSupport.java` (new)
- `ManagementPagePanel.java`, `FacultyManagementPanel.java`, `QualificationManagementPanel.java`, `TeachingRequirementManagementPanel.java`, `LoginFrame.java`
- `MysqlAdvisoryLocks.java`, `AcademicTermService.java`, `TimeSlotService.java`
- `SharedRollbackConnectionProvider.java`
- Tests: `AvailabilityGridSupportTest`, `SharedRollbackConnectionProviderTest`, `MysqlAdvisoryLocksHoldThroughCommitTest`
- Docs: this report + Phase 4 reports / checklist / PROJECT_STATUS / CHANGELOG

## 6. Unit test results

`mvn clean verify` → **BUILD SUCCESS**  
Surefire: **126** tests after savepoint isolation remediation, 0 failures, 0 errors, 0 skipped.

## 6b. Live Failsafe follow-up (shared TX savepoints)

Operator Failsafe previously: 32/35 with 3 `Phase4AcademicCrudIT` errors. Root cause: proxy forwarded full `rollback()`. Final fix: JDBC savepoint isolation per TM unit (not unconditional rollback suppression). Details: `PHASE_4_LIVE_INTEGRATION_REMEDIATION_REPORT.md`.

## 7. Live integration test status

**CRED_ABSENT** in agent shell after harness fix — operator must re-run. Commands:

```powershell
mvn -Pdb-it verify
Write-Host "INTEGRATION_EXIT_CODE=$LASTEXITCODE"
mvn -q exec:java "-Dexec.mainClass=com.smartslot.tools.ReadOnlyJdbcSmokeProbe" "-Dsmartslot.smoke.mode=phase3-admin"
Write-Host "SMOKE_EXIT_CODE=$LASTEXITCODE"
```

## 8. Database baseline status

Reference baseline **688 / users=1** preserved by design (rollback ITs; no seed/admin changes). Not re-asserted live in this agent pass unless db-it ran.

## 9. Manual GUI verification checklist

- [ ] Availability: 5 weekday rows × 7 period columns with time headers for reference teaching slots
- [ ] Availability cells reflect DB values; empty cells are MISSING (not fabricated Available)
- [ ] Save / Discard / unsaved navigation guard still work
- [ ] CLOSED term availability is read-only
- [ ] Faculty department column shows codes/names
- [ ] Management pages: fixed header/toolbar; table scrolls; actions always reachable at 1366×768
- [ ] Login form centered; keyboard/password behaviour unchanged
- [ ] Dashboard KPIs still live DB-derived

## 10. Git status

Dirty Phase 4 working tree; HEAD remains Phase 3 `61bfb76`. **No commit/push performed.**

## 11. Remaining blockers

- Operator live `mvn -Pdb-it verify` + smoke
- Operator manual GUI checklist above
- Formal Phase 4 acceptance authorization before Git commit

## 12. Phase 4 acceptance recommendation

**Conditional ready for operator acceptance testing.** Offline remediation addresses the critical availability matrix defect and related UI/safety issues. Do **not** treat as formally accepted until live ITs and manual GUI checks pass. Do not start Phase 5.
