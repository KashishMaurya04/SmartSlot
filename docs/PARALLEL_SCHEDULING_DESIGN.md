# Parallel Scheduling Design (Package 6C)

## Goal

Run **Greedy** and **Backtracking** concurrently on equivalent immutable `SchedulingProblem` snapshots so wall-clock compare time approaches `max(greedy, backtracking)` instead of sequential sum — without sharing mutable solver state.

## Implementation

`ParallelAlgorithmComparator`:

```mermaid
sequenceDiagram
  participant UI as TimetableGenerationPanel
  participant SVC as TimetableSchedulingService
  participant P as ParallelAlgorithmComparator
  participant G as GreedyScheduler
  participant B as BacktrackingScheduler
  UI->>SVC: compareParallel(prepared, config)
  SVC->>P: compare(problem, config)
  par threads
    P->>G: solve
    P->>B: solve
  end
  P-->>SVC: ParallelComparison
  SVC-->>UI: ComparisonResult
```

- Fixed thread pool size **2**, daemon threads named `smartslot-parallel-scheduler-*`.
- Shared `CancellationToken` from `SchedulingConfiguration` — cooperative cancel propagates to both tasks.
- `ParallelComparison` records per-task ms, wall ms, and failure messages if a task throws.

## UI integration

- Checkbox **Run algorithms in parallel** on `TimetableGenerationPanel`.
- When enabled, `compareParallel` replaces sequential compare path.
- Quality-aware flag forwarded identically to both configurations.

## Lifecycle

- `TimetableSchedulingService` should construct/shutdown comparator per compare session (see service implementation).
- Implement `AutoCloseable` — `shutdown()` after use to avoid thread leaks in long GUI sessions.

## Limits

- Does not parallelize local search or repair engine.
- Does not prove which algorithm is universally better — presents side-by-side metrics only.

## ADR

**ADR-038** — fixed 2-thread executor (`DECISION_LOG.md`).