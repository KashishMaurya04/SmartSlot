# Scheduling Optimization Design (Package 6C)

## Two complementary mechanisms

| Mechanism | When | Effect |
|---|---|---|
| **Quality-aware candidate ordering** | During greedy / backtracking construction | Chooses among hard-feasible candidates using soft distribution heuristics |
| **Local search optimizer** | After a **complete valid** schedule exists | Bounded best-improvement moves preserving hard validity |

## Quality-aware ordering

- Class: `QualityAwareCandidateOrdering`
- Flag: `SchedulingConfiguration.qualityAwareCandidateOrdering()` — **default `false`** for Phase 5 parity.
- Sort keys (simplified): weekday spread bonus, subject concentration penalty, stable faculty/room/slot/session keys.
- **Never** bypasses `HardConstraintEngine` — ordering only.

## Local search

- Class: `LocalSearchOptimizer`
- Entry: `TimetableSchedulingService.optimizeSelected` + UI **Optimize selected** on a chosen algorithm result.
- Budget defaults: 40 iterations, 400 evaluations, 8s.
- Termination reasons recorded in `OptimizationReport` (timeout, iteration cap, no improving move, invalid baseline).
- Rejects moves that introduce hard violations or reduce required coverage.

## Honesty constraints

- Improvements are **heuristic** — not global optima.
- Report `qualityBefore` / `qualityAfter` / `qualityDelta` from `QualityScorer` on validated schedules.
- `bestSoFarAfterLimit` flag documents partial progress under budget.

## Deferred

- Simulated annealing (P2)
- Cross-run adaptive weight tuning

## Related

- `docs/QUALITY_SCORING_MODEL.md` (Phase 6 delta)
- `docs/PARALLEL_SCHEDULING_DESIGN.md`
- **ADR-037** optional ordering flag; local search bounded best-improvement