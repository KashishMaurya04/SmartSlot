# SmartSlot — Architectural Decision Log

## ADR-001 — Desktop Swing instead of web frameworks

| Field | Value |
|---|---|
| Date | 2026-11-29 |
| Status | Accepted |
| Context | MCA individual project, 3–4 weeks, intermediate Java |
| Decision | Build a Java Swing desktop application |
| Alternatives | Spring Boot + React/Angular; JavaFX |
| Reason | Matches approved stack, avoids full-stack complexity, easy local demo |
| Consequences | No browser UI; packaging is desktop-oriented |

## ADR-002 — FlatLaf for Look and Feel

| Field | Value |
|---|---|
| Date | 2026-11-29 |
| Status | Accepted |
| Context | Default Metal L&F looks dated |
| Decision | Use FlatLaf (Light theme initially) |
| Alternatives | System L&F; custom UIManager hacks |
| Reason | Modern appearance with minimal custom painting |
| Consequences | Dependency on `com.formdev:flatlaf` |

## ADR-003 — JDBC without ORM

| Field | Value |
|---|---|
| Date | 2026-11-29 |
| Status | Accepted |
| Context | Academic clarity and control over SQL |
| Decision | Use JDBC + DAO pattern |
| Alternatives | Hibernate/JPA; MyBatis |
| Reason | Transparent SQL, fewer abstractions for viva defense |
| Consequences | More boilerplate; requires careful resource/transaction handling |

## ADR-004 — Layered modular monolith

| Field | Value |
|---|---|
| Date | 2026-11-29 |
| Status | Accepted |
| Context | Need clear separation without microservices |
| Decision | UI → Controller → Service → DAO + independent scheduler |
| Alternatives | Single package spaghetti; microservices |
| Reason | Maintainable for one developer; testable layers |
| Consequences | Must enforce dependency direction in reviews |

## ADR-005 — Independent scheduling engine

| Field | Value |
|---|---|
| Date | 2026-11-29 |
| Status | Accepted |
| Context | Algorithms must be unit-testable without Swing/DB |
| Decision | `scheduler` package depends only on domain models/DTOs |
| Alternatives | Embed solvers in services with JDBC callbacks |
| Reason | Pure algorithm testing; cleaner explanations |
| Consequences | Requires mapping layer between persistence and problem models |

## ADR-006 — Greedy first, backtracking second

| Field | Value |
|---|---|
| Date | 2026-11-29 |
| Status | Accepted |
| Context | Need MVP quickly, then stronger search |
| Decision | P0 greedy; P1 bounded backtracking (+ optional SA in P2) |
| Alternatives | Only exact solvers; genetic algorithms |
| Reason | Realistic timeline; comparable algorithms for academic analysis |
| Consequences | Partial solutions possible; must document limitations |

## ADR-007 — Dedicated database account

| Field | Value |
|---|---|
| Date | 2026-11-29 |
| Status | Accepted |
| Context | Shared MySQL host may also serve UNRELATED_COHOSTED_APP |
| Decision | `smartslot_db` + `smartslot_app` with DML-only runtime grants |
| Alternatives | Application uses root/local_mysql_admin |
| Reason | Least privilege; isolate from other databases |
| Consequences | Admin must run DDL separately |

## ADR-008 — Defer P2 optional features

| Field | Value |
|---|---|
| Date | 2026-11-29 |
| Status | Accepted |
| Context | Fixed delivery window |
| Decision | P2 only if P0/P1 stable |
| Alternatives | Build SA and versioning early |
| Reason | Protect MVP completion |
| Consequences | Some differentiators may be documented as future work |

## ADR-009 — MySQL Connector/J 26.10.0

| Field | Value |
|---|---|
| Date | 2026-11-29 |
| Status | Accepted |
| Context | Server version is MySQL 26.10.0 |
| Decision | Use `com.mysql:mysql-connector-j:26.10.0` (exclude unused protobuf) |
| Alternatives | Older 8.x/9.x connectors |
| Reason | Version alignment with installed server |
| Consequences | Connectivity verification deferred to Phase 2 |

## ADR-010 — SLF4J Simple for Phase 1 logging

