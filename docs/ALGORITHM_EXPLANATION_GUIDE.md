# SmartSlot — Algorithm Explanation Guide

**Intelligence model:** constraint satisfaction, heuristics, bounded search, scoring — **not** ML/LLM.
**Honesty:** Do not claim global optimality, AI, or proven infeasibility unless search truly exhausts under documented limits.

Canonical design sources: `ALGORITHM_DESIGN.md`, `SCHEDULING_ENGINE_DESIGN.md`, `QUALITY_SCORING_MODEL.md`, `CONFLICT_INTELLIGENCE_DESIGN.md`, `REPAIR_RANKING_MODEL.md`, `SUBSTITUTE_RANKING_MODEL.md`.

---

## 1. Greedy scheduling

**Purpose:** Quickly build a feasible (or partial) weekly assignment by scheduling difficult sessions first and picking the locally best hard-feasible candidate.

**Inputs:** Scheduling problem snapshot (requirements, faculty, rooms, slots, availability, qualifications), soft weights, timeout/cancel token.

**Outputs:** Assignments, unscheduled leftovers, conflicts/explanations, solver status (`COMPLETE` / `PARTIAL` / `TIMEOUT` / `CANCELLED`), metrics.

**Steps:**

1. Expand teaching requirements into session instances.
2. Order instances by difficulty (duration, scarce faculty/rooms/slots).
3. For each instance, generate hard-feasible candidates.
4. Score candidates with soft heuristics; pick the best.
5. Commit assignment into working state; continue until done or limits hit.
6. Independently validate and score.

**Pseudocode:**

```text
order ← sort(sessions by difficulty DESC)
for s in order:
  if cancelled or timedOut: break
  C ← generateCandidates(s) filtered by hard constraints
  if C empty: mark unscheduled; continue
  a ← argmax softScore(c) for c in C
  assign(a)
return validateAndScore(state)
```

**Constraints:** All hard constraints (faculty/batch/room busy, availability, qualification, capacity, type, consecutive slots, no illegal cross-breaks, load caps when mandatory). Soft constraints influence ranking only.

**Complexity:** Roughly O(S · K · V) where S sessions, K candidates considered, V validation cost per candidate; practical cost dominated by candidate generation under availability matrices.

**Worked example:** A 2-hour lab with one qualified faculty and two lab rooms is scheduled before a 1-hour theory with many faculty. The lab’s only morning consecutive pair is chosen; theory fills remaining gaps.

**Advantages:** Fast, deterministic-friendly, good demos.
**Limitations:** Local choices can block later sessions; not globally optimal.

---

## 2. Bounded backtracking

**Purpose:** Search deeper than greedy by trying candidates and backtracking on failure, within node/time budgets.

**Inputs:** Same problem; search limits (timeout, max nodes).

**Outputs:** Same result envelope; may improve completion vs greedy on the same data, or hit `TIMEOUT` / `SEARCH_LIMIT`.

**Steps:**

1. Order variables (sessions) similarly.
2. At each node, try candidates in heuristic order.
3. Propagate hard feasibility; recurse.
4. On dead-end, undo and try next candidate.
5. Stop on full assignment, exhaustion, or budget.

**Pseudocode:**

```text
function bt(state):
  if complete(state): return SUCCESS
  if overBudget(): return LIMIT
  s ← nextSession(state)
  for c in orderedCandidates(s):
    if place(c):
      r ← bt(state)
      if r == SUCCESS: return SUCCESS
      undo(c)
  return FAILURE
```

**Complexity:** Worst-case exponential in sessions; bounds make it an anytime heuristic search, not a complete proof procedure unless budgets allow exhaustion.

**Worked example:** Greedy places Theory A in a slot that later blocks Lab B. Backtracking retracts Theory A and retries an alternate slot, completing both within the node budget.

**Advantages:** Can escape greedy traps.
**Limitations:** May timeout; exhaustion is required before claiming proven infeasibility.

---

