# SmartSlot — Development Roadmap

## Overview

Individual MCA project, ~4 weeks. Prioritize P0, then P1, then optional P2.

## Phase Summary

| Phase | Focus | Status |
|---|---|---|
| 0 / 0.1 | Environment, Git isolation, extensions | Completed |
| 1 | Docs, Maven, rules, foundation UI | Completed |
| 2 | Database engineering & JDBC | **Formally closed 2026-12-01** (63/63 live tests; baseline 687) |
| 3 | Auth UI / dashboard / theme | **Formally closed 2026-12-02** (121/121 live tests ×2; baseline 688; shell UI accepted) |
| 4 | Academic management modules | **Formally accepted** — commit `43a9cbc` |
| 5 | Scheduling engine + UI + draft persistence | **Officially closed 2026-12-04** — operator live **257/257** on **883**; commit `63f2c187…` |
| 6 | Conflict repairs, leaves/substitutes, quality-aware/LS/parallel compare | **Formally closed 2026-12-05** — GUI accepted; see `PHASE_6_FINAL_CLOSURE_REPORT.md` |
| 7 | DPAPI startup, launcher, managed live IT / fingerprints | **Formally closed 2026-12-05** — 290+40, `COMPARE_OK` **883** — `PHASE_7_FINAL_LIVE_ACCEPTANCE_REPORT.md` |
| 8 | Release packaging, backup docs, academic/demo pack | **Operator-accepted 2026-12-05** — freeze prepared; pending commit: `PHASE_8_FINAL_CLOSURE_REPORT.md` |
| 8.1 | Reports module, PDF/CSV/print, substitution UI | **Accepted** (folded into Phase 8 closure) |
| 8.2 | Report HC07 correctness, table/summary/PDF polish | **Operator-accepted 2026-12-05** — `PHASE_8_2_FINAL_REPORT_CORRECTNESS_AND_PRESENTATION_REPORT.md` |

## Four-Week Schedule (Indicative)

### Week 1

- Phase 1 complete + Phase 2 DB provisioning
- Start Phase 3 shell UI
- Acceptance: Maven green; DB connected; login screen sketched

### Week 2

- Finish Phase 3–4 master data CRUD
- Seed demo data
- Acceptance: Administrator can manage academic entities

### Week 3

- Phase 5 greedy generation + timetable views
- Begin Phase 6 explanations/repairs/quality
- Acceptance: Generate and display a conflict-aware timetable

### Week 4

- Complete P1 features possible within time
- Phase 7 testing hardening
- Phase 8 report/screenshots/viva prep
- Decision point: start P2 only if P0 stable and tests pass

## Feature Dependencies

```text
Master data → Teaching requirements → Scheduling problem
Scheduling → Conflict explanation → Repair ranking
Scheduling → Quality scoring
Leaves → Substitute finder
Greedy + Backtracking → Parallel comparison
```

## Effort Guidance (Individual)

| Workstream | Relative effort |
|---|---|
| Documentation & architecture | Medium (front-loaded) |
| Database + JDBC | Medium |
| UI shell + CRUD | High |
| Scheduling engine | High |
| Explanation/repair/quality | Medium–High |
| Testing & polish | Medium |

## Risks and Mitigation

| Risk | Mitigation |
|---|---|
| Scope creep into P2 | Gate optional features |
| Shared MySQL with UNRELATED_COHOSTED_APP | Dedicated DB/user only |
| Solver timeouts / partial schedules | UX messaging + structured results |
| UI blocking on long solves | Background workers + cancel |
| Time overrun | Cut P1 comparison/CSV before cutting P0 |

## MVP Completion Target

End of Week 3: authenticated admin, master data, greedy timetable, basic conflict messages, quality score, persisted timetable view.

## Optional Feature Decision Points

- After Phase 5 demo: choose backtracking vs polish.
- After Phase 6 core: CSV/print if time remains.
- Final 3 days: freeze features; test and document only.

## First demonstration (2026-12-07)

Feature freeze for demo: use committed Phase 5 + uncommitted Phase 6/startup as accepted. Prefer draft/demo modes. Checklist: `docs/FIRST_DEMONSTRATION_READINESS_CHECKLIST.md`. Do not start Phase 8 or optional P2 until after demo and live IT.
