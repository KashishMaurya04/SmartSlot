# SmartSlot — Viva Questions and Answers

At least **40** professor-level prompts with concise answers and optional technical depth. Do not invent institutional policy answers.

---

### 1. What is SmartSlot in one sentence?
**Easy:** A desktop app that builds academic timetables and explains conflicts.
**Technical:** Layered Java 21 Swing monolith with an independent CSP/heuristic scheduler over MySQL.

### 2. Why Java 21?
LTS language with records/pattern-friendly modern APIs; fits MCA desktop scope; strong JDBC/Swing ecosystem.

### 3. Why Swing + FlatLaf instead of a web app?
Single-user academic desktop demo, no server farm; FlatLaf modernizes Swing look without abandoning course-aligned UI toolkit.

### 4. Explain MVC as used here.
Views (`ui`) render; controllers coordinate; services hold rules; DAOs persist; scheduler is a separate engine. UI does not run SQL.

### 5. What is a DAO?
Data Access Object — isolates JDBC SQL behind interfaces so services stay persistence-agnostic.

### 6. How do you connect to MySQL?
`MysqlDataSource` via factory; connections from a provider per operation; prepared statements; try-with-resources.

### 7. What is JDBC?
Java Database Connectivity — standard API for SQL against relational databases.

### 8. Why prepared statements?
Prevent SQL injection and allow safer parameterized queries.

### 9. How many tables? Name themes.
**16** approved tables: users, terms, departments, batches, faculty, subjects, qualifications, rooms, slots, availability, requirements, timetables, entries, leaves, substitutions, solver_runs.

### 10. What is a primary key?
Uniquely identifies a row (e.g., `faculty_id`).

### 11. What is a foreign key?
Enforces referential integrity to a parent key (e.g., entries → timetables).

### 12. Give a cardinality example.
One timetable has many timetable_entries (1:N).

### 13. What normalization level did you target?
Relational design documented toward 3NF-style separation of entities and junction tables (e.g., `faculty_subjects`); see `DATABASE_NORMALIZATION.md`.

### 14. What unique constraints matter for scheduling?
Examples include preventing duplicate identity codes and overlapping assignment uniqueness rules as defined in V001 / constraint matrix — cite DDL rather than inventing.

### 15. Explain ACID briefly.
Atomicity, Consistency, Isolation, Durability — multi-step draft saves commit or roll back together.

### 16. What isolation do you assume?
InnoDB transactional defaults; application avoids long-held shared connections; ITs use rollback.

### 17. Hard vs soft constraints?
Hard must hold (no double-booking). Soft preferences affect quality score only.

### 18. Give three hard constraints.
Faculty busy, batch busy, room busy (also availability, qualification, capacity/type, consecutive slots).

### 19. How does greedy scheduling work?
Schedule difficult sessions first; pick best hard-feasible local candidate by soft score.

### 20. How does backtracking differ?
Explores candidate alternatives with undo when stuck, within time/node budgets.

### 21. Time complexity of backtracking?
Worst-case exponential in sessions; practical runs are budget-bounded anytime search.

### 22. Why not claim optimality?
Heuristics and bounds; no full proof unless search exhausts — SmartSlot reports status honestly.

### 23. What is quality scoring?
Maps soft metrics to 0–100 with explainable factors — not a mathematical optimum certificate.

### 24. What is explainability here?
Human-readable conflict reasons, repair labels, substitute ranking factors and rejection reasons — not an LLM narrative.

### 25. How are repairs ranked?
Bounded neighborhood of moves scored by estimated improvement / feasibility (`REPAIR_RANKING_MODEL.md`).

### 26. What is what-if simulation?
Apply repair in memory, re-validate, show deltas, discard without persisting activation.

### 27. How do substitutes get ranked?
Deterministic eligibility filters then factor-based ordering; ineligible candidates keep rejection reasons.

### 28. Why demonstration fixtures?
Live leave×draft intersections may be empty; fixtures guarantee examiner-visible positive/negative paths without DB writes.

### 29. How are passwords stored?
PBKDF2-HMAC-SHA256 with unique salt and adequate iterations; constant-time verify; never plain/MD5.

### 30. What is Windows DPAPI’s role?
Protects locally saved DB password for the Windows user; not a substitute for hashing login passwords.

### 31. Config precedence?
Complete `SMARTSLOT_DB_*` env overrides; else DPAPI local store; incomplete env does not silent-fallback.

### 32. Why not put passwords in the JAR?
Distribution would leak secrets across machines/users; each operator configures locally.

### 33. How do you test?
JUnit 5 unit tests; Failsafe live ITs under `-Pdb-it`; GUI operator acceptance; fingerprint audits.

### 34. What were accepted test counts?
Offline **290**; live managed **40**; combined **330** (Phase 7 acceptance).

### 35. What is COMPARE_OK?
Managed audit confirmation that counts and covered fingerprints match the accepted demonstration baseline.

### 36. Why UNRELATED_COHOSTED_APP isolation?
Shared MySQL host risk; SmartSlot may only use `smartslot_db` / `smartslot_app` — never touch UNRELATED_COHOSTED_APP.

### 37. What is timetable versioning?
Timetables can reference parent versions via schema fields; activation/lineage workflows are largely deferred for demo.

### 38. What is a solver_run?
Persisted metadata linking algorithm, status, metrics to a produced timetable draft.

### 39. Session grouping?
Multi-period sessions occupy consecutive slots under one logical group/assignment as modeled in entries.

### 40. Known integrity limitations?
Some cycle checks (e.g., timetable parent cycles) enforced in Java where DDL CHECK is limited — see ADR notes / design docs.

### 41. Why shaded JAR?
Bundles runtime deps so `java -jar` works without Maven classpath for demonstration.

### 42. Difference between thin and shaded JAR?
Thin = classes only; shaded (`-all`) = classes + dependencies.

### 43. What happens on expired academic term?
Generation restricted to supported demonstration/planning purposes; dates are not silently rewritten.

### 44. Can you prove infeasibility?
Only if search exhausts under complete semantics; timeouts are not proofs.

### 45. Future enhancements?
Activation, persistent repairs, Simulated Annealing, PDF reports, undo/redo, extra roles, exam seating — separately approved.

### 46. What is EDT?
Swing Event Dispatch Thread — UI updates must occur there; heavy work off-EDT.

### 47. How do transactions protect drafts?
Insert timetable + entries + solver_run atomically or roll back.

### 48. Indexing strategy?
FKs and lookup columns indexed per V001 to support joins and conflict queries — cite DDL.

### 49. Security testing stance?
No secrets in Git; distribution scanned; hashes never logged; user messages avoid stack traces.

### 50. Biggest honest limitation for viva?
Draft/what-if centric demo: not a full operational activation + persistent repair production suite.

### 51. How does the Reports module work?
Read-only service builds tabular documents from saved timetables and master data; Swing previews them; CSV/PDF/print share the same payload. No academic writes.

### 52. Room utilization formula?
Occupied teaching periods ÷ eligible teaching slots (active `is_teaching_slot`) × 100 — slot usage, not student occupancy.

### 53. Why Apache PDFBox?
Maintained Java PDF library, Apache-2.0 license, Maven-friendly, suitable for table reports without a paid SDK.
