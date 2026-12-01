# Changelog

All notable changes to SmartSlot are documented in this file.

## [Unreleased]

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
