# Scheduling Constraint Catalog (Phase 5)

## Hard constraints

| ID | Name | Rule |
|---|---|---|
| HC-01 | Faculty collision | Faculty not double-booked in a slot |
| HC-02 | Batch collision | Batch not double-booked in a slot |
| HC-03 | Room collision | Room not double-booked in a slot |
| HC-04 | Faculty qualification | Faculty qualified for subject |
| HC-05 | Faculty availability | Available for every occupied period; **missing = unavailable** |
| HC-06 | Room capacity | Capacity ≥ batch strength |
| HC-07 | Room compatibility | Room type matches requirement |
| HC-08 | Session continuity | Same day, consecutive periods, adjacent clock times, same resources |
| HC-09 | Lunch-break protection | No multi-period session across non-adjacent clock gaps |
| HC-10 | Faculty workload | Respect `max_weekly_periods` when non-null; null = unlimited |
| HC-11 | Teaching demand | Complete solutions schedule each occurrence once at correct length |
| HC-12 | Academic term integrity | Assignments belong to selected term |
| HC-13 | Assigned faculty | Mandatory faculty cannot be replaced |
| HC-14 | Active resources | Inactive resources excluded |
| HC-15 | Teaching slot validity | Only active teaching slots |
| HC-16 | Assignment integrity | Valid references, no duplicate slots / malformed groups |

Hard violations **cannot** be offset by soft quality.

## Phase 6 usage (2026-12-04)

- **Ranked repairs** and **local search** never relax HC-01–HC-16; proposals that increase violations or unscheduled count are deprioritized or rejected.
- **Substitute finder** enforces qualification (HC-04), availability (HC-05), collisions (HC-01–03), workload (HC-10), and approved-leave exclusions outside the hard engine but with equivalent intent.
- **Timeout/cancel** outcomes remain SEARCH_LIMIT diagnoses — not proof of infeasibility unless `PROVEN_INFEASIBLE`.

## Soft constraints (quality components)

See `QUALITY_SCORING_MODEL.md`.
