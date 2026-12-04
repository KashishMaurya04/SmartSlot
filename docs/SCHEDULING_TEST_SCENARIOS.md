# Scheduling Test Scenarios (Phase 5)

| # | Scenario | Location | Expected |
|---|---|---|---|
| 1 | Mini feasible | `MiniSchedulingFixture.feasibleTwoSessionProblem` | Both solvers COMPLETE, 2 periods |
| 2 | No qualifications | `infeasibleNoFaculty` | Greedy PARTIAL; BT PROVEN_INFEASIBLE |
| 3 | Greedy trap fixture | `greedyTrapProblem` | Both complete on current fixture |
| 4 | Faculty collision | `HardConstraintAndValidatorTest` | Second identical assign infeasible |
| 5 | Occupancy rollback | same | State restored after unassign |
| 6 | Independent validator OK | same | Complete pair accepted |
| 7 | Duplicate occurrence | `ConstraintCoverageTest` | HC11 violation |
| 8 | Non-contiguous slots | same | HC08/HC09 |
| 9 | Valid partial | same | Zero hard violations, missing demand |
| 10 | Cancellation | `GreedyAndBacktrackingTest` | CANCELLED |
| 11 | Timeout budget | same | TIMEOUT/PARTIAL/COMPLETE without crash |
| 12 | Determinism | same | Repeated runs match outcome/periods |
| 13 | Quality bounds | `QualityScorerTest` | [0,100], deterministic |
| 14 | Weight validation | same | Sum ≠ 100 rejected |
| 15 | Term Dec 3/5/7 | `TermSchedulingPolicyTest` | Draft vs demonstration policy |
| 16 | CLOSED / PLANNED | same | CLOSED denied; PLANNED allowed |
| 17 | Fingerprint staleness | `TimetableSchedulingFingerprintTest` | Stable / changes on demand edit |
| 18 | Live snapshot + solve | `Phase5SchedulingIT` (db-it) | 63 periods; rollback-only draft |
| 19 | Live unauthorized | same | AuthorizationException |
| 20 | Live incomplete save | same | ValidationException |

Synthetic stress beyond reference density remains bounded in-memory only; do not claim enterprise scalability.
