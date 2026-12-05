# Reports — Testing and Operator Acceptance Checklist

## Automated

| Suite | Result |
|---|---|
| Phase 8.2 offline | Surefire **313 / 313** (0 fail / 0 err / 0 skip) |
| Phase 8.2 managed IT | Surefire **313** + Failsafe **44** (incl. `Phase82ReportingCorrectnessIT` **2**); `COMPARE_OK` **883** |
| Evidence | `_evidence/phase82-883-20261205-144950/` |

Physical printer hardware verification was **not** automated.

## Operator GUI acceptance

**Operator accepted 2026-12-05** (Phase 8.2 report/export checks). Phase 8 closure freeze prepared.

Prefer package: `dist\SmartSlot-0.1.0-SNAPSHOT-phase82-final\`

### Correctness

- [x] Conflict and Quality for Draft v3 / **212**: complete-and-valid; unique hard violations **0**; no HC07 rows
- [x] Algorithm Performance for run **155** still shows historical COMPLETE / hard 0 / quality ~74.67
- [x] Understand historical solver metrics ≠ current validation wording on both reports

### Presentation

- [x] Open **Reports** — full-width compact filters; irrelevant filters hide by type
- [x] Before generate: one empty state only
- [x] Summary metrics visible without inner scrolling
- [x] Preview table headings/cells readable; horizontal scroll only when needed
- [x] Timetable preview: teaching periods **63**; total preview rows ≥ 63 (lunch/break markers explained in summary)
- [x] Lunch/break marker rows visually distinct
- [x] Faculty / room / algorithm / leave summaries show expected metric labels

### Export

- [x] Export CSV — complete values; readable generated timestamp
- [x] Export PDF — SmartSlot branding; no `?` for dashes/middots; long names wrapped; page numbers; DRAFT warning
- [x] Print dialog cancel is safe
- [x] Changing filters invalidates preview and disables export until regenerate

### Launch

```powershell
cd <SmartSlot-repo-root>\dist\SmartSlot-0.1.0-SNAPSHOT-phase82-final
.\Start-SmartSlot.ps1
```

## Rollback packages

- Phase 8.1 UI: `dist\SmartSlot-0.1.0-SNAPSHOT-phase81-ui-final`
- Phase 8.1: `dist\SmartSlot-0.1.0-SNAPSHOT-phase81`
- Phase 8: `dist\SmartSlot-0.1.0-SNAPSHOT-phase8-rollback`