| Field | Value |
|---|---|
| Date | 2026-11-29 |
| Status | Accepted |
| Context | Need logging without heavy infrastructure |
| Decision | `slf4j-api` + `slf4j-simple` |
| Alternatives | Logback; Log4j2 |
| Reason | Lightweight, sufficient for desktop academic app |
| Consequences | Limited advanced appenders; upgrade possible later |

## ADR-011 — Exclude protobuf-java from MySQL Connector/J

| Field | Value |
|---|---|
| Date | 2026-11-29 |
| Status | Accepted (Phase 1.1 confirmed) |
| Context | Connector/J transitively depends on protobuf for X DevAPI |
| Decision | Exclude `com.google.protobuf:protobuf-java` |
| Alternatives | Keep protobuf; shade later |
| Reason | SmartSlot uses classic JDBC only; Oracle documents exclusion when X DevAPI is unused |
| Consequences | Standard JDBC unaffected; X DevAPI / some MySQL X Protocol features unavailable (not required) |

## ADR-012 — Thin JAR packaging for Phase 1

| Field | Value |
|---|---|
| Date | 2026-11-29 |
| Status | Accepted |
| Context | maven-jar-plugin sets Main-Class only |
| Decision | Ship thin JAR; launch via `mvn exec:java` during development |
| Alternatives | maven-shade-plugin fat JAR now |
| Reason | Avoid premature packaging complexity; classpath managed by Maven |
| Consequences | `java -jar` alone will fail without dependency classpath; fat JAR deferred |

## ADR-013 — Sixteen-table MVP schema decisions (DB-DEC-001…007)

| Field | Value |
|---|---|
| Date | 2026-11-29 |
| Status | Accepted (Phase 1.2) |
| Context | Phase 1.1 left seven DB design questions open before DDL |
| Decision | Adopt the 16-table blueprint with `academic_terms`; see resolutions below |
| Alternatives | Term-as-attribute only; slot-range leaves; default-available semantics; extra preferences/audit tables |
| Reason | Clear academic grouping, least-surprise availability, MVP simplicity |
| Consequences | Phase 2 DDL must include `academic_terms` and `timetables.academic_term_id` |

### Resolutions (Phase 1.2 baseline; see ADR-014 for Phase 2 corrections)

1. **DB-DEC-001:** Add `academic_terms`; require term scope on timetables (later also availability/requirements).
2. **DB-DEC-002:** Version via timetable rows + DRAFT/ACTIVE/ARCHIVED; no version-link table (**refined in ADR-014**).
3. **DB-DEC-003:** Day-level leave (**superseded by ADR-014**).
4. **DB-DEC-004:** Missing availability row = unavailable.
5. **DB-DEC-005:** Expand weekly occurrences in the scheduler; no instance child table.
6. **DB-DEC-006:** Multi-period = one entry row per slot + `session_group_id`.
7. **DB-DEC-007:** Defer `preferences` and `audit_log`.

## ADR-014 — Phase 2 final DB-DEC corrections (versioning + leaves)

| Field | Value |
|---|---|
| Date | 2026-11-29 |
| Status | Accepted (Phase 2A — supersedes conflicting ADR-013 items) |
| Context | Phase 2 master prompt finalized versioning and leave requirements |
| Decision | Implement enhanced `timetables` versioning fields + multi-day/partial `faculty_leaves` |
| Alternatives | Keep Phase 1.2 day-level leave; separate version-link table |
| Reason | Matches approved Phase 2 requirements for ACTIVE uniqueness and leave semantics |
| Consequences | V001 schema includes `version_number`, `parent_timetable_id`, generated `active_term_key`, and leave range/partial fields |

### Final resolutions used by V001

1. **DB-DEC-001:** `academic_terms` with year/term/dates/status; term-scope availability, requirements, timetables, solver_runs.
2. **DB-DEC-002:** `version_number`, nullable `parent_timetable_id`, DRAFT/ACTIVE/ARCHIVED; UNIQUE(term, version); one ACTIVE per term via generated unique key; institution-wide scope per term.
3. **DB-DEC-003:** `start_date`/`end_date`, `FULL_DAY`/`PARTIAL_DAY`, nullable slot FKs; CHECKs for date order and partial/full rules; weekday/slot order in Java.
4. **DB-DEC-004:** Explicit term+faculty+slot availability; missing = unavailable.
5. **DB-DEC-005:** `sessions_per_week` + `periods_per_session`; expand in Phase 5.
6. **DB-DEC-006:** One `timetable_entries` row per period + `session_group_id` + occupancy UNIQUEs.
7. **DB-DEC-007:** Still no `preferences` / `audit_log` tables.

