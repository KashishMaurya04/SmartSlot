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

### Resolutions

1. **DB-DEC-001:** Add `academic_terms`; require `timetables.academic_term_id`.
2. **DB-DEC-002:** Version via multiple timetable rows + DRAFT/ACTIVE/ARCHIVED; no version-link table.
3. **DB-DEC-003:** Day-level `faculty_leaves.leave_date` for MVP.
4. **DB-DEC-004:** Missing availability row = unavailable.
5. **DB-DEC-005:** Expand weekly occurrences in the scheduler; no instance child table.
6. **DB-DEC-006:** Multi-period = one entry row per slot + `session_group_id`.
7. **DB-DEC-007:** Defer `preferences` and `audit_log`.
