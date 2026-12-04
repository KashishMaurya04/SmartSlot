# SmartSlot — Testing Strategy

## Goals

Provide confidence that business rules, scheduling constraints, and security-sensitive behaviors work without harming UNRELATED_COHOSTED_APP or unrelated databases.

## Test Levels

| Level | Scope | Tools |
|---|---|---|
| Unit | Domain, scoring, constraints, config | JUnit 5 |
| Integration | DAO + smartslot_db only | JUnit + JDBC test config |
| Algorithm | Greedy/backtracking on fixtures | JUnit |
| UI | Critical flows smoke | Manual + limited automated later |
| System / UAT | Admin scenarios | Checklist |
| Regression | Prior bugs | JUnit suite in CI-like local runs |
| Performance | Solver timing on seed sizes | Timed tests / manual |

## Phase 1 / Stage 2E–2F Coverage

- `AppConfig` defaults, completeness validation, password-safe `toString`, TLS-bypass rejection
- `TransactionManager` commit/rollback/close behavior via connection doubles
- `SqlExceptionTranslator` integrity vs generic mapping
- Domain enum mapping, `UserAccount` hash omission, `SchedulingSnapshot` immutability
- Connection-failure wrapping without password leakage
- No GUI tests that open windows in Surefire
- Normal `mvn clean verify` must remain independent of live MySQL
- Live DAO/integration tests: Maven profile `db-it` + Failsafe (`*IT.java`); missing credentials fail the profile build
- Optional operator smoke: `ReadOnlyJdbcSmokeProbe` (read-only; env credentials required; no password-length logging)
- Integration fixtures prefer rollback; committed fixtures use unique IT codes and targeted cleanup only
- Rollback helpers must catch `Throwable` (including assertion failures) and roll back **before** restoring auto-commit
- Phase 2 smoke probe asserts all 16 table counts (operational tables included)
- Session `foreign_key_checks`/`unique_checks` asserted on live IT mutation connections
- Rollback-failure paths must discard connections without restoring auto-commit
- `TimetableParentConsistency` unit tests cover valid/invalid parent relationships
- Rollback-only FK diagnostic: `CompositeForeignKeyDiagnostic` (raw SQL; separate from DAO integrity ITs)
- Distinguish raw-SQL CHECK assertions (`SQLException` / vendor 3819 / constraint name) from DAO-translated `DataIntegrityException`
- Operator reproduced composite self-FK acceptance (`FK_DIAGNOSTIC_RESULT=ACCEPTED`); DAO parent-consistency tests remain mandatory
- Phase 2 closure evidence (operator, 2026-12-01): Surefire 41 + Failsafe 22 = **63/63** passed; post-IT smoke **687/687**
- Phase 3 offline: PasswordHasher/Policy, LoginThrottle, SessionManager, AuthenticationService, AdminBootstrapService, dashboard metrics (Surefire expanded)
- Phase 3 live: `AuthIntegrationIT` rollback-only user fixtures + dashboard metric reads; AdminBootstrap excluded from automation
- Smoke modes: `phase2` (687/users=0) and `phase3-admin` (688/users=1)
- Integration baselines centralized in `IntegrationDbSupport`: `PHASE2_PRE_BOOTSTRAP_BASELINE` (687) and `PHASE3_POST_BOOTSTRAP_BASELINE` / `EXPECTED_BASELINE` (688); live Phase 3 Failsafe requires post-bootstrap + legitimate ACTIVE ADMIN
- Offline `AcceptedBaselineDefinitionTest` locks supported totals and rejects unsupported / leaked states without reading live counts
- Do not hardcode historical total 687 in Phase 3 IT assertions; use `EXPECTED_TOTAL_RECORDS`
- Phase 3 closure evidence (operator, 2026-12-02): two consecutive `mvn -Pdb-it verify` → Surefire **95** + Failsafe **26** = **121/121**; smoke `phase3-admin` **688/688**; `INTEGRATION_EXIT_CODE=0`, `SMOKE_EXIT_CODE=0`
- Phase 4 offline: academic constraints, term policy, time-slot overlap/adjacency, managed vs reference baseline selection; Surefire **135** at Phase 4 closure (includes `WorkspaceInitializationEdtTest`)
- Phase 4 EDT regression: real Swing module/`MainShellFrame` construction on EDT; offline JDBC doubles return empty result sets so constructor `AsyncUi` reloads take the empty success path (incomplete null-`PreparedStatement` doubles previously caused WARN noise — harness issue, not production)
- Phase 4 live: `Phase4AcademicCrudIT` via `SharedRollbackConnectionProvider` — outer rollback-only TX; each TM unit isolated with JDBC savepoints (`setSavepoint` / `releaseSavepoint` on logical commit / `rollback(savepoint)` on logical failure). Proxy never physically commits or enables auto-commit mid-test. `@AfterEach` full rollback + `RELEASE_ALL_LOCKS`. Preserves 688.
- Phase 4 closure evidence (operator, 2026-12-03): two consecutive `mvn -Pdb-it clean verify` → Surefire **135** + Failsafe **35** = **170/170**; smoke `phase3-admin` **688/688** ×2; manual GUI checklist complete
- Phase 5 offline (2026-12-03 audit): Surefire **174/174** (`mvn clean verify`) covering constraints, greedy/BT, validator, quality presentation, term policy, fingerprint, reference-equivalent 63-period offline solve + witness validation; Failsafe adds `Phase5SchedulingIT` under `-Pdb-it` — live execution pending credentials
- Phase 5 scenarios catalog: `docs/SCHEDULING_TEST_SCENARIOS.md`
- Managed dataset mode: `-Dsmartslot.it.dataset=managed` **and** `-Dsmartslot.it.dataset.confirm=I_CONFIRM_MANAGED_DATASET` (never auto-selected)
- Application advisory locks: `smartslot.term.active`, `smartslot.timeslot.weekday.{n}` (app writes only; not a substitute for DB constraints / ADR-025)