## ADR-015 — Composite FK integrity strengthenings (pre-provisioning)

| Field | Value |
|---|---|
| Date | 2026-11-29 |
| Status | Accepted (Phase 2A/2B integrity review) |
| Context | Gate-1 review of cross-term, version parent, and substitution integrity |
| Decision | Add supporting UNIQUE keys + composite FKs; denormalize `academic_term_id` on entries and `time_slot_id` on substitutions with generated effective UNIQUEs |
| Alternatives | Java-only enforcement; 17th audit table |
| Reason | Enforce critical consistency in InnoDB without adding tables or unsupported CHECK subqueries |
| Consequences | V001 remains 16 tables; Java still required for cycles, overlaps, qualification, contiguous labs |

## ADR-016 — Remove unsupported timetables self-parent CHECK (MySQL 3818)

| Field | Value |
|---|---|
| Date | 2026-11-29 |
| Status | Accepted (Stage 2C migration compatibility) |
| Context | Applying V001 failed: `ERROR 3818 (HY000)` — `ck_timetables_not_self_parent` cannot refer to AUTO_INCREMENT `timetables.id` |
| Decision | Remove DB CHECK `ck_timetables_not_self_parent`; keep `parent_timetable_id` + composite same-term parent FK; enforce direct self-parent, ancestry cycles, and version relationship rules in planned Java `TimetableService` |
| Alternatives | Triggers; non-AUTO_INCREMENT PK; leave broken CHECK |
| Reason | MySQL forbids CHECK on AUTO_INCREMENT columns; preserve 16-table design and PK strategy without triggers |
| Consequences | Canonical V001 hash changes; partial schema recovery needed; future integration tests must reject self-parent and circular parents |

### Original constraint (rejected by MySQL 26.10.0)

```sql
CONSTRAINT ck_timetables_not_self_parent
    CHECK (parent_timetable_id IS NULL OR parent_timetable_id <> id)
```

### Corrected definition

No replacement CHECK. Comments in V001 document Java enforcement responsibility.

## ADR-017 — Forward-only recovery after partial V001 apply

| Field | Value |
|---|---|
| Date | 2026-11-29 |
| Status | Accepted and executed (Stage 2C) |
| Context | Original V001 partially applied through table 11, then failed at `timetables` with MySQL ERROR 3818 |
| Decision | Recover forward-only using `stage2c_recovery_v001.sql` containing only corrected tables 12–16 plus dependent indexes |
| Alternatives | Re-run full V001; destructive reset; `IF NOT EXISTS`; FK-check disable |
| Reason | Preserve the verified 11-table partial schema and avoid drift or destructive recovery |
| Consequences | Recovery exit code `0`; temporary login-path removed after use; runtime authentication later re-verified after a private password reset |

### Recorded hashes

- Corrected canonical V001: `D38967B686EAAECEDDAAC8F6F8C27A3307F4E5D985AB0EA51DD72429BA5236B8`
- Recovery script: `D3FE9DFD6F8C6DA7192696ED1D93BD168514C11F8C2010FF329AA4C71917D76F`

### Still planned in Java

- Timetable self-parent and circular ancestry rejection
- Transactional timetable activation
- Time-slot overlap and richer clock-time validation
- Faculty qualification / assignment consistency

## ADR-018 — Stage 2D synthetic dataset and manual transactional seed gate

| Field | Value |
|---|---|
| Date | 2026-11-29 |
| Status | Accepted and executed (Stage 2D closed 2026-11-30) |
| Context | Stage 2D requires realistic academic sample data without mutating the DB before Gate 2D-A approval |
| Decision | Use a fully synthetic Indian higher-education demonstration dataset, explicit active-term availability rows, a constructive witness CSV, and an operator-controlled dual-session transaction with manual COMMIT / ROLLBACK review |
| Alternatives | Real institutional data; auto-commit batch seeds; implicit availability defaults; production scheduler implementation in Stage 2D |
| Reason | Preserves privacy, reproducibility, explainability, and rollback safety while staying within current schema and privileges |
| Consequences | 687 records committed and independently verified; operational tables remain empty; Stage 2D stopped at Gate 2D-B before Stage 2E |

