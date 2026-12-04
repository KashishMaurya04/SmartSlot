# Phase 8 Handover — Proposed Execution Plan Only

**Status:** Plan only — **not started**.
**Prerequisite:** Phase 6/7 formally closed; demonstration 2026-12-07.

Do not implement these items until the operator explicitly authorizes Phase 8.

---

## Proposed Phase 8 scope

### 1. Demonstration-ready application packaging
- Document preferred launch path (`Start-SmartSlot.ps1`)
- Optional: evaluate fat/shaded JAR (deferred historically) — only if time and approved
- Verify thin JAR + Maven classpath story remains accurate

### 2. Secure database backup and recovery documentation
- mysqldump procedure for `smartslot_db` only
- Restore drill notes (operator-controlled; no UNRELATED_COHOSTED_APP)
- Emphasize DPAPI local store is per-Windows-user and not a backup of academic data

### 3. Installation and startup guide
- Consolidate `SMARTSLOT_STARTUP_AND_CONFIGURATION_GUIDE.md` into examiner-facing install steps
- Java 21, Maven, MySQL prerequisites
- One-time Database settings + subsequent launches

### 4. Project architecture
- Refresh `ARCHITECTURE.md` for Phase 6 layers (repair, leave/substitute, startup resolver)
- Layer diagram: UI → Controllers → Services → DAO / Scheduler

### 5. Database ER diagram
- Document approved 16-table schema from V001
- No schema changes in Phase 8 unless separately authorized

### 6. Scheduling algorithm explanations
- Greedy, bounded backtracking, quality model, ranked repairs, substitute ranking
- Honest limits: not ML; not proven optimal; what-if repairs; demo fixtures

### 7. Demonstration script
- Align with `FIRST_DEMONSTRATION_READINESS_CHECKLIST.md` (12-step sequence)
- Examiner talking points and honesty constraints

### 8. Viva preparation
- Likely questions: constraints, hard vs soft, fingerprints, DPAPI, UNRELATED_COHOSTED_APP isolation
- Point to design docs and accepted evidence (290+40, 883 COMPARE_OK)

### 9. Final rehearsal
- Full dry-run on demonstration machine
- Confirm expired-term purpose messaging for 7 December

### 10. Known limitations and future enhancements
- Activation, persistent repair apply, operational substitute persistence Failsafe gap
- Simulated annealing, Reports PDF, undo/redo, exam seating (deferred P2)

---

## Out of scope until separately approved

- Remote push / public release packaging beyond local demo needs
- Schema migrations
- UNRELATED_COHOSTED_APP or shared MySQL privilege changes
