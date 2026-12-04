# Algorithm Comparison Report (Phase 5)

## Fairness rules

Both solvers receive the same immutable `SchedulingProblem`, same hard constraints, same quality weights, independent mutable occupancy state. Phase 5 comparison is **sequential**. Parallel execution deferred to Phase 6.

Default budgets: greedy 10s, backtracking 30s (configurable).

## Offline mini-fixture evidence (2026-12-03)

Captured via `OfflineSolverMetricsProbe` (not the live 63-period reference — that requires `db-it`).

| Fixture | Algorithm | Status | Sessions | Periods | Unsched | Hard | Quality | ms | Cand | Nodes | BT |
|---|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| feasible | Greedy | COMPLETE | 2/2 | 2/2 | 0 | 0 | 97.0 | 48 | 7 | 0 | 0 |
| feasible | Backtracking | COMPLETE | 2/2 | 2/2 | 0 | 0 | 97.0 | 21 | 7 | 3 | 2 |
| no-faculty | Greedy | PARTIAL | 0/2 | 0/2 | 2 | 0 | 100.0* | 2 | 0 | 0 | 0 |
| no-faculty | Backtracking | PROVEN_INFEASIBLE | 0/2 | 0/2 | 2 | 0 | 100.0* | 0 | 0 | 1 | 0 |
| greedy-trap | Greedy | COMPLETE | 2/2 | 2/2 | 0 | 0 | 97.0 | 0 | 7 | 0 | 0 |
| greedy-trap | Backtracking | COMPLETE | 2/2 | 2/2 | 0 | 0 | 97.0 | 0 | 7 | 3 | 2 |

\*Provisional quality on empty/partial schedules — not equivalent to a complete timetable score.

## Offline reference-equivalent dataset (63 periods) — not live MySQL

Faithful in-memory rebuild of Stage 2D seed definitions (`ReferenceSchedulingFixture`). Witness CSV validated independently as a positive fixture only.

| Algorithm | Status | Sessions | Periods | Hard | Quality | ms | Cand | Nodes | BT |
|---|---|---:|---:|---:|---|---:|---:|---:|---:|
| Greedy | COMPLETE | 58/58 | 63/63 | 0 | 68.0 final | 472 | 7753 | 0 | 0 |
| Backtracking | COMPLETE | 58/58 | 63/63 | 0 | 71.1 final | 953 | 7652 | 59 | 58 |

Live `smartslot_db` solve metrics remain **pending** `mvn -Pdb-it` when credentials are available.

## Interpretation notes

- Do not assume backtracking always scores higher or greedy always faster.
- A single run is not statistically significant.
- Proven infeasibility is reported only after exhaustive finite search without timeout/cancel.
