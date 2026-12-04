# Phase 5 Demonstration Guide

**First demonstration:** 7 December 2026
**Second demonstration:** 14 December 2026

## Dataset note

Lab database uses the **883-record demonstration set** with saved drafts:

| ID | Version | Algorithm | Quality | Entries | Solver run |
|---:|---:|---|---:|---:|---:|
| 184 | 1 | Backtracking | 70.14 | 63 | 109 |
| 185 | 2 | Backtracking | 70.14 | 63 | 110 |
| 212 | 3 | Greedy | 74.67 | 63 | 155 |

Do not delete these drafts or solver runs. Strict reference baseline remains **688**. Historical demonstration evidence **818** is retained in documentation only.

Expired-term demonstration/planning safeguards remain required when the ACTIVE term calendar has ended.

## Suggested sequence (≈20–25 minutes)

1. Introduce SmartSlot: explainable CSP scheduling (not ML).
2. Administrator login → dashboard KPIs (shows three saved timetables).
3. Show teaching requirements and faculty availability for 2026–2027 Semester I.
4. Explain hard vs soft constraints briefly (HC catalog + quality weights).
5. Open **Timetables** → **Saved Timetables** → open draft 184, 185, or 212 (historical view; not regenerated).
6. Switch to **Generate Timetable**. If the calendar has ended → select **Expired-term demonstration** and acknowledge.
7. Generate with **Greedy**; show completeness / quality / grid (batch, faculty, classroom, laboratory).
8. **Compare Algorithms**; explicitly select Greedy or Backtracking; interpret metrics honestly (BT is not automatically better).
9. Optionally Save Draft once; show duplicate protection if repeating.
10. Open **Conflict analysis** for the selected live preview (compact card for complete valid schedules).
11. Spot-check a management module (e.g. Rooms): content-adaptive table with actions under the table.
12. Emphasize preview vs persisted; Phase 6: activation, substitutes, parallel compare, annealing, ranked repairs.

## Fallback if a solver times out

- Show PARTIAL result with unscheduled explanations.
- Re-run with the other algorithm.
- Fall back to offline mini-fixture narrative if live DB unavailable.

## Controlled conflict without DB writes

Cancel mid-run (may finish too fast on reference data), or demonstrate the offline no-faculty fixture narrative: greedy PARTIAL vs backtracking PROVEN_INFEASIBLE.
