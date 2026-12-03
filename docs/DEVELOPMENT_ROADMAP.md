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
| 4 | Academic management modules | **Formally accepted 2026-12-03** (170/170 ×2; smoke 688; GUI checklist); Git commit pending authorization |
| 5 | Greedy scheduling + persistence + views | Pending — handover ready (`PHASE_5_HANDOVER.md`); do not start until authorized |
| 6 | Advanced intelligence (backtracking, explain, repair, quality, substitutes) | Pending |
| 7 | Testing & optimization | Pending |
| 8 | Academic submission pack | Pending |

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