## ADR-019 — Dual-session visibility instead of PROCESS / innodb_trx

| Field | Value |
|---|---|
| Date | 2026-11-30 |
| Status | Accepted and executed |
| Context | `information_schema.innodb_trx` returned ERROR 1227 for DML-only `smartslot_app` |
| Decision | Do not grant PROCESS; confirm uncommitted seed state via Session B empty visibility while Session A holds the open transaction |
| Alternatives | Grant PROCESS; use administrative session; rely only on `@@autocommit` |
| Reason | Preserves least privilege and provides observable evidence of uncommitted changes |
| Consequences | Seed runbook and A09 no longer depend on `innodb_trx`; dual-session confirmation is mandatory before COMMIT |

## ADR-020 — Verification SQL reserved-alias remediation

| Field | Value |
|---|---|
| Date | 2026-11-30 |
| Status | Accepted and executed |
| Context | First seed attempt failed verification SOURCE with ERROR 1064 near `current_user` |
| Decision | Rename reserved aliases (`authenticated_account`, `session_account`, `review_status`), roll back the first transaction, and restart seed only after explicit approval |
| Alternatives | Quote the reserved alias; skip identity SELECT; continue with failed SOURCE |
| Reason | Keeps verification SQL portable and preserves empty-baseline safety after rollback |
| Consequences | Corrected verification hash recorded; second controlled seed execution succeeded and was committed |

## ADR-021 — DataSource without custom pool; Connection-first DAOs

| Field | Value |
|---|---|
| Date | 2026-11-30 |
| Status | Accepted |
| Context | Stage 2E/2F JDBC foundation for a single-user desktop app |
| Decision | Use MySQL Connector/J `MysqlDataSource` with no third-party pool; DAOs accept an explicit `Connection`; `TransactionManager` owns commit/rollback/close |
| Alternatives | HikariCP; shared static Connection; Spring transaction manager |
| Reason | Matches approved stack, keeps resource ownership clear for viva defense, avoids nested-transaction ambiguity |
| Consequences | Callers must obtain connections via `ConnectionProvider` or transactions; DAOs must not commit/close the shared transactional connection |

## ADR-022 — SchedulingSnapshot as algorithm-independent input bundle

| Field | Value |
|---|---|
| Date | 2026-11-30 |
| Status | Accepted |
| Context | Future greedy/backtracking solvers need a consistent academic-term dataset |
| Decision | Provide `SchedulingSnapshot` + JDBC repository loaded under one transactional connection; keep it free of algorithm logic |
| Alternatives | Per-solver ad-hoc queries; service-layer N+1 loads |
| Reason | Reduces inconsistent reads and keeps scheduler packages free of JDBC |
| Consequences | Missing availability rows remain absent; consumers must treat missing as unavailable |

## ADR-023 — Failsafe db-it profile for live MySQL verification

| Field | Value |
|---|---|
| Date | 2026-11-30 |
| Status | Accepted |
| Context | Need real MySQL constraint/DAO verification without making offline CI/unit runs depend on MySQL |
| Decision | Exclude `*IT.java` from Surefire; run them only under Maven profile `db-it` via Failsafe; missing credentials fail that profile |
| Alternatives | Always-on ITs with Assumptions.skip; Testcontainers; H2 surrogate |
| Reason | Preserves offline `mvn clean verify`; avoids fake MySQL compatibility claims; fails closed when IT is explicitly requested |
| Consequences | Operators must supply `SMARTSLOT_DB_*` for `-Pdb-it`; Phase 2 formal closure waits on live Failsafe evidence |

## ADR-024 — Rollback before auto-commit restore; catch assertion failures