## 3. Candidate generation

**Purpose:** Enumerate locally legal (faculty, room, start slot) triples for a session before soft scoring.

**Inputs:** Session duration/type, qualified faculty, compatible rooms, calendar slots, current occupancy.

**Outputs:** Candidate list (possibly empty).

**Steps:** Filter faculty by qualification & availability; rooms by type/capacity; start slots by consecutive free windows; reject hard clashes with current partial timetable.

**Pseudocode:** `for f, room, start in domains: if hardOk(...) add candidate`.

**Complexity:** Product of domain sizes, pruned by filters.

---

## 4. Constraint validation

**Purpose:** Enforce hard vs soft rules consistently in solvers and independent checks.

**Hard:** must never be intentionally violated.
**Soft:** scored preferences.

See `SCHEDULING_CONSTRAINT_CATALOG.md` for IDs (HC-*, SC-*).

---

## 5. Independent timetable validation

**Purpose:** Re-check a completed or loaded timetable without trusting the solver’s internal state.

**Inputs:** Timetable entries + master data snapshot.
**Outputs:** Violation list (hard/soft), feasibility summary.

Prevents “solver said OK but data inconsistent” presentation errors.

---

## 6. Quality scoring

**Purpose:** Map soft metrics into a **0–100** score with explainable components (gaps, load balance, completion, utilization, preferences).

**Inputs:** Validated timetable + weights.
**Outputs:** Aggregate score and factor breakdown.

**Limitation:** Higher score ≠ proven optimal; weights are institutional heuristics.

Details: `QUALITY_SCORING_MODEL.md`.

---

## 7. Conflict diagnosis

**Purpose:** Explain *which* hard conflicts exist (e.g., room double-booking) in readable language.

**Inputs:** Timetable or preview state.
**Outputs:** Conflict records with entities and slots.

---

## 8. Ranked repair recommendations

**Purpose:** Propose bounded moves (relocate session, change room/slot) ordered by estimated improvement and feasibility.

**Inputs:** Conflict set + search neighborhood.
**Outputs:** Ranked repairs with readable type, destination, quality delta or N/A.

**Limitation:** Neighborhood is bounded; not an exhaustive repair solver. Persistence of applied repairs is deferred.

---

## 9. What-if simulation

**Purpose:** Apply a selected repair in memory, re-validate, show hard-violation deltas, then discard or (future) persist.

**Demo expectation:** Simulate → hard conflicts may drop (e.g., 1→0) → Discard restores original.

---

## 10. Faculty leave impact analysis

**Purpose:** Identify sessions affected by an approved leave on a date against a chosen timetable source.

**Outputs:** Affected sessions or honest zero-impact when leave×timetable intersection is empty (legitimate).

---

## 11. Substitute eligibility

**Purpose:** Filter faculty who can cover an affected session: qualification, availability, no clash, not on leave, room constraints as applicable.

---

## 12. Deterministic substitute ranking

**Purpose:** Order eligible substitutes by transparent factors (workload, preference proximity, etc.) and list rejection reasons for ineligible candidates.

**Demo fixtures:** In-memory **Demonstration scenario** paths (eligible / no-eligible / zero-impact) — **no DB writes**.

---

## 13. Optimization / comparison features

**Parallel / sequential algorithm comparison:** Run greedy and backtracking (as configured) and present statuses, completion, and quality side by side — without claiming a theoretical winner for all instances.

**Local / quality-aware ordering:** Implemented capability; quality-aware ordering default remains **off** unless explicitly enabled for a run.

**Simulated Annealing:** Deferred (P2) — not claimed as operational for first demonstration.

---

## Summary table

| Algorithm | Role | Optimality claim |
|---|---|---|
| Greedy | Fast construction | None |
| Bounded BT | Deeper search | None unless exhausted |
| Quality score | Soft evaluation | Heuristic |
| Repair ranking | Bounded neighborhood | None |
| Substitute ranking | Deterministic order | Local ranking only |
