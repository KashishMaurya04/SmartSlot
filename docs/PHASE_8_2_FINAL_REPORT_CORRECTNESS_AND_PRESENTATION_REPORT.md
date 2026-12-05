# Phase 8.2 — Final Report Correctness, UI and PDF Remediation

**Date:** 2026-12-05
**Status:** Operator GUI accepted 2026-12-05 — folded into Phase 8 final closure
**Phase 8 formal closure:** see `PHASE_8_FINAL_CLOSURE_REPORT.md` (pending commit approval)

## 1. Repository preflight

| Item | Value |
|---|---|
| Git root | `<SmartSlot-repo-root>` |
| HEAD | `d685bc5` (Phase 6–7 closure docs) |
| Working tree | Phase 8 / 8.1 / 8.2 uncommitted (no commit/push performed) |
| Baseline | 16 tables / **883** records |

## 2. HC07 root cause and evidence

### Symptom

For Draft v3 / timetable **212** / solver run **155** (GREEDY COMPLETE, 58/58, stored hard conflicts **0**, quality **74.67**), the Conflict and Quality report showed:

- complete-and-valid: **false**
- Hard violations: **5**
- All `HC07_ROOM_COMPATIBILITY` (“Room type does not match requirement.”)
- Plus five matching diagnosis rows (duplicate presentation)

### Root cause

`TimetableEntryAssignmentMapper` reconstructed each saved session as `RoomType.CLASSROOM` regardless of teaching-requirement / scheduling-problem room type.

Laboratory sessions correctly stored with laboratory rooms were therefore validated as classroom-required → false HC07.

This is a **reconstruction / mapping defect** in the reporting pipeline — not configuration drift, not invalid saved allocations, and not a historical solver lie.

### Live probe evidence (timetable 212)

Read-only tool: `com.smartslot.tools.Hc07ReconstructionProbe`

| Mode | complete-and-valid | hard | missing |
|---|---|---|---|
| Buggy (hardcoded CLASSROOM) | false | **5** | 0 |
| Fixed (problem-aware mapper) | **true** | **0** | 0 |

False-positive sessions (all genuine LABORATORY → LAB room allocations):

| Session group | Requirement | Subject | Required type | Room | Actual type | Periods |
|---|---|---|---|---|---|---|
| R37-O1 | 37 | MCA-JAVA-LAB | LABORATORY | LAB201 | LABORATORY | 2 |
| R34-O1 | 34 | MCA-DBMS-LAB | LABORATORY | LAB202 | LABORATORY | 2 |
| R45-O1 | 45 | CS-DSA-LAB | LABORATORY | LAB203 | LABORATORY | 2 |
| R51-O1 | 51 | CS-WEB-LAB | LABORATORY | LAB202 | LABORATORY | 2 |
| R40-O1 | 40 | MCA-PYTHON-LAB | LABORATORY | LAB201 | LABORATORY | 2 |

### Fix

- Mapper consumes `SchedulingProblem` / teaching-requirement `requiredRoomType` (never hardcodes CLASSROOM for labs).
- `ReportingService.conflictQualityReport` passes the rebuilt problem into the mapper.
- Conflict table omits HARD_VIOLATION diagnoses that merely restate independent-validation rows.
- Metadata explicitly separates **historical solver_run metrics** from **current validation**.

No academic rows, timetables, solver runs, or scores were modified.

## 3. Before / after validation (timetable 212)

| Source | Before (8.1 defect) | After (8.2) |
|---|---|---|
| Algorithm Performance (historical run 155) | COMPLETE, hard 0, quality 74.67 | unchanged |
| Conflict and Quality (current) | 5× HC07 false positives | complete-and-valid; unique hard **0**; quality available |
| Database | 883 / drafts 184·185·212 / entries 189 | unchanged (`COMPARE_OK`) |

## 4. Correctness regression tests