| Field | Value |
|---|---|
| Date | 2026-11-30 |
| Status | Accepted |
| Context | Stage 2G live IT leaked 5 timetable fixtures after `AssertionFailedError` bypassed `catch (Exception)` and `setAutoCommit(true)` committed the txn |
| Decision | IT `runInRollback` and `TransactionManager` roll back on any `Throwable`/`Error` and always roll back before restoring auto-commit; on rollback failure discard connection without restoring auto-commit |
| Alternatives | Only catch RuntimeException; rely on test authors never failing inside fixtures |
| Reason | JUnit assertions are Errors, not Exceptions; JDBC drivers may commit on auto-commit restore with pending work |
| Consequences | Fixtures cannot leak on assertion failure; rollback failures are suppressed onto the primary throwable |

## ADR-025 — Application timetable parent consistency + raw-SQL FK diagnostic

| Field | Value |
|---|---|
| Date | 2026-12-01 |
| Status | **Accepted** (temporary MCA demonstration mitigation; operator-approved at Phase 2 closure) |
| Context | Operator diagnostic: `FK_DIAGNOSTIC_RESULT=ACCEPTED` (exit 1) with `foreign_key_checks=1`, `unique_checks=1`, parent id 8 term 4 / child id 9 term 5; successful rollback to 687; `innodb_native_foreign_keys=OFF`; precise MySQL internal bug not conclusively identified |
| Decision | Retain DB composite FK `fk_timetables_parent_same_term`; enforce same-term / missing / self-parent at DAO via `TimetableParentConsistency` with transactional `FOR UPDATE`; keep raw-SQL diagnostic separate; defer permanent DB-level remediation |
| Alternatives | Enable `innodb_native_foreign_keys` globally; drop composite FK; rely only on IT expectations |
| Reason | App path must reject invalid parents for demonstration integrity even when SQL-layer composite self-FK accepts cross-term rows under current server settings |
| Consequences | Direct SQL bypasses app guard; not a production-grade DB integrity guarantee; multi-record ancestry-cycle validation and academic-term immutability are mandatory before user-facing timetable versioning |

## ADR-026 — PBKDF2 password hashing and explicit admin bootstrap

| Field | Value |
|---|---|
| Date | 2026-12-01 |
| Status | Accepted (Phase 3 closed 2026-12-02) |
| Context | `users` starts empty; desktop admin auth required without web SSO |
| Decision | PBKDF2-HMAC-SHA256 versioned encodings; 600k iterations default; first admin via explicit `AdminBootstrap` only; generic auth errors + process-local throttle |
| Alternatives | Argon2id library; auto-create default admin; bcrypt |
| Reason | Uses JDK crypto only; avoids default credentials; keeps bootstrap operator-controlled |
| Consequences | Login CPU cost on workers; bootstrap must be authorized separately; throttle is not cluster-wide |

## ADR-028 — Application-enforced single ACTIVE academic term

| Field | Value |
|---|---|
| Date | 2026-12-02 |
| Status | Accepted (strengthened with advisory lock) |
| Context | Schema allows multiple ACTIVE rows; demonstration requires one operational term |
| Decision | Enforce at most one ACTIVE term via MySQL `GET_LOCK('smartslot.term.active')` plus `SELECT … FOR UPDATE` of existing ACTIVE rows inside the same transaction |
| Alternatives | DB unique filtered index; allow multiple ACTIVE; row locks only |
| Reason | Row locks alone do not serialize concurrent inserts when no ACTIVE row exists |
| Consequences | Direct SQL can still insert a second ACTIVE row; UI/services reject competing activation |

## ADR-029 — Missing faculty availability means unavailable

| Field | Value |
|---|---|
| Date | 2026-12-02 |
| Status | Accepted (reaffirmation for Phase 4 editors) |
| Context | Availability matrix can stage explicit available/unavailable cells |
| Decision | Preserve missing-row semantics; Save uses targeted insert/update only; never treat missing as available |
| Alternatives | Materialize all cells as unavailable on first open |
| Reason | Matches SchedulingSnapshot / Phase 5 contract and avoids accidental availability |
| Consequences | Unconfigured faculty appear fully unavailable until rows are saved |

## ADR-027 — Dual supported integration baselines (687 / 688)

