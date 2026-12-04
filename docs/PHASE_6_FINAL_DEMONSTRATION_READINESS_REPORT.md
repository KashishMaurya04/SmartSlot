# Phase 6 Final Demonstration Readiness Report

**Date:** 2026-12-05
**Baseline HEAD:** `63f2c187990928922b53e8932199032ef9e151b5`
**Verdict:** `PHASE_6_FINAL_DEMONSTRATION_READINESS_COMPLETE_PENDING_GUI_ACCEPTANCE`

## 1. Interpretation of independently verified MySQL evidence

Operator read-only recursive join of approved leaves × draft timetable teaching periods for IDs **184 / 185 / 212** returned:

`Empty set`

**Meaning:** under the stated matching rules (leave range, term bounds, weekday, full/partial boundaries), **no existing approved leave overlaps a scheduled teaching period** in those drafts. The live GUI **zero-impact** outcome is therefore a **legitimate empty intersection**, not evidence of a broken substitute-ranking engine.

Positive ranking remains demonstrated offline via synthetic fixtures and the new Substitutions **Demonstration scenario** source.

Leave IDs **8–12** and draft IDs **184 / 185 / 212** were not modified. The historical **883-row** fingerprint is **not** re-asserted without fresh managed-IT evidence (leave ID 11 status change remains an operator-side discrepancy).

## 2. Demonstration architecture

Substitutions timetable source now supports three modes:

| Source | Data | Persistence |
|---|---|---|
| Operational (ACTIVE) | Live ACTIVE timetable | Writes enabled only when ACTIVE exists |
| Simulation (draft) | Saved DRAFT/ARCHIVED for working term | Analysis only |
| Demonstration scenario | In-memory `SubstitutionDemoScenarios` | Never writes |

Banner for demo: `DEMONSTRATION — IN-MEMORY ONLY — NO DATABASE WRITES`

Engines used: `LeaveImpactAnalyzer`, `SubstituteCandidateFinder` (same as production). UI does **not** hardcode counts, rankings or rejection strings.

## 3. Scenario inventory

| ID | Title | Expected engine outcome |
|---|---|---|
| `POS_ELIGIBLE` | Leave with eligible substitutes | ≥1 affected multi-period session; ≥1 eligible; rejected unqualified + clash |
| `AFFECTED_NO_ELIGIBLE` | Affected session — no eligible substitute | 1 affected session; empty eligible; non-empty rejected |
| `ZERO_IMPACT` | Zero affected sessions | Empty affected-session set (non-teaching weekday) |

## 4. Actual positive fixture results (offline)

`SubstitutionDemoScenariosTest.positiveEligible_…`:

- Affected session group `demo-sg-1` with **2** periods.
- Top eligible: `DEMO-ELIG`.
- Rejections include qualification and timetable clash reasons.

## 5. Ranking factors and rejection reasons

Deterministic eligible order (unchanged engine):

1. Same department (preferred)
2. Lower projected weekly workload
3. Higher remaining capacity
4. Fewer substitutions already on the date
5. Faculty code tie-break

Rejections are candidate-specific (inactive, unqualified, unavailable, leave overlap, clash, workload). Empty eligible ≠ global infeasibility. Ranking text states it applies to the **selected session only**.

## 6. Database write isolation

- Demo leave IDs ≥ 9000; timetable entry ids use `timetableId = -1`.
- Suggest/Accept/Reject/Cancel disabled in simulation and demonstration.
- No schema/table creation; no persistent substitutions; no leave/timetable mutations by this work.

## 7. Conflict repair explanation improvements

`RepairPresentation`:

- Null / invalid quality → `Not available`; delta → `N/A`.
- Readable repair type labels; list labels include destination day/period/room.
- Detail shows original/proposed faculty, room, day, time with change summary from the scheduling snapshot.
- Simulate/discard integrity preserved; simulate still gated on selection.

## 8. UI corrections

- Draft labels: avoid `Draft v3 v3` when name already contains `v{n}`.
- Conflict / Ranked repairs scrolls: `TOP_ALIGNMENT`.
- Operational selected without ACTIVE: explicit banner; Analyze disabled.
- Source/draft/demo stacked rows retained.

## 9. Files

**Created:** `SubstitutionDemoScenarios`, `SubstitutionExplainability`, `RepairPresentation`, tests, this report.
**Modified:** `SubstitutionManagementPanel`, `ConflictAnalysisPanel`, `SubstitutionCatalogSupport`, Phase 6 docs / status / changelog.

## 10–11. Offline verification

`mvn clean verify` (2026-12-05):

- Tests run: **270**
- Failures / errors / skipped: **0 / 0 / 0**
- Duration: **~25.3 s**
- Maven exit code: **0**

`git --no-pager diff --check`: exit **0**

## 12. Isolation confirmation

No UNRELATED_COHOSTED_APP access, MySQL restart, privilege/schema/seed changes, persistent leave/timetable/substitution writes, activation, live IT, commit, push, or Phase 7.

## 13. Remaining limitations

- Live approved leaves may still show zero impact against drafts 184/185/212 (confirmed by MySQL).
- Demonstration mode is synthetic — not a claim about production leave IDs.
- Persistent repair application and timetable activation remain deferred.

## 14. Operator GUI checklist

1. Substitutions → Timetable source **Demonstration scenario** → select **Leave with eligible substitutes** → Analyze.
2. Confirm banner; select affected session → ranked eligible + rejection reasons + ranking factors.
3. Switch to **Affected session — no eligible substitute** and **Zero affected sessions**; confirm distinct messaging.
4. Switch to Simulation (draft); confirm zero-impact is acceptable given MySQL empty set.
5. Operational without ACTIVE: banner + Analyze disabled.
6. Conflict Analysis → `REPAIRABLE_ROOM_CLASH` → Find repairs → readable labels, no `null` quality → Simulate → Discard.
7. Draft combo labels are not duplicated (`v3 v3`).