## Constraint Validation Testing

- Each hard constraint: positive pass + negative violation
- Multi-period lab crossing day/break → fail
- Double booking faculty/batch/room → fail

## Algorithm Testing

- Deterministic fixtures with known complete schedule
- Over-constrained fixture expecting partial + explanations
- Timeout/cancel paths return correct status enums
- Never assert “proven infeasible” on timeout
- Stage 2D primary dataset witness is validated offline with a development-only fixture validator, not with the production scheduler

## Explanation & Repair Testing

- Explanation constraintId matches failed evaluator
- Repair candidates filtered by hard constraints
- Ranking stable for fixed seeds/weights

## Quality Scoring Testing

- Component bounds 0–100
- Invalid timetable not accepted as high-quality feasible
- Empty/partial edge cases

## Concurrency Testing

- Parallel solvers do not share mutable state
- Cancellation stops work cooperatively

## Authentication Testing

- Correct password succeeds; wrong fails
- Hash verification constant-time path covered
- Session required for protected operations

## Database Testing Rules

- Use only `smartslot_db`
- Prefer transactional tests with rollback
- Never point tests at UNRELATED_COHOSTED_APP schemas
- Credentials from env / test-only local config ignored by Git
- Stage 2D seed preparation may use read-only verification SQL and offline fixture validators before any seed DML is approved

## UI Testing

- Manual scripts per phase acceptance
- Verify EDT non-blocking during generation

## Requirements Traceability

Map FR/NFR IDs from `SRS.md` to test classes as features are implemented. Update this matrix each phase in `PROJECT_STATUS.md`.

## Phase 6 offline focus (2026-12-04)

| Area | Test classes |
|---|---|
| Repair / diagnosis | `RankedRepairEngineTest`, `ConflictAnalysisPanelSyncTest` |
| Leave / substitution | `LeaveImpactAnalyzerTest`, `SubstituteCandidateFinderTest`, `FacultyLeaveServiceTest` |
| Optimize / parallel | `LocalSearchOptimizerTest`, `ParallelAlgorithmComparatorTest` |

Full-suite count: run `mvn clean verify` and record Maven output (Phase 5 exit **227/227**; Phase 6 delta pending final run). Managed **883** procedure: `docs/PHASE_6_OPERATOR_MANAGED_IT_PROCEDURE.md`.

## Representative Cases

| Case | Type | Expected |
|---|---|---|
| Valid lecture assignment | Positive | Accepted |
| Faculty double book | Negative | HC-FAC-BUSY |
| Lab needs 2 consecutive, only 1 free | Boundary | Unscheduled + explanation |
| Zero rooms of required type | Negative | Unscheduled |
| Quality with all prefs missing | Boundary | Weights redistribute / documented default |
