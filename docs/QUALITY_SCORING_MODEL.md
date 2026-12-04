# Quality Scoring Model (Phase 5)

Score range when numeric: **0–100**. Deterministic. Same rules for greedy and backtracking.
Completeness is always reported separately from quality.

## Presentation policy (mandatory)

| Schedule state | Quality presentation |
|---|---|
| Zero scheduled sessions | **N/A — No scheduled sessions** (never show 100/100) |
| Non-empty incomplete demand, no hard violations | Numeric score labelled **(provisional)** |
| Complete independently valid | Numeric **final** score |
| Any hard assignment violations | **Invalid — hard constraint violations present** (no numeric soft score) |

## Weights (configurable defaults)

| Component | Weight |
|---|---:|
| Student (batch) timetable gaps | 25 |
| Faculty timetable gaps | 20 |
| Subject distribution across week | 20 |
| Daily teaching workload balance | 15 |
| Room utilization | 10 |
| Flexible faculty workload balance | 10 |
| **Total** | **100** |

## Definitions (engineering defaults)

- **Gap**: empty teaching periods between first and last occupied period on the same weekday; lunch/non-clock-adjacent holes are excluded from idle-gap penalties.
- **Subject spread**: prefer sessions of the same subject on different weekdays when demand allows.
- **Daily balance**: prefer flatter period counts across weekdays for batches.
- **Room utilization**: reward using rooms without extreme concentration.
- **Flexible faculty balance**: among flexible (non-mandatory) assignments only; mandatory faculty are not penalized for required concentration.

## Safety

- Clamp numeric components and totals to [0, 100].
- Zero denominators use documented neutral component handling inside formulas — but an **empty assignment list never becomes a displayed 100**.
- Hard violations ⇒ INVALID quality; draft save rejected regardless of soft metrics.

## Phase 6 interactions (2026-12-04)

- **Quality-aware candidate ordering** (optional, default off) uses soft heuristics only among hard-feasible candidates during construction — does not change hard constraint definitions.
- **Local search** accepts moves only when hard validity and coverage are preserved; reported `qualityDelta` uses the same scorer as Phase 5.
- **Ranked repairs** compare `qualityBefore` / `qualityAfter` only after lexicographic hard-state ordering (see `REPAIR_RANKING_MODEL.md`).
