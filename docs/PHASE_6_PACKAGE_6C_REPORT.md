# Phase 6 — Package 6C Report (Optimization & Parallel Compare)

**Date:** 2026-12-04
**Baseline HEAD:** `63f2c187990928922b53e8932199032ef9e151b5`

## Delivered

| Component | Role |
|---|---|
| `QualityAwareCandidateOrdering` | Deterministic soft ordering among hard-feasible candidates |
| `SchedulingConfiguration.qualityAwareCandidateOrdering` | **Default `false`** — preserves Phase 5 greedy/BT behaviour |
| `GreedyScheduler` / `BacktrackingScheduler` | Honour flag when selecting among feasible candidates |
| `LocalSearchOptimizer` | Bounded best-improvement post-solve (complete valid schedules only) |
| `ParallelAlgorithmComparator` | Fixed 2-thread pool; concurrent greedy vs backtracking |
| `TimetableSchedulingService.compareParallel` / `optimizeSelected` | Service façade |
| `TimetableGenerationPanel` | Parallel compare checkbox, quality-aware checkbox, **Optimize selected** |
| `MiniSchedulingFixture` | Moved to `src/main` for demo + tests |

## Configuration defaults (evidence)

- Quality-aware: **off** unless UI checkbox or explicit `SchedulingConfiguration` sets it.
- Local search budget defaults: 40 iterations, 400 evaluations, 8s (`LocalSearchOptimizer.OptimizationBudget.defaults()`).
- Parallel comparator: daemon threads `smartslot-parallel-scheduler`; caller must `shutdown()` / try-with-resources.

## Offline tests (Package 6C)

| Class | `@Test` methods |
|---|:---:|
| `LocalSearchOptimizerTest` | 4 |
| `ParallelAlgorithmComparatorTest` | 2 |

## Explicit deferral

- **Simulated annealing** (P2) — not implemented.

## Gate

**IMPLEMENTED** — agent `mvn verify` **245/245** BUILD SUCCESS (2026-12-04). No live parallel IT executed by agent.