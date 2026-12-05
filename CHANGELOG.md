# Changelog

All notable changes to SmartSlot are documented in this file.

## [Unreleased]

### Phase 8 formally closed — release frozen (2026-12-05)

- Release commit `99c5ce6`: `feat: finalize SmartSlot release packaging, reporting and demonstration readiness` (70 files, +7307/−151)
- Docs follow-up: `docs: record final SmartSlot release closure and verification`
- Post-commit: Surefire **313/313**; `VERIFY_OK` **883**; package SHA-256 unchanged
- Historical managed Failsafe **44/44** + `COMPARE_OK` retained
- Demonstration freeze in force for 2026-12-07 (see `RELEASE_FREEZE_POLICY.md`)
- Verdict: `SMARTSLOT_PHASE_0_TO_PHASE_8_FORMALLY_CLOSED_RELEASE_FROZEN_READY_FOR_FIRST_DEMONSTRATION`
- **No push**

### Phase 8 final closure — operator acceptance and release freeze (2026-12-05, superseded by formal close)

- Operator accepted Phase 8.2 GUI; commit prepared then executed as `99c5ce6`

### Phase 8.2 final — Report correctness, UI and PDF remediation (2026-12-05, uncommitted)

- Fixed HC07 false positives on saved-timetable Conflict/Quality (mapper no longer hardcodes CLASSROOM)
- Compact summary metrics; content-aware report tables; DejaVu-embedded PDF export
- Offline Surefire **313/313**; managed Failsafe **44/44**; `COMPARE_OK` **883**
- Package: `dist\SmartSlot-0.1.0-SNAPSHOT-phase82-final\`
- Report: `docs/PHASE_8_2_FINAL_REPORT_CORRECTNESS_AND_PRESENTATION_REPORT.md`
- Verdict: `SMARTSLOT_PHASE_8_2_FINAL_REPORT_REMEDIATION_COMPLETE_PENDING_OPERATOR_ACCEPTANCE`
- Phase 8 formal closure still held pending operator acceptance

### Phase 8.1 final — Reports UI layout remediation (2026-12-05, uncommitted)

- Full-width compact Reports filters (hide irrelevant fields; 2-column grid)
- Empty-state CardLayout (no empty Summary/Preview chrome before generate)
- Timetable label formatter prevents `Draft v3 v3` duplication
- Offline tests **309/309**; package `dist\SmartSlot-0.1.0-SNAPSHOT-phase81-ui-final\`
- Verdict: `SMARTSLOT_PHASE_8_1_FINAL_UI_REMEDIATION_COMPLETE_PENDING_OPERATOR_ACCEPTANCE`

### Phase 8.1 — Reports module and substitution UI remediation (2026-12-05, uncommitted)

- Functional Reports & Analytics workspace (six read-only report types)
- CSV (UTF-8) + Apache PDFBox PDF export + Java print dialog
- Faculty workload and room utilization calculators with documented formulas
- Substitution mode banners clarified (Draft Simulation / Demonstration / Operational unavailable)
- Managed IT: Surefire **304** + Failsafe **42**; `COMPARE_OK` on **883**
- Package: `dist\SmartSlot-0.1.0-SNAPSHOT-phase81\` (Phase 8 package retained as rollback)
- Verdict: `SMARTSLOT_PHASE_8_1_REPORTS_AND_UI_REMEDIATION_COMPLETE_PENDING_OPERATOR_ACCEPTANCE`
- Phase 8 final closure held pending operator acceptance

### Phase 8 — Release packaging and demonstration preparation (2026-12-05, uncommitted)

- Shaded demonstration JAR (`smartslot-*-all.jar`) via maven-shade-plugin; assemble script → `dist/SmartSlot-0.1.0-SNAPSHOT/`
- Packaged `Start-SmartSlot.ps1` (`java -jar`); development launcher preserved
- `LogicalDatabaseBackup` JDBC dump to gitignored `_backups/`; Phase 8 verify **883** + backup SHA-256 recorded
- Academic/demo docs: synopsis, architecture (Mermaid), algorithms, testing report, user manual, install/packaging/backup guides, demo script, viva Q&A, failure recovery, checklist, Phase 8 report
- README / PROJECT_STATUS / DEVELOPMENT_ROADMAP updated; **no commit/push** until operator reviews Phase 8 report
- Verdict: `SMARTSLOT_PHASE_8_RELEASE_AND_DEMONSTRATION_PREPARATION_COMPLETE_PENDING_OPERATOR_ACCEPTANCE`

### Formal closure — Phases 6 and 7 (2026-12-05)

- Local Git commit(s) close Phase 6 scheduling intelligence and Phase 7 secure startup / live acceptance
- Accepted evidence: Surefire **290** + Failsafe **40** = **330**; managed **883** `COMPARE_OK`; drafts 184/185/212; solvers 109/110/155
- Verdict: `SMARTSLOT_PHASE_6_AND_PHASE_7_FORMALLY_CLOSED_PHASE_8_READY`
- Phase 8 plan only: `docs/PHASE_8_HANDOVER.md` (not started; no push)

### Phase 7 final live acceptance (2026-12-05)

- Managed Failsafe `-Pdb-it`: Surefire **290** + Failsafe **40** = **330**, all green
- Before/after fingerprints: `COMPARE_OK`; final `VERIFY_OK` **883**
- Failsafe config resolution via `AppConfigResolver` (DPAPI when env unset)
- Evidence: `_evidence/phase7-883-20261205-011855/`
- Verdict: `SMARTSLOT_PHASE_7_FINAL_LIVE_ACCEPTANCE_COMPLETE_PENDING_COMMIT_APPROVAL`

### Phase 6 final closure + Phase 7 offline QA (2026-12-05, uncommitted)

- Operator GUI acceptance recorded for startup, substitute demos, and repair what-if
- Read-only `ManagedDatasetAudit verify` → **883** `VERIFY_OK` (DPAPI-resolved config)
- Offline `mvn clean verify` **290/290**; docs: Phase 6 closure, Phase 7 QA, first-demo checklist

### Fixed — Windows PowerShell launcher NativeCommandError (2026-12-05, uncommitted)

- `Start-SmartSlot.ps1`: capture `java`/`mvn -version` via `Process` (stderr is not failure); console launch via exit code only
- Added `-DetectOnly` and `scripts/Verify-SmartSlotLauncher.ps1`
- Docs updated in startup remediation report and configuration guide

### Added — Permanent database startup configuration (2026-12-05, uncommitted)

- Per-user local DB settings under `%LOCALAPPDATA%\SmartSlot` with Windows DPAPI password protection
- `AppConfigResolver` precedence (explicit `SMARTSLOT_DB_*` over local store; no silent fallback)
- `DatabaseSetupDialog` / login **Database settings…** with off-EDT test/save
- `DatabaseStartupVerifier` identity + 16-table schema checks
- Actionable connection error categories; `Start-SmartSlot.ps1` launcher
- Docs: `docs/SMARTSLOT_DATABASE_STARTUP_REMEDIATION_REPORT.md`, `docs/SMARTSLOT_STARTUP_AND_CONFIGURATION_GUIDE.md`

### Added — Phase 6 final demonstration readiness (2026-12-05, uncommitted)

- Substitutions **Demonstration scenario** source with three in-memory fixtures (eligible / no-eligible / zero-impact)
- Explainability panel for session context, ranking factors and rejection reasons
- Conflict `RepairPresentation` (readable types, quality N/A, destination day/period/room)
- Draft label de-duplication; operational-without-ACTIVE banner; conflict list top alignment
- Docs: `docs/PHASE_6_FINAL_DEMONSTRATION_READINESS_REPORT.md`

### Fixed — Phase 6 Substitutions source/draft selector visibility (2026-12-04, uncommitted)

- Root cause: Timetable source + Draft controls shared one FlowLayout row with long leave labels; wrap clipped under BoxLayout preferred height
- Fix: stacked leave/date, source/draft, and action rows; width caps; Analyze identity block; Conflict simulate gated on repair selection
- Docs: `docs/PHASE_6_FINAL_SOURCE_SELECTOR_REMEDIATION_REPORT.md`

### Fixed — Phase 6 Substitutions data-loading (2026-12-04, uncommitted)

- Root cause: constructor-only catalog load before working-term selection; no `ModuleViewportAware` / Refresh lifecycle; draft load early-returned when `termId=0`
- Fix: reload on module show + Refresh data; approved-leave/draft catalog status states; Analyze gating; Leaves notify Substitutions
- Docs: `docs/PHASE_6_SUBSTITUTION_DATA_LOADING_REMEDIATION_REPORT.md`
- Leave ID 11 operator APPROVED status not modified by agent

### Phase 6 — Conflict intelligence, leaves/substitutions, optimization (2026-12-04, uncommitted)

**Packages 6A–6C** (working tree at HEAD `63f2c187…`):

- **6A:** `ConflictDiagnoser`, `RankedRepairEngine`, `RepairRecommendation`, demo scenarios, Conflict Analysis ranked repairs (simulate/discard; in-memory only).
- **6B:** `FacultyLeaveService`, `LeaveImpactAnalyzer`, `SubstituteCandidateFinder`, `SubstitutionService`, Faculty Leave and Substitution management panels.
- **6C:** `QualityAwareCandidateOrdering` (config default false), `LocalSearchOptimizer`, `ParallelAlgorithmComparator`, Timetable parallel compare + optimize selected.

Deferred: simulated annealing; timetable activation/lineage; persistent repair apply; Reports PDF.

Verification: see latest `mvn clean verify` in PROJECT_STATUS / substitution data-loading report. Managed IT on **883** and GUI acceptance pending operator. No schema migration. No Phase 6 commit yet.

Docs: `docs/PHASE_6_IMPLEMENTATION_REPORT.md`, design guides, `docs/PHASE_7_HANDOVER.md`.

### Phase 5 — Officially closed (2026-12-04)

Commit: `feat: implement explainable timetable scheduling engine and algorithm comparison`

Delivered: scheduling input/session expansion; hard constraints; greedy + bounded backtracking; independent validation; quality scoring; conflict explanations; explicit algorithm comparison; batch/faculty/room views with theory/lab rendering; atomic draft persistence; saved retrieval; duplicate-draft prevention; cancellation; responsive + content-adaptive UI; FlatLaf-compatible button styles; managed IT + dataset audit.

Verification: operator live **257/257** on baseline **883** (COMPARE_OK); final offline **227/227**; operator dynamic-layout GUI accepted. Drafts 184/185/212 and solvers 109/110/155 preserved. Phase 6 not started.

### Fixed — Phase 5 global dynamic layout and intelligent scrolling (2026-12-04)

- Root causes: hardcoded 360px management table viewports + `fillsViewportHeight`; CENTER-expanded Conflict/Management layouts; `CardLayout` preferred size = max of all modules
- Shared `VisibleCardPanel`, `AdaptiveTableSupport`, `AdaptiveTextSupport`; ManagementPagePanel top-aligned content card with actions under the table
- Dashboard / placeholders compacted; Availability and Timetable grids left as specialised layouts
- Offline: `mvn clean verify` **227/227**; operator GUI accepted

### Fixed — Phase 5 FlatLaf 3.8 STYLE compatibility (2026-12-04)

- Root cause: `PrimaryButton` / `SecondaryButton` / `SidebarItem` replace FlatLaf’s `FlatButtonBorder` with EmptyBorder / LineBorder / borderless type, so STYLE keys `borderColor*` and `focusWidth` / `innerFocusWidth` raised `UnknownStyleException` (SEVERE) while tests still passed
- Fix: `ButtonStyles` retains only FlatButtonUI styleable fill/foreground keys; focus via `setFocusPainted(true)`; visible outlines remain Swing borders
- Regression: `ButtonStylesContrastTest` constructs real FlatLaf buttons, asserts no unknown-style SEVERE on production styles, and proves capture detects intentional `borderColor`
- Operator final managed IT (pre-fix, 11:23 IST): offline **217** + IT **40** = **257/257**; DB **883** COMPARE_OK; drafts 184/185/212 preserved
- Agent offline after fix: `mvn clean verify` **219/219** PASS; `git diff --check` exit 0; no production UnknownStyleException
- Status: **PHASE_5_FINAL_COMPATIBILITY_FIX_COMPLETE_PENDING_COMMIT_APPROVAL**

### Added — Phase 5 final engineering closure (2026-12-03)

- Saved Timetables tab: read-only list/open of persisted drafts (term filter, metadata, weekly views)
- Canonical `ScheduleContentFingerprint` duplicate-draft prevention under version advisory lock
- Explicit Greedy/Backtracking selection after Compare Algorithms (Save Draft bound to selection)
- Timetable cell multiline/tooltips, classroom/laboratory views, global vs filtered period counts, scroll reset
- Cancellation behavior tests; fingerprint unit tests; Phase5SchedulingIT managed-mode path for 818-record demo DB
- Fingerprints extended to timetables / timetable_entries / solver_runs (credential-safe aggregates)
- Docs: `PHASE_5_FINAL_ENGINEERING_CLOSURE_REPORT.md`
- Offline: **186/186**; live managed IT + final GUI checks pending; no commit yet
- Status: **PHASE_5_ENGINEERING_COMPLETE_PENDING_LIVE_AND_GUI**

### Added — Phase 5 scheduling engine, UI, and draft persistence (2026-12-03)

- Independent `com.smartslot.scheduler` (input prep, HC-01–16, greedy, backtracking, validator, scoring, explanations)
- `TimetableSchedulingService` with compare + fingerprint-gated atomic Save Draft (null parent)
- Timetables / Conflict analysis Swing modules (batch/faculty/room views, cancel, demo purpose)
- Offline tests expanded through GUI remediation to **180**; reference-equivalent 63-period offline COMPLETE (greedy + BT); `Phase5SchedulingIT` for `-Pdb-it`
- Quality presentation: empty → N/A; partial provisional; final; invalid (never empty-as-100)
- Save Draft: FINAL quality + purpose recheck + expanded fingerprint + version advisory lock
- Docs: Phase 5 reports, engine/constraint/scoring/persistence designs, demo/user guides, Phase 6 handover
- Operator live verification: **212/212**, smoke 688 (2026-12-03 14:33 IST); later demo dataset **818** with drafts 184/185
- GUI remediation: responsive Timetables form, readable purposes, conditional demo ack, readiness summary, empty states, Compare action

### Accepted — Phase 4 formal closure (2026-12-03)

- Operator: two `mvn -Pdb-it clean verify` → **170/170** each (135 unit + 35 IT); smoke ×2 **SMOKE_OK** at **688/688**
- Operator: all 15 manual GUI acceptance checks passed
- Verdict: **PHASE_4_READY_TO_COMMIT** (commit not executed until authorized)
- Docs: `PHASE_4_FINAL_CLOSURE_REPORT.md`, checklist, `PHASE_5_HANDOVER.md`
- EDT regression doubles return empty JDBC results (no AsyncUi WARN from null `PreparedStatement`)
- Deferred: `PasswordFieldPanel` deprecated `getText()` caret length; thin JAR / Maven interrupt vs GUI shutdown distinction documented

### Fixed — Phase 4 workspace initialization after login

- Root cause: `AvailabilityManagementPanel` initialized `JTable` before `blueprint`, so `GridModel.getColumnCount()` NPE'd during construction and blocked shell open
- Symptom: Connected login succeeded, then "Signed in, but the workspace could not be opened. Try again."
- Fix: initialize empty `GridBlueprint` before the table; defensive column-count guards; EDT regression suite
- Offline: `mvn clean verify` → **135** tests, 0 failures; see `docs/PHASE_4_WORKSPACE_INITIALIZATION_FIX_REPORT.md`

### Fixed — Phase 4 authentication, login UI and application lifecycle

- Login error area no longer clipped (removed fixed 280px form height; reserved message space; FormField natural heights)
- Auth diagnostics via sanitized JDBC failure category/SQLState/vendor; shell-open failures separated from credential failures
- `UiWorkers` + `ApplicationLifecycle` cancel app workers, clear session, dispose windows, then exit; logout prepares for re-login without JVM shutdown
- Docs: `PHASE_4_AUTH_LIFECYCLE_REMEDIATION_REPORT.md`; README launch/shutdown notes

### Fixed — Phase 4 live integration harness (shared TX savepoint isolation)

- Root cause: shared-connection proxy forwarded full `rollback()`, wiping prior fixtures after expected `ValidationException`
- Final design: outer rollback-only TX + per-TM JDBC savepoints (logical commit releases savepoint; logical rollback restores to savepoint only)
- Replaces interim unconditional rollback no-op (which could leave failed-unit DML visible)
- Offline regressions cover fixture survival, failed-unit undo, no physical commit, cleanup rollback + lock release
- Explains Phase4AcademicCrudIT Errors A/B/C; production TM/services unchanged; ADR-025 preserved

### Fixed — Phase 4 final GUI remediation (availability matrix + management chrome)

- Root cause: AsyncUi busy flag blocked nested `loadMatrix` after combo load — period columns never appeared
- Dynamic availability grid via `AvailabilityGridSupport` (period + time headers; MISSING vs NOT_APPLICABLE)
- Advisory locks held through commit (no early RELEASE_LOCK); IT harness releases locks on rollback/close
- ManagementPagePanel fixed chrome + scrollable table; faculty/qualification/requirement human-readable labels
- Login form width constrained and centered; offline regression tests added
- See `docs/PHASE_4_FINAL_REMEDIATION_REPORT.md`

### Added — Phase 4 targeted completion (CRUD ITs + managed dataset mode)

- `Phase4AcademicCrudIT` service-level Failsafe suite with shared non-committing connection (preserves 688)
- Explicit managed-dataset verifier/support; dual-property selection; offline mode regression tests
- MySQL advisory locks for ACTIVE term and weekday time-slot writes; availability leave-module unsaved guard
- `AcceptedBaselines` shared by smoke/IT; Surefire was **116** offline before final remediation (**122** after)

### Added — Phase 4 academic data management (implementation; acceptance pending)

- Services and Swing modules for terms, departments, faculty, subjects, batches, rooms, time slots, qualifications, availability and teaching requirements
- Session-authorized writes, dependency-safe deactivation, availability matrix, scheduling-readiness checks
- Working-term context; ended-term calendar warning via injectable clock
- Docs: Phase 4 reports/guides; Mode A/B dataset testing strategy
- Offline unit coverage for overlap, term policy, constraints and baseline mode selection
- Proposed commit (not executed): `feat: implement academic data management and scheduling configuration modules`

### Completed — Phase 3 formal closure (2026-12-02)

- Operator evidence: two consecutive `mvn -Pdb-it verify` → **95 + 26 = 121/121**; `INTEGRATION_EXIT_CODE=0`
- Smoke `phase3-admin`: **688** / users=1; `SMOKE_EXIT_CODE=0`
- Administrator preserved (id=62, username=`admin`); operational tables empty
- Dashboard/shell accepted via operator screenshots (8 KPIs, full labels, chart, Connected status)
- Docs: `PHASE_3_FINAL_ACCEPTANCE_REPORT.md`; ADR-027 dual baselines (687 / 688)
- ADR-025 limitations preserved; Phase 4 not started

### Fixed — Phase 3 integration baseline total assertions (687 → 688)

- Operator `mvn -Pdb-it verify`: 24/26 IT passed; `BaselinePreservationIT` and `DatabaseSafetyGuardIT` failed on hardcoded total **687** while DB had **688**
- Centralized Phase 2 (687/users=0) and Phase 3 (688/users=1) baselines in `IntegrationDbSupport`; Failsafe uses `EXPECTED_TOTAL_RECORDS`
- Added offline `AcceptedBaselineDefinitionTest`; administrator preserved (no delete/recreate; no admin id hardcoding)

### Changed — Phase 3 UI/UX refinement for demonstration readiness

- Content-aware primary/secondary button sizing (fixes truncated Refresh/Logout/quick actions)
- Compact 2×4 dashboard KPI grid; improved weekly-demand chart (zero-based scale, values, gridlines, total)
- Sidebar hover/spacing polish; friendly Connected status with diagnostic tooltip
- Integration baseline updated to post-bootstrap **688 / users=1** (legitimate admin preserved)

### Added — Phase 3 authentication, dashboard and administrator UI

- PBKDF2-HMAC-SHA256 password hashing (`PasswordHasher`) and password policy
- `AuthenticationService`, `SessionManager`, process-local login throttle
- Explicit `AdminBootstrap` first-admin utility (operator-authorized; admin id=62 created)
- FlatLaf login, application shell, dashboard with live MySQL metrics
- Offline unit coverage expanded (95 Surefire tests at Phase 3 closure)
- Docs: Phase 3 implementation report, bootstrap guide, acceptance checklist

### Completed — Phase 2 formal closure (2026-12-01)

- Operator live verification: Surefire 41 + Failsafe 22 = **63/63** passed; `INTEGRATION_EXIT_CODE=0`
- Post-IT JDBC smoke: **687/687**, operational tables empty, `SMOKE_OK`
- ADR-025 accepted as temporary MCA composite self-FK mitigation
- Phase 2 stages 2A–2H formally closed; Phase 3 not started

### Fixed — Stage 2G Failsafe solver_runs exception boundary

- Raw SQL `ck_solver_runs_status` negative test now asserts `SQLException` (vendor 3819 + constraint name), not DAO `DataIntegrityException`
- DAO `ck_solver_runs_quality` path retains `DataIntegrityException` with SQL cause verification

### Fixed / verified — Stage 2G recovery and FK hardening

- Operator targeted recovery of five leaked IT timetable fixtures committed; baseline restored to **687** / `timetables=0` (`SMOKE_OK`)
- Operator FK diagnostic: `FK_DIAGNOSTIC_RESULT=ACCEPTED` (exit 1); post-rollback baseline PASS
- `TimetableParentConsistency` rejects cross-term, missing, and self-parent references on DAO insert/update
- Rollback-only `CompositeForeignKeyDiagnostic` measures raw-SQL composite self-FK behaviour without committing
- Rollback-failure paths discard connections without restoring auto-commit (`TransactionManager`, IT harness)
- ADR-025 proposed temporary MCA mitigation (retain DB FK + DAO guard); formal architectural acceptance pending

### Added — Stage 2G/2H integration testing and Phase 2 acceptance docs

- Maven Failsafe profile `db-it` for live MySQL ITs; Surefire remains offline-only
- Integration harness with identity/baseline safety guards and rollback-first fixtures
- DAO, constraint, transaction, security, snapshot, and baseline-preservation IT classes
- SqlExceptionTranslator maps MySQL CHECK vendor code 3819 to `DataIntegrityException`
- Removed password-length logging from `ReadOnlyJdbcSmokeProbe`
- Docs: `STAGE_2G_INTEGRATION_TEST_REPORT.md`, `PHASE_2_FINAL_ACCEPTANCE_REPORT.md`, FK investigation + recovery plan

### Fixed — exec-maven-plugin main-class override for JDBC smoke probe

- Replaced hardcoded `exec-maven-plugin` `<mainClass>` with overridable `${exec.mainClass}` (default `SmartSlotApplication`)
- PowerShell can now run the read-only probe without launching Swing:
  `mvn -q exec:java "-Dexec.mainClass=com.smartslot.tools.ReadOnlyJdbcSmokeProbe"`
- Probe reports health, DAO counts, and SchedulingSnapshot load; exits cleanly when credentials are missing

### Completed — Stage 2E + Stage 2F JDBC persistence foundation

- Extended `AppConfig` with completeness validation, password-safe diagnostics, and insecure-URL rejection
- Added DataSource-backed connection provider, transaction manager, read-only health check, and persistence exception hierarchy
- Implemented 16 domain models/enums, JDBC DAOs for all approved tables, `SchedulingSnapshot` loader, and `PersistenceFactory`
- Offline unit suite expanded; `mvn clean verify` remains independent of live MySQL
- Optional operator probe: `ReadOnlyJdbcSmokeProbe` (read-only; no Stage 2G writes)
- Stopped before Stage 2G; no schema/seed/privilege/UNRELATED_COHOSTED_APP/git-commit changes

### Completed — Stage 2D academic seed execution

- Controlled dual-session seed of the approved synthetic academic dataset completed and committed in `smartslot_db`
- Actual committed total: **687** records; operational tables remain empty
- Pre-COMMIT visibility: Session A 687 / Session B 0; post-COMMIT both sessions independently see 687
- Post-COMMIT integrity script A01–A08 all passed; runtime grants remain DML-only
- Stage 2D stopped at Gate 2D-B pending Stage 2E authorization

### Fixed — Stage 2D verification SQL reserved-word alias

- Renamed `CURRENT_USER() AS current_user` to `AS authenticated_account` in `04_seed_data_integrity_checks.sql` after runtime `ERROR 1064`
- First seed transaction rolled back safely; empty baseline reconfirmed; seed restarted only after explicit approval

### Changed — Stage 2D transaction-state compatibility resolution

- Removed inaccessible `information_schema.innodb_trx` probe from A09 after runtime `ERROR 1227` (PROCESS required)
- Replaced transaction confirmation with session-local controls plus independent Session B visibility checks

### Added — Stage 2D preparation artifacts

- Transaction-ready fictional seed scripts, seed integrity checks, feasibility witness/validator/comparer, and Stage 2D design docs
- Final acceptance report: `docs/STAGE_2D_FINAL_ACCEPTANCE_REPORT.md`

### Fixed — Stage 2C MySQL ERROR 3818 (compatibility)

- Removed unsupported `ck_timetables_not_self_parent` CHECK (cannot reference AUTO_INCREMENT `timetables.id`)
- ADR-016: self-parent / ancestry cycles → planned Java `TimetableService` (not implemented yet)
- Original V001 SHA-256 preserved in incident record; corrected V001 SHA-256 recorded
- Inventory confirmed: 11 tables / 88 columns / 61 constraints / 34 indexes / zero rows; no material drift
- Forward-only recovery script `stage2c_recovery_v001.sql` prepared and executed successfully with `MYSQL_EXIT_CODE=0`

### Verified — Stage 2C provisioning and recovery

- `smartslot_db` provisioned with `utf8mb4` / `utf8mb4_unicode_ci`
- `smartslot_app@localhost` provisioned with DML-only grants on `smartslot_db.*`
- Runtime password was reset privately after a forgotten-password authentication failure; no password recorded in project files or chat
- Temporary login-path `smartslot_stage2c_admin` was removed after both the failed original migration and the successful forward-only recovery
- Runtime MySQL client authentication succeeded: `DATABASE() = smartslot_db`, `CURRENT_USER() = smartslot_app@localhost`, `SELECT 1` succeeded, `SHOW GRANTS` confirmed only USAGE + SELECT/INSERT/UPDATE/DELETE
- Final schema verification confirmed 16 base tables, 150 columns, 104 constraints, 72 distinct table indexes, InnoDB throughout, and zero rows in all 16 tables

### Changed — Stage 2C provisioning progress

- `smartslot_db` and `smartslot_app@localhost` (DML-only) provisioned
- First V001 apply exited `1` at `CREATE TABLE timetables`; login-path cleaned up
- Operator runbook exit-code capture corrected (`$LASTEXITCODE`, not inline `%ERRORLEVEL%`)

### Added — Phase 2A/2B (design / SQL; provisioning completed in Stage 2C)

- Final V001 16-table MySQL schema SQL (`database/migrations/V001__initial_schema.sql`)
- Provisioning instructions for `smartslot_db` and `'smartslot_app'@'localhost'`
- Proposed fictional seed scripts (not executed)
- Schema verification SQL scripts
- `docs/DATABASE_ERD.md`, `docs/DATA_DICTIONARY.md`, `docs/DATABASE_NORMALIZATION.md`, `docs/DATABASE_CONSTRAINT_MATRIX.md`
- ADR-014 correcting timetable versioning and faculty leave decisions
- ADR-015 composite FK / substitution integrity strengthenings (pre-provisioning review)

### Added

- Phase 1 professional project initialization
- Maven project `com.smartslot:smartslot:0.1.0-SNAPSHOT` (Java 21)
- Dependencies: FlatLaf 3.8, MySQL Connector/J 26.10.0, SLF4J 2.0.17, JUnit Jupiter 5.14.5
- Application entry point `SmartSlotApplication` with FlatLaf bootstrap
- Foundation smoke-test window `FoundationFrame`
- `AppConfig` environment variable contract for future JDBC use
- Unit tests for configuration defaults and JDBC URL safety flags
- Complete documentation set under `docs/`
- Permanent Cursor rules (`.cursor/rules/smartslot.mdc`)
- `.gitignore`, `.editorconfig`, `.env.example`
- `database/README.md` placeholder for Phase 2 SQL artifacts
- Phase 1.1 quality audit ADRs (protobuf exclusion; thin JAR packaging)
- Database blueprint open-decision checklist (DB-DEC-001…007)

### Changed

- README clarifies planned vs implemented scope and thin-JAR launch limitations
- `AppConfigTest` uses assumptions when DB env vars are present; adds blank-password coverage
- `SmartSlotApplication` checks FlatLaf setup result and guards EDT UI failures
- `.gitignore` env patterns clarified (`.env.*` with `!.env.example`)
- Phase 1.2: database blueprint updated from 15 to **16** tables (`academic_terms` added; `timetables.academic_term_id` required)
- Phase 1.2: DB-DEC-001…007 recorded as approved; ADR-013 added

### Security

- Documented least-privilege DB plan and secret-handling rules
- Default JDBC URL avoids `useSSL=false` and `allowPublicKeyRetrieval=true`

### Verified

- Manual foundation GUI startup via `mvn exec:java` (user-confirmed 2026-11-29): title, name, subtitle, version, status message, no DB credentials required, no startup exceptions
- Application shutdown behavior not separately verified

### Notes

- No MySQL schema/user provisioning executed in Phase 1 / 1.1 / 1.2
- Stage 2D and later remain blocked behind Gate 2 approval
- Initial local Git commit created in Phase 1.2; no remote push