| Field | Value |
|---|---|
| Date | 2026-12-02 |
| Status | Accepted |
| Context | After authorized AdminBootstrap, live DB has users=1 / total 688; Phase 2 historical baseline remains 687 / users=0 |
| Decision | Centralize `PHASE2_PRE_BOOTSTRAP_BASELINE` and `PHASE3_POST_BOOTSTRAP_BASELINE` in `IntegrationDbSupport`; Phase 3 Failsafe requires post-bootstrap + legitimate ACTIVE ADMIN; smoke modes `phase2` and `phase3-admin` |
| Alternatives | Always expect 687; derive expectations from live counts; delete admin for IT |
| Reason | Preserves academic seed integrity and the legitimate administrator without concealing leaks |
| Consequences | Hardcoded total 687 in Phase 3 IT assertions is invalid; unsupported baselines fail closed |

## ADR-030 — Phase 4 formal acceptance and commit gate

| Field | Value |
|---|---|
| Date | 2026-12-03 |
| Status | Accepted |
| Context | Operator completed two live `mvn -Pdb-it clean verify` (170/170), smoke ×2 (688/688), and all Phase 4 manual GUI checks; workspace-init NPE fixed |
| Decision | Mark Phase 4 formally accepted and **PHASE_4_READY_TO_COMMIT**; commit only when operator authorizes; do not start Phase 5 until separately authorized; preserve ADR-025, 688 baseline, and reference term dates |
| Alternatives | Defer acceptance for PasswordFieldPanel deprecation polish; require fat JAR before closure |
| Reason | Remaining items are non-blocking maintenance/lifecycle documentation; demonstration surface is academic management |
| Consequences | Phase 5 scheduling engine may begin only after explicit authorization; proposed commit message retained until operator runs Git commit |

## ADR-034 — Phase 5 official closure

| Field | Value |
|---|---|
| Date | 2026-12-04 |
| Status | Accepted |
| Context | Operator accepted final dynamic layout GUI; managed IT COMPARE_OK on baseline 883; offline 227/227 after UI-only layout remediation |
| Decision | Officially close Phase 5 with local commit `feat: implement explainable timetable scheduling engine and algorithm comparison`; preserve 688/818/883 baselines and drafts 184/185/212; do not start Phase 6 until separately authorized |
| Alternatives | Defer commit for further cosmetic polish; re-run live IT after UI-only changes |
| Reason | Functional and layout acceptance complete; live IT evidence predates final UI-only corrections but DB was preserved and UI changes are non-persistence |
| Consequences | Phase 6 may begin only after explicit authorization; historical duplicate drafts retained intentionally |

## ADR-031 — Phase 5 accelerated scheduling engine (preview-first drafts)

| Field | Value |
|---|---|
| Date | 2026-12-03 |
| Status | Accepted — Phase 5 officially closed 2026-12-04 |
| Context | Demo dates 7/14 Dec 2026; reference ACTIVE term calendar ends 5 Dec 2026; operator authorized all three Phase 5 packages |
| Decision | Independent `scheduler` package (no Swing/JDBC); greedy + backtracking; independent validator; quality 0–100; expired-term demonstration purpose with acknowledgement; generate/compare are in-memory; Save Draft only for complete validated schedules with null parent + fingerprint staleness check |
| Alternatives | Auto-persist every run; activate timetables in Phase 5; alter term dates; add schema tables |
| Reason | Protects 688 baseline, ADR-025, and demo honesty while delivering explainable scheduling |
| Consequences | Live `db-it` + GUI checklist required before Phase 5 commit; activation/lineage/repairs deferred to Phase 6 |

## ADR-032 — Phase 5 saved retrieval, duplicate drafts, and managed 818 dataset

| Field | Value |
|---|---|
| Date | 2026-12-03 |
| Status | Accepted — Phase 5 officially closed 2026-12-04 (demo baseline now 883) |
| Context | Operator verified 818-record demo DB with drafts 184/185; missing saved UI; accidental duplicate saves; ambiguous Compare save target |
| Decision | Read-only Saved Timetables UI; application-level canonical content fingerprint under version advisory lock (no schema migration); explicit Greedy/Backtracking selection after Compare; keep strict baseline 688; require managed-mode properties for Failsafe on non-688 datasets |
| Alternatives | Unique DB constraint (needs migration); silent overwrite; auto-prefer Backtracking; rewrite baseline to 818 |
| Reason | Demonstration readiness without destroying historical drafts or weakening reference assertions |
| Consequences | Direct SQL can still insert duplicates; Phase5SchedulingIT fail-closes on 818 without managed confirmation; activation remains Phase 6 |

