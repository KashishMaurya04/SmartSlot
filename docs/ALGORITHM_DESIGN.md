# SmartSlot — Algorithm Design

Phase 5 implementation detail: `docs/SCHEDULING_ENGINE_DESIGN.md`, constraint IDs in `docs/SCHEDULING_CONSTRAINT_CATALOG.md`, scoring in `docs/QUALITY_SCORING_MODEL.md`. Production solvers: `GreedyScheduler`, `BacktrackingScheduler` under `com.smartslot.scheduler.algorithm`.

## Problem Definition

Assign each teaching requirement occurrence to a feasible combination of **faculty**, **room**, and **time slot sequence** within a weekly timetable such that all **hard constraints** hold and **soft constraints** are optimized as secondary objectives.

SmartSlot is a constraint satisfaction / heuristic optimization system — **not** a trained ML or LLM system.

## Inputs

- Departments, batches, faculty, subjects, rooms, time slots
- Faculty qualifications and availability
- Teaching requirements (duration, weekly count, room type)
- Optional leaves and preferences
- Solver limits: timeout, node budget, random seed (if used)

## Outputs

- Assignments (possibly partial)
- Feasibility flag
- Completeness percentage
- Conflicts / unscheduled requirement explanations
- Soft quality score (0–100)
- Solver status: COMPLETE, PARTIAL, TIMEOUT, CANCELLED, PROVEN_INFEASIBLE (only if search exhausts), SEARCH_LIMIT

## CSP Formulation

**Decision variables:** for each required session instance \(r_i\), choose assignment \(a_i = (f, room, s, groupId)\) where \(s\) is starting slot (and implied consecutive slots for duration).

**Domain:** candidate assignments that pass local feasibility filters.

**Hard constraints (must):**

| ID | Constraint |
|---|---|
| HC-FAC-BUSY | Faculty not double-booked in a timetable slot |
| HC-BAT-BUSY | Batch not double-booked |
| HC-ROM-BUSY | Room not double-booked |
| HC-FAC-AVAIL | Faculty available for all occupied slots |
| HC-FAC-QUAL | Faculty qualified for subject |
| HC-ROM-CAP | Room capacity ≥ batch size |
| HC-ROM-TYPE | Room type compatible |
| HC-LAB-CONSEC | Duration occupies consecutive legal slots |
| HC-NO-CROSS | Session does not cross day boundary or prohibited breaks |
| HC-LOAD | Faculty weekly load ≤ max when configured mandatory |

**Soft constraints (prefer):**

| ID | Preference |
|---|---|
| SC-STUDENT-GAP | Minimize student gaps |
| SC-FAC-GAP | Minimize faculty gaps |
| SC-LOAD-BAL | Balance faculty workload |
| SC-PREF-SLOT | Prefer preferred teaching times |
| SC-ROOM-UTIL | Improve room utilization |
| SC-SPREAD | Spread subjects across week |
| SC-COMPLETION | Maximize scheduled requirements |

## Greedy Algorithm (P0)

**Idea:** Schedule hardest requirements first; pick locally best feasible assignment.

### Difficulty priority (higher first)

1. Longer duration (labs)
2. Fewer qualified faculty
3. Fewer compatible rooms
4. Fewer availability intersections
5. Fewer remaining candidate assignments

### Candidate score (illustrative, centralized weights later)

```text
score = w1*preference + w2*(-newStudentGaps) + w3*(-newFacultyGaps)
      + w4*utilizationBonus + w5*(-workloadImbalance)
```

Only candidates passing all hard constraints are considered.

### Pseudocode

```text
function GREEDY(problem):
  reqs ← sortByDifficulty(problem.requirements)
  state ← emptyTimetable()
  unscheduled ← []
  for r in reqs:
    candidates ← generateFeasible(r, state)
    if candidates empty:
      unscheduled.add(explainNoCandidate(r, state))
      continue
    best ← argmax score(c) for c in candidates
    state.assign(best)
  return ScheduleResult(state, unscheduled, metrics)
```

**Limitation:** Greedy does **not** guarantee optimality or completeness.

## Bounded Backtracking (P1)

- Variable order: MRV (fewest remaining candidates)
- Value order: best soft score first
- Forward checking: prune domains after assignment where practical
- Limits: max nodes, wall-clock timeout, cancel flag
- Track best partial by (feasibility of assigned set, completeness, soft score)

### Outcome honesty

| Termination | Claim allowed |
|---|---|
| All requirements assigned, hard OK | Complete feasible solution |
| Stopped with some assigned | Partial feasible solution |
| Domains exhausted with no limits hit | Proven infeasible |
| Timeout / node cap | Search limit / timeout — **not** proven infeasible |
| Cancel requested | Cancelled |

## Conflict Explanation

For each failure, emit structured `Conflict`:

- id, constraintId, category, severity
- requirementId, faculty/room/batch ids if known
- candidate slot
- human message derived from failed predicate
- evidence (e.g., “Faculty F1 already assigned Batch B2 in Mon-P3”)
- suggested repair actions (hints only)

Explanations must come from actual evaluator results.

## Repair Recommendations

1. Enumerate alternative (faculty, room, slot-sequence) nearby or globally within bounds
2. Validate hard constraints against current timetable (excluding the repaired session)
3. Score quality delta and disruption (moved neighbors count)
4. Rank and explain top-K
5. Never label hard-invalid options as valid

## Quality Scoring (0–100 soft)

Feasibility is separate boolean. Soft score components (default weights — configurable):

| Component | Weight | Normalization idea |
|---|---|---|
| Completion | 0.30 | scheduled/required |
| Workload balance | 0.15 | 1 − normalized variance |
| Student gaps | 0.15 | inverse of gap count |
| Faculty gaps | 0.10 | inverse of gap count |
| Room utilization | 0.10 | used/available reasonable band |
| Preference satisfaction | 0.20 | matched prefs / total prefs |

Edge cases: empty timetable → completion 0; no prefs defined → redistribute preference weight to completion/balance.

Invalid (hard-violating) timetables are rejected before soft ranking in acceptance flows.

## Substitute Faculty Ranking (Phase 6B — implemented)

`SubstituteCandidateFinder` hard-filters then ranks eligible faculty: same department preference, lower projected weekly load, higher remaining capacity, fewer subs on date, faculty code tie-break. See `docs/SUBSTITUTE_RANKING_MODEL.md`.

## Ranked repair (Phase 6A — implemented)

`RankedRepairEngine` bounded search over `RepairType` operations; lexicographic ranking documented in `docs/REPAIR_RANKING_MODEL.md`.

## Quality-aware construction & local search (Phase 6C — implemented)

Optional `qualityAwareCandidateOrdering` (default false). Post-solve `LocalSearchOptimizer` on complete valid schedules only. See `docs/SCHEDULING_OPTIMIZATION_DESIGN.md`.

## Parallel Execution (Phase 6C — implemented)

`ParallelAlgorithmComparator`: fixed 2-thread pool, greedy vs backtracking on immutable snapshots; side-by-side metrics (not merged ranking). See `docs/PARALLEL_SCHEDULING_DESIGN.md`.

## Complexity Notes

- Candidate generation roughly O(R × F × Rooms × Slots) filtered heavily in practice
- Greedy ~ O(R × C_avg × cost(score))
- Backtracking exponential worst case → bounds mandatory

## Example Scenario

3 batches, 5 faculty, 8 rooms, 5×6 slots, mix of lectures (1 period) and labs (2 consecutive). Greedy may leave a lab unscheduled if early choices block consecutive pairs; explanation cites HC-LAB-CONSEC / occupancy; repairs propose alternate day or room.
