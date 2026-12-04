# Substitute Ranking Model

## Purpose

Order **eligible** substitutes deterministically for one `AffectedSession` after hard filters remove infeasible faculty.

## Comparator (`SubstituteCandidateFinder.ELIGIBLE_ORDER`)

| Order | Field | Direction | Rationale |
|---:|---|---|---|
| 1 | `sameDepartment` | `true` first | Prefer departmental continuity |
| 2 | `projectedWeeklyPeriods` | ascending | Lower post-assignment load |
| 3 | `remainingCapacity` | descending | More headroom under max weekly cap |
| 4 | `existingSubstitutionsOnDate` | ascending | Spread substitution burden |
| 5 | `facultyCode` | case-insensitive | Stable tie-break |

## Rejected list

`RejectedSubstitute` rows carry faculty id/code and a **single primary reason** (first failure in the filter chain). UI can show both eligible and rejected for transparency.

## Metrics on `EligibleSubstitute`

- `projectedWeeklyPeriods` — current teaching load plus affected block size
- `remainingCapacity` — `max_weekly_periods - projected` (or unbounded when max null)
- `existingSubstitutionsOnDate` — counts `SUGGESTED` and `ACCEPTED` subs on calendar date

## Non-goals

- No ML scoring; no random tie-breaks.
- Ranking does not override hard eligibility — rejected faculty never appear in eligible list.

## ADR

**ADR-036** — simulation vs operational substitution (`DECISION_LOG.md`).