## ADR-033 — Shared DatasetModeContext for Failsafe

| Field | Value |
|---|---|
| Date | 2026-12-04 |
| Status | Accepted — operator managed IT passed 2026-12-04 on baseline 883 |
| Context | Managed IT on 818 failed in 9 IT classes: `assertSafeDatabase` always called `AcceptedBaselines.resolve` (688-only) |
| Decision | Central `DatasetModeContext` with immutable captured managed baseline; `assertSafeDatabase` / `assertBaselineUnchanged` mode-aware; keep strict 688 constants; never hard-code 818; forward managed props in Failsafe `systemPropertyVariables` |
| Alternatives | Skip IT classes on managed; rewrite reference baseline to 818; per-class ad hoc guards only |
| Reason | Preserve reference honesty and demonstration dataset integrity |
| Consequences | Operator must re-run managed Failsafe; offline suites for mode selection live outside `com.smartslot.it` (Surefire excludes `**/it/**`) |

## ADR-035 — Lexicographic ranked repair model (Phase 6A)

| Field | Value |
|---|---|
| Date | 2026-12-04 |
| Status | Accepted (implementation) |
| Context | Phase 5 `ConflictExplainer` is narrative-only; operators need bounded, ranked repair proposals without persisting changes |
| Decision | `RankedRepairEngine` emits `RepairRecommendation` rows validated via `ScheduleRebuild`; sort by hard violations, unscheduled count, sessions changed, then quality delta; cap via `RepairSearchBudget`; in-memory simulation disclaimers on every proposal |
| Alternatives | Persist repairs immediately; single “best” opaque suggestion; ML ranking |
| Reason | Explainable, deterministic, viva-friendly; preserves draft/883 baseline until explicit save workflow |
| Consequences | UI simulate/discard only until Phase 7 persistence; search not exhaustive |

## ADR-036 — Substitution simulation vs operational ACTIVE timetable (Phase 6B)

| Field | Value |
|---|---|
| Date | 2026-12-04 |
| Status | Accepted (implementation) |
| Context | V001 `substitutions` exists; demonstration terms may have only DRAFT timetables |
| Decision | `SubstitutionService.TimetableSource` distinguishes `OPERATIONAL_ACTIVE` (writes when ACTIVE exists) vs `SIMULATION_DRAFT`; `isOperationalMode(termId)` gate; impact + `SubstituteCandidateFinder` always in-memory ranking |
| Alternatives | Block all DB writes until activation phase; allow writes against arbitrary drafts |
| Reason | Enables demo and analysis without pretending draft timetables are live operations |
| Consequences | Operators must understand simulation banner/messaging; activation work remains Phase 7 |

## ADR-037 — Quality-aware ordering optional; bounded local search (Phase 6C)

| Field | Value |
|---|---|
| Date | 2026-12-04 |
| Status | Accepted (implementation) |
| Context | Phase 5 greedy/backtracking baselines used first-feasible candidate order; soft quality was post-hoc score only |
| Decision | Add `SchedulingConfiguration.qualityAwareCandidateOrdering` default **false**; `QualityAwareCandidateOrdering` only sorts hard-feasible candidates; `LocalSearchOptimizer` improves complete valid schedules under explicit budgets and never accepts hard regressions |
| Alternatives | Always-on quality ordering (changes Phase 5 metrics); unbounded hill-climbing |
| Reason | Optional enhancement with Phase 5 parity by default; honest bounded improvement |
| Consequences | UI exposes checkbox; optimize path requires complete valid selection |

## ADR-038 — Parallel greedy/backtracking executor (Phase 6C)

| Field | Value |
|---|---|
| Date | 2026-12-04 |
| Status | Accepted (implementation) |
| Context | Sequential compare added wall-clock latency on reference-sized problems |
| Decision | `ParallelAlgorithmComparator` uses fixed pool size 2 on immutable `SchedulingProblem`; shared `CancellationToken`; record per-task and wall times; shutdown after compare |
| Alternatives | `ForkJoinPool.commonPool()`; parallelize local search; more than two algorithms |
| Reason | Isolated mutable state per solver; predictable thread count for desktop JVM |
| Consequences | Service/panel must close comparator; does not imply parallel repair or DB access |
