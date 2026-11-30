# Stage 2E + Stage 2F — Implementation Report

**Project:** SmartSlot — Explainable Academic Scheduling Engine
**Date:** 2026-11-30
**Scope:** Java JDBC persistence foundation + DAO implementation
**Status:** Completed; stopped before Stage 2G

---

## 1. Executive summary

Stages 2E and 2F are **completed**. SmartSlot now has a secure, testable JDBC foundation (config, DataSource, transactions, exceptions, health check) and JDBC DAOs for all 16 approved tables, plus a scheduling input snapshot loader. Offline `mvn clean verify` reports **22 tests, 0 failures, 0 errors, 0 skipped**. Live read-only JDBC smoke is **PENDING** because `SMARTSLOT_DB_PASSWORD` was not present in the agent environment. No schema, seed, privilege, UNRELATED_COHOSTED_APP, or Git commit/push actions were performed.

---

## 2. Initial preflight results

| Check | Result |
|---|---|
| Project root | `<SmartSlot-repo-root>` |
| Stack | Java 21, Maven, MySQL Connector/J 26.10.0, JUnit 5, SLF4J, FlatLaf |
| Pre-implementation Maven | Green (existing suite) |
| Database baseline | Unchanged 16 tables / 687 seed records (Stage 2D) |
| Forbidden frameworks | Not introduced (no Spring/Hibernate/H2 pool) |

---

## 3. JDBC architecture

```text
AppConfig → JdbcDataSourceFactory (MysqlDataSource, no pool)
         → DataSourceConnectionProvider
         → TransactionManager / DatabaseHealthCheck
         → Connection-first DAO implementations
         → SchedulingSnapshotRepository
```

`PersistenceFactory` wires these components for future services. Scheduler packages remain free of JDBC.

---

## 4. Configuration implementation

- Env vars: `SMARTSLOT_DB_URL`, `SMARTSLOT_DB_USER`, `SMARTSLOT_DB_PASSWORD`
- Startup still safe without password
- `requireCompleteDatabaseConfig()` enforces password presence, `smartslot_db` target, and rejects `useSSL=false` / `allowPublicKeyRetrieval=true`
- `toString()` exposes only `databasePasswordConfigured=true/false`
- `.env.example` remains placeholder-only; Java does not auto-load `.env`

---

## 5. Connection management

- Non-pooled `MysqlDataSource` with connect (5s) and socket (30s) timeouts
- No globally shared mutable `Connection`
- try-with-resources via callers / `JdbcSupport.withConnection`
- Failures wrapped as `DatabaseConnectionException`

---

## 6. Transaction management

- `TransactionManager` owns begin/commit/rollback/close
- DAOs accept `Connection` and must not commit/close it
- Rollback failures are attached as suppressed `TransactionException`
- Nested transactions: not supported
- MySQL DDL: not claimed to be transactionally reversible

---

## 7. Exception hierarchy

| Type | Use |
|---|---|
| `PersistenceException` | Base |
| `ConfigurationException` | Missing/invalid config |
| `DatabaseConnectionException` | Acquire/health failures |
| `DataAccessException` | SQL execution failures |
| `DataIntegrityException` | SQLState `23*` |
| `TransactionException` | Rollback/close failures |

Causes and SQLState preserved where available; no credential leakage by design.

---

## 8. Domain models implemented

All 16 tables mapped. Application user type is `UserAccount` (table `users`) to avoid `java.lang.User` confusion. Enums cover term/room/subject/leave/timetable/substitution/solver/user statuses. Generated column `timetables.active_term_key` is read-only mapped. Password hashes omitted from `UserAccount.toString()`.

---

## 9. DAO implementation coverage matrix

| Module | Status | Notes |
|---|---|---|
| AcademicTermDao | Complete | find/list/active/create/update |
| DepartmentDao | Complete | id/code/list/active/create/update |
| BatchDao | Complete | id/list/by dept/active/create/update |
| FacultyDao | Complete | id/code/list/by dept/active/create/update |
| SubjectDao | Complete | id/list/by dept/active/create/update |
| RoomDao | Complete | id/code/list/type/capacity/create/update |
| TimeSlotDao | Complete | id/ordered/weekday/active teaching |
| FacultySubjectDao | Complete | by subject/faculty/all + manage mappings |
| FacultyAvailabilityDao | Complete | by term/faculty; available/unavailable; insert/update flag |
| TeachingRequirementDao | Complete | by term/batch/faculty/active; create/update |
| FacultyLeaveDao | Complete | by faculty/approved overlap/all; create/update |
| UserDao | Complete | by id/username; persist already-hashed passwords |
| TimetableDao | Complete (foundation) | by term/active; insert/update draft metadata |
| TimetableEntryDao | Complete (foundation) | by timetable/faculty/room/batch; insert/insertAll |
| SubstitutionDao | Complete (foundation) | date/timetable filters; insert/update |
| SolverRunDao | Complete (foundation) | by term; insert/update metadata |
| SchedulingSnapshotRepository | Complete | transactional multi-query load |

