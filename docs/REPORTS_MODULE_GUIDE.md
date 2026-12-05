# SmartSlot — Reports Module Guide

**Phase:** 8.1
**Nature:** Read-only analytics / export workspace
**PDF library:** Apache PDFBox 3.0.3 (Apache License 2.0)

---

## Architecture

| Layer | Responsibility |
|---|---|
| `ui.reports.ReportsPanel` | Filters, preview table, export/print actions (EDT; work via `AsyncUi`) |
| `service.report.ReportingService` | Builds `ReportDocument` from existing services/DAOs |
| Calculators | `FacultyWorkloadCalculator`, `RoomUtilizationCalculator` |
| Exporters | `CsvReportExporter`, `PdfReportExporter`, `ReportPrintSupport` |

No new database tables. Reports never mutate academic records.

---

## Report types and formulas

### 1. Timetable report
Saved timetable entries by batch / faculty / room filters. Multi-period practicals share `session_group_id`. Lunch / non-teaching gaps inserted when period numbers skip or clock gaps exist. DRAFT status is labeled explicitly.

### 2. Faculty workload
`assignedPeriods` = count of timetable **entry rows** for the faculty (teaching periods), not session-group counts.
`utilization%` = assigned / `max_weekly_periods` × 100 when max is defined.
Missing max → status `NO_LIMIT` (remaining/utilization shown as —).

### 3. Room utilization
`utilization%` = occupied teaching periods / eligible teaching slots × 100.
**Denominator** = count of active `is_teaching_slot=true` slots in the weekly template. Lunch/non-teaching slots excluded. Measures timetable-slot usage, not student headcount.

### 4. Algorithm performance
Persisted `solver_runs` fields only (id, timetable, algorithm, status, duration_ms, scheduled/required sessions, hard conflicts, quality, finished_at). Does not invent candidate/node/rollback metrics.

### 5. Conflict and quality
Independent validation + `ConflictDiagnoser` on the selected saved timetable (current analysis). Distinct from historical solver_run rows. Empty hard conflicts show a successful validation row.

### 6. Leave and substitution
Faculty leaves with optional date/faculty filters; substitutions via `listByLeaveId`. If none persisted: summary includes `No operational substitution records found.` Demonstration fixtures are excluded.

---

## Export / print

- **CSV:** UTF-8 with BOM; RFC4180 escaping; formula-injection neutralization (`=`, `+`, `-`, `@`).
- **PDF:** PDFBox; branding, metadata, draft labels, page numbers, repeating headers, landscape when wide.
- **Print:** `PrinterJob` dialog; cancellation supported. Physical printer verification is operator-pending.

Export/print remain disabled until a successful preview exists.
