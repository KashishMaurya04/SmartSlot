# Phase 6 Test Scenarios

Evidence-oriented scenarios for offline unit coverage and operator manual checks. **No fabricated full-suite counts** — run `mvn clean verify` for authoritative totals.

## Package 6A — Conflict & repair

| ID | Automated | Manual |
|---|---|---|
| 6A-1 | `RankedRepairEngineTest.diagnose_unscheduledNoFaculty_*` | Conflict panel → demo **Unscheduled (no faculty)** |
| 6A-2 | `RankedRepairEngineTest.facultyClash_*` | Demo **Faculty clash** diagnosis list |
| 6A-3 | `repairEngine_doesNotWorsenHardState_onCompleteSchedule` | Live partial schedule → ranked list → simulate → discard |
| 6A-4 | Demo `ROOM_CLASH`, `COMPLETE_VALID_BASELINE` | Banner visible; no DB writes |

## Package 6B — Leave & substitution

| ID | Automated | Manual |
|---|---|---|
| 6B-1 | `LeaveImpactAnalyzerTest` (date/slot grouping) | Approve leave → Analyze impact |
| 6B-2 | `SubstituteCandidateFinderTest` eligibility rejects | Substitutions panel → search → review rejected reasons |
| 6B-3 | `SubstituteCandidateFinderTest` ranking order | Same-department preference visible |
| 6B-4 | `FacultyLeaveServiceTest` validation | PENDING edit; approve overlap blocked |

Operational DB substitution insert: **operator-only** (managed IT), not agent-executed.

## Package 6C — Optimization & parallel

| ID | Automated | Manual |
|---|---|---|
| 6C-1 | `LocalSearchOptimizerTest` no improve on invalid baseline | Optimize disabled on partial invalid run |
| 6C-2 | `LocalSearchOptimizerTest` improves or honest no-op | Optimize selected on complete greedy result |
| 6C-3 | `qualityAwareOrdering_isDeterministic` | Toggle quality-aware → repeat compare; stable ordering |
| 6C-4 | `ParallelAlgorithmComparatorTest` | Parallel checkbox; wall time ≤ sequential (typical) |

## Regression guardrails

- Phase 5 reference offline fixtures (`ReferenceDatasetOfflineTest`, witness CSV) unchanged.
- Managed baseline **883** preserved — use `docs/PHASE_6_OPERATOR_MANAGED_IT_PROCEDURE.md` after Phase 6 commit authorization.

## New unit test methods (Phase 6-focused)

Approximate **21** methods across: `RankedRepairEngineTest` (4), `LeaveImpactAnalyzerTest` (3), `SubstituteCandidateFinderTest` (4), `FacultyLeaveServiceTest` (1), `LocalSearchOptimizerTest` (4), `ParallelAlgorithmComparatorTest` (2), plus `ConflictAnalysisPanelSyncTest` (1) if counted with 6A UI sync.