Unrestricted destructive deletes: **not implemented** (intentional).

---

## 10. Scheduling input retrieval foundation

`SchedulingSnapshot` + `JdbcSchedulingSnapshotRepository.loadForTerm(connection, termId)` loads term, active batches/subjects/faculty, filtered qualifications, active rooms, ordered teaching slots, availability, and active teaching requirements under one connection. Missing availability rows remain absent → consumers must treat missing as unavailable.

---

## 11. Files created and modified

**Created (representative):**
- `com.smartslot.db.*` — DataSource, provider, transactions, health, factory
- `com.smartslot.exception.*` — persistence hierarchy
- `com.smartslot.model.*` + enums — 16 entities
- `com.smartslot.dao.*` + `dao.jdbc.*` + `dao.support.*`
- `com.smartslot.dto.SchedulingSnapshot`
- `com.smartslot.tools.ReadOnlyJdbcSmokeProbe`
- Unit tests under `src/test/java/com/smartslot/{config,db,dao,model}`

**Modified:** `AppConfig.java`, README, CHANGELOG, PROJECT_STATUS, ARCHITECTURE, DECISION_LOG (ADR-021/022), DEVELOPMENT_ROADMAP, TESTING_STRATEGY, SECURITY_GUIDELINES

---

## 12. Unit-test results

```text
mvn clean verify
Tests run: 22, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Coverage includes config validation, password-safe diagnostics, transaction commit/rollback/close, SQLState mapping, connection failure wrapping, enum mapping, hash omission, and snapshot immutability. This does **not** prove live MySQL integration correctness.

---

## 13. Actual read-only JDBC smoke-test results

| Item | Result |
|---|---|
| Status | **PENDING** |
| Reason | `SMARTSLOT_DB_PASSWORD` not set in agent shell (`PASSWORD_SET=no`) |
| Probe | `com.smartslot.tools.ReadOnlyJdbcSmokeProbe` ready for operator use |
| Writes | None performed |
| Launch fix | `exec.mainClass` Maven property (default `SmartSlotApplication`); override selects the probe |

PowerShell smoke command:

```powershell
mvn -q exec:java "-Dexec.mainClass=com.smartslot.tools.ReadOnlyJdbcSmokeProbe"
```

Expected counts when run successfully: 2 terms, 3 departments, 5 batches, 15 faculty, 17 subjects, 47 qualifications, 8 rooms, 35 slots, 525 availability, 25 requirements, 5 leaves.

---

## 14. Database security verification

- Runtime account remains `smartslot_app` (health check requires `smartslot_app@…`)
- No admin account usage in code
- No hardcoded passwords
- No live INSERT/UPDATE/DELETE during this stage
- No schema/seed/privilege/MySQL restart/UNRELATED_COHOSTED_APP changes

---

## 15. Git verification

| Check | Result |
|---|---|
| `git rev-parse --show-toplevel` | `<SmartSlot-repo-root>` |
| `git diff --check` | Clean |
| Commit/push | **Not performed** (as required) |
| Working tree | Many uncommitted Stage 2C–2F artifacts |

---

## 16. Known limitations

- Live DAO behavior against MySQL not exercised in this stage
- Some DAO sources are compact; formatting polish deferred
- Timetable activation business rules and conflict resolution not implemented
- Auth UI / default admin insertion not implemented
- Thin JAR still requires `mvn exec:java` for launch

---

## 17. Deferred implementation items

| Item | Target |
|---|---|
| Live integration / constraint behavioral tests | Stage 2G |
| Authentication UI and session | Phase 3 |
| Master-data Swing CRUD services | Phase 4 |
| Greedy/backtracking scheduling algorithms | Phase 5+ |
| Cascading deletes / destructive maintenance ops | Not planned for MVP without approval |
| Connection pooling library | Not required for desktop MVP |

---

## 18. Stage 2G readiness assessment

**Ready to authorize Stage 2G** for read-focused and carefully controlled write integration tests against `smartslot_db` using `smartslot_app`, after operator configures `SMARTSLOT_DB_*` privately.

**Not started:** Stage 2G, Phase 3, scheduling algorithms.

---

## Work status legend

| Area | State |
|---|---|
| Stage 2E | Completed |
| Stage 2F | Completed |
| Offline unit verify | Completed |
| Live JDBC smoke | Pending |
| Stage 2G | Blocked pending separate authorization |
