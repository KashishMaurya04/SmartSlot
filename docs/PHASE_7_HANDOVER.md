# Phase 7 Handover

**From:** Phase 6 final closure + Phase 7 offline QA (2026-12-05)
**HEAD (expected):** `63f2c187990928922b53e8932199032ef9e151b5` + Phase 6 dirty tree until commit authorized
**Offline QA:** `docs/PHASE_7_QUALITY_ASSURANCE_REPORT.md` · first demo `docs/FIRST_DEMONSTRATION_READINESS_CHECKLIST.md`

## Phase 6 exit criteria

1. ~~`mvn clean verify` green~~ — **290/290** (2026-12-05 offline QA).
2. ~~Operator managed IT on **883** with `COMPARE_OK`~~ — **complete 2026-12-05** (`PHASE_7_FINAL_LIVE_ACCEPTANCE_REPORT.md`).
3. ~~GUI acceptance~~ — operator accepted startup + substitute demos + repair what-if (2026-12-05).
4. Local commit when operator authorizes (no push unless requested).
## Delivered in Phase 6 (do not regress)

| Package | Capability |
|---|---|
| 6A | Diagnosis, ranked repair simulation, Conflict UI |
| 6B | Leaves, impact, substitute finder, substitution service + UI |
| 6C | Quality-aware flag (default off), local search, parallel compare |

## Recommended Phase 7 scope (prioritized)

1. **Hardening & IT** — extend Failsafe only where Phase 6 DB paths need coverage; keep managed mode fail-closed.
2. **Timetable activation policy** — ACTIVE transition, archive rules, ADR-025 parent-graph safeguards.
3. **Persistent repair application** — optional draft mutation workflow with fingerprint staleness checks.
4. **Reports module** — CSV polish (existing) + printable views / PDF if time permits.
5. **Undo/redo & solver history UI** (P2).
6. **Simulated annealing** (P2) — only if P0 stable.
7. **Exam seating** (P2) — optional.

## Integration anchors

- `TimetableSchedulingService.saveDraft` — still null-parent draft policy until activation work
- `ScheduleContentFingerprint` — reuse for repair/activation writes
- `DatasetModeContext` / `ManagedDatasetAudit` — any new IT must respect **688** vs **883** modes
- `SubstitutionService.isOperationalMode` — extend carefully when activation lands

## Do not

- Add schema tables without approval
- Touch UNRELATED_COHOSTED_APP or use `root` in runtime code
- Claim solver optimality without evidence
- Delete drafts 184/185/212 or solvers 109/110/155 without authorization

## Documentation index

- Master: `docs/PHASE_6_IMPLEMENTATION_REPORT.md`
- Demo: `docs/PHASE_6_DEMONSTRATION_GUIDE.md`
- Next status: `docs/PROJECT_STATUS.md`