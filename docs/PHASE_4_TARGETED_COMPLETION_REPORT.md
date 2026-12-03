# Phase 4 — Targeted Completion Report

**Date:** 2026-12-02  
**HEAD at start:** `61bfb76589d4403a38177f847088ea7305750b73` (Phase 3; unchanged)  
**Commit status:** Phase 4 still **uncommitted** (await operator acceptance)

## 1. Identified gaps
1. No service-level Phase 4 Failsafe CRUD suite.
2. Managed-dataset verification documented but not executable.
3. `FOR UPDATE` alone insufficient against concurrent inserts of ACTIVE terms / overlapping slots.
4. Availability unsaved edits not gated on shell navigation leave.

## 2. Corrections completed
- Shared non-committing connection provider for service ITs (production TX unchanged).
- `Phase4AcademicCrudIT` service-level scenarios.
- `AcceptedBaselines` in main; `ManagedDatasetVerifier` + `ManagedDatasetSupport`.
- MySQL advisory locks for ACTIVE term and per-weekday time-slot writes.
- Shell navigation asks before leaving dirty availability panel.
- Docs updated.

## 3. New CRUD integration tests
`Phase4AcademicCrudIT` covers: unauthorized write; department duplicate/dependency; CLOSED term + ended-clock warning; faculty/subject/batch/room basics; slot overlap/adjacent/invalid range; qualification duplicate + mandatory removal block; availability save semantics; flexible NULL requirement + unqualified reject + weekly periods; dashboard health. Fixtures never commit.

## 4–5. Managed dataset mode
Default remains **reference** (688). Managed requires BOTH:

```powershell
mvn -Pdb-it verify "-Dsmartslot.it.dataset=managed" "-Dsmartslot.it.dataset.confirm=I_CONFIRM_MANAGED_DATASET"

mvn -q exec:java "-Dexec.mainClass=com.smartslot.tools.ManagedDatasetVerifier" "-Dsmartslot.it.dataset=managed" "-Dsmartslot.it.dataset.confirm=I_CONFIRM_MANAGED_DATASET"
```

Non-reference counts never auto-select managed mode.

## 6. Concurrency findings
| Rule | App guarantee | DB guarantee |
|---|---|---|
| Unique codes / (dept,code) | pre-check + translate | UNIQUE |
| Single ACTIVE term | `GET_LOCK` + `FOR UPDATE` + reject | none (status not unique) |
| Slot overlap | `GET_LOCK(weekday)` + `FOR UPDATE` rows + Java half-open check | UNIQUE(weekday,period) only |
| Qualification/deactivation deps | same TX check+write | RESTRICT FKs |
| Availability bulk | single TX targeted upsert | UNIQUE(term,faculty,slot) |
| Direct SQL | **not protected** by Java locks | as schema |

ADR-025 unchanged.

## 7. Transaction safety
Service writes remain one `TransactionManager` unit. IT harness uses proxy `commit`/`close` no-ops + AfterEach rollback; reference baseline asserted after each test.

## 8. GUI
Fixed: leave-module unsaved availability guard. Source review: services wired via `AcademicModuleFactory`; AsyncUi generation checks; no redesign.

## 9. Key files
`MysqlAdvisoryLocks`, `AcceptedBaselines`, `ManagedDatasetVerifier`, `SharedRollbackConnectionProvider`, `Phase4ServiceTestContext`, `Phase4AcademicCrudIT`, `ManagedDatasetSupport`, Availability/`MainShellFrame` guard, docs.

## 10–13. Verification
- Offline: see command output in session (Surefire expanded).
- Live db-it / smoke: **pending** unless operator credentials present (`CRED_ABSENT` in agent shell).
- Administrator / 688 baseline: not modified by design of rollback ITs.

## 14–18. Docs / limits / git / commands / readiness
Docs listed in Task 9 updated. Limitations: live concurrency stress not automated; managed Failsafe capture IT optional until operator selects mode; manual GUI still pending. Git dirty, no commit. Operator:

```powershell
mvn clean verify
mvn -Pdb-it verify
Write-Host "INTEGRATION_EXIT_CODE=$LASTEXITCODE"
mvn -q exec:java "-Dexec.mainClass=com.smartslot.tools.ReadOnlyJdbcSmokeProbe" "-Dsmartslot.smoke.mode=phase3-admin"
Write-Host "SMOKE_EXIT_CODE=$LASTEXITCODE"
```

**Acceptance readiness:** Implementation gaps addressed offline; formal Phase 4 acceptance awaits operator live + manual review. No commit/Phase 5.

---

**Follow-up:** Final GUI remediation (2026-12-02) — see `PHASE_4_FINAL_REMEDIATION_REPORT.md` (availability AsyncUi busy-flag root cause; lock hold-through-commit; management chrome/labels).