- `TimetableEntryAssignmentMapperTest` — classroom, multi-period lab, problem room type, buggy vs fixed HC07, genuine incompatibility
- `Phase82ReportingCorrectnessIT` — draft 212 Conflict/Quality must not invent HC07; timetable teaching=63 with marker accounting; CSV/PDF export
- Inventory updated for the new IT class

## 5. Shared UI improvements

- `ReportTablePresentation` — content-aware column widths, viewport expansion, tooltips, numeric/status alignment, lunch/break marker styling
- Compact dynamic summary metrics panel (no nested scroll text box)
- Adaptive table height retained via `AdaptiveTableSupport`
- Compact two-column filters preserved

## 6. PDF improvements

- Embedded **DejaVu Sans** / **DejaVu Sans Bold** (`src/main/resources/fonts/`) with license notice in distribution
- Human-readable generation timestamp (`yyyy-MM-dd HH:mm:ss`)
- Deduplicated academic-term metadata
- Text wrapping; content-aware column widths; repeating headers; page numbers
- Administrator-friendly leave wording (no “Failsafe” jargon in user-facing reports)
- PDF text extraction covered by unit tests (Unicode, em dash / middot, empty dashes, multi-page)

## 7. CSV / print

- Same immutable `ReportDocument` for preview / CSV / PDF / print
- CSV timestamp formatting aligned; escaping unchanged
- Filter changes still invalidate stale exports
- Print cancel remains safe (existing `ReportPrintSupport`)

## 8. Automated verification (executed)

| Suite | Result | Duration / exit |
|---|---|---|
| Offline `mvn clean verify` | Surefire **313 / 313**, 0 fail / 0 err / 0 skip | ~54 s, exit **0** |
| Managed `mvn -Pdb-it verify` | Surefire **313** + Failsafe **44 / 44** (incl. Phase82 **2**) | ~48 s, exit **0** |
| HC07 probe | buggy 5 / fixed 0 | exit **0** |

## 9. Database fingerprints

Evidence: `_evidence/phase82-883-20261205-144950/`

| Step | Result |
|---|---|
| Verify before | `VERIFY_OK demonstration_dataset=883` |
| Capture before | total **883**, 16 fingerprints |
| Managed Failsafe | BUILD SUCCESS |
| Capture after | total **883** |
| Compare | `COMPARE_OK counts_and_fingerprints_unchanged=true` |
| Verify final | `VERIFY_OK demonstration_dataset=883` |

Preserved: drafts **184 / 185 / 212**, solver runs **109 / 110 / 155**, timetable entries **189**, substitutions **0**.

## 10. Distribution

| Item | Value |
|---|---|
| Path | `dist\SmartSlot-0.1.0-SNAPSHOT-phase82-final\` |
| Shaded JAR SHA-256 | `776A5FCAC8BE9FC9C67AB2971D02B8AA134153EBE4F10D9209AFFB2D880419F6` |
| Main-Class | `com.smartslot.app.SmartSlotApplication` |
| Secrets in dist | none |
| Font license | `licenses\DejaVu-LICENSE.txt` |

Rollback packages retained: `phase8-rollback`, `phase81`, `phase81-ui-final`.

## 11. Timetable preview row accounting (draft 212)

- Teaching-period rows: **63** (matches persisted entries)
- Additional lunch/break marker rows appear when consecutive teaching periods have a clock gap or skipped non-teaching periods
- Summary reports both teaching periods and total preview rows

## 12. Remaining limitations

- Phase 8 not formally closed pending operator acceptance
- Operational substitution persistence still not claimed as certified by automated live IT (persisted substitutions remain 0)
- Physical printer hardware not automated
- Conflict Analysis module remains live-preview oriented; saved-timetable correctness for reports is covered by independent validation + Phase82 IT

## 13. Operator launch

```powershell
cd <SmartSlot-repo-root>\dist\SmartSlot-0.1.0-SNAPSHOT-phase82-final
.\Start-SmartSlot.ps1
```

## Verdict

**SMARTSLOT_PHASE_8_2_FINAL_REPORT_REMEDIATION_COMPLETE_PENDING_OPERATOR_ACCEPTANCE**
