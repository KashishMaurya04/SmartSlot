# Repair Ranking Model (Package 6A)

## Objective

Rank in-memory repair proposals so operators see **hard-feasibility improvements first**, then soft quality, with deterministic tie-breaks.

## Lexicographic comparator (`RankedRepairEngine.RANK`)

| Order | Key | Direction |
|---:|---|---|
| 1 | `hardViolationsAfter` | ascending (fewer better) |
| 2 | `unscheduledAfter` | ascending |
| 3 | `sessionsChanged` | ascending (minimal disruption) |
| 4 | `qualityDelta` | descending (higher improvement) |
| 5 | `repairType` | enum order |
| 6 | `affectedSessionKey` | lexicographic |
| 7 | `recommendationId` | lexicographic |

## Repair types

| `RepairType` | Intent |
|---|---|
| `INSERT_UNSCHEDULED` | Place a gap session using `CandidateGenerator` |
| `RELOCATE_SESSION` | Move slots for one assignment |
| `REASSIGN_FACULTY` | Same slots/room, different faculty |
| `REASSIGN_ROOM` | Same faculty/slots, different room |
| `SWAP_SESSIONS` | Exchange two assignments when rebuild validates |

## Validation gate

Every `RepairRecommendation` embeds a full `SchedulingResult candidateResult` produced via `ScheduleRebuild` plus independent validation. Proposals that worsen hard state relative to source metrics are typically not emitted; `improvesHardState()` documents the comparison.

## Budget (`RepairSearchBudget.defaults()`)

- Max recommendations returned: **8**
- Max candidates per conflict: **40**
- Timeout: **5000 ms**
- Honour `CancellationToken`

Search may collect extra candidates then **trim** after sort.

## Transparency fields

- `rankingExplanation` — short lexicographic reason string.
- `limitations` — always includes in-memory / bounded-search disclaimers.

## ADR

See **ADR-035** in `docs/DECISION_LOG.md`.