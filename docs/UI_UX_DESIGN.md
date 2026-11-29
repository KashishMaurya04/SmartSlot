# SmartSlot — UI/UX Design

> Phase 1 implements only a minimal foundation window. This document defines the target desktop UX for later phases.

## Visual Design Principles

- Clarity over decoration
- One primary action per screen region
- Immediate, plain-language feedback for conflicts
- Consistent spacing and typography via FlatLaf
- Avoid dashboard clutter in the first viewport of each workflow

## Color Palette (proposed)

| Token | Hex | Use |
|---|---|---|
| `--bg` | `#F7F8FA` | Application background |
| `--surface` | `#FFFFFF` | Panels/forms |
| `--primary` | `#1F4E79` | Primary actions, sidebar active |
| `--primary-hover` | `#163A5A` | Hover |
| `--accent` | `#2A9D8F` | Success / positive quality |
| `--warning` | `#C97B14` | Soft warnings |
| `--danger` | `#B42318` | Hard conflicts |
| `--text` | `#1A1A1A` | Body |
| `--muted` | `#5C6770` | Secondary text |
| `--border` | `#D7DCE2` | Dividers |

Avoid generic purple-glow aesthetics; keep an academic professional look.

## Typography

- UI font: FlatLaf default (Inter-like) / Segoe UI on Windows
- Titles: 20–28pt semibold
- Section headers: 14–16pt semibold
- Body: 12–13pt
- Monospace for codes (faculty/room IDs) where helpful

## Spacing System

8px base grid: 8 / 16 / 24 / 32 padding. Form rows 12–16px vertical gap.

## Navigation

Left sidebar (Phase 3+):

- Dashboard
- Departments / Faculty / Subjects / Batches / Rooms / Time Slots
- Requirements
- Generate Timetable
- Conflicts & Repairs
- Quality
- Leaves & Substitutes (P1)
- Algorithm Compare (P1)
- Settings / Logout

## Screen Blueprints (not implemented in Phase 1)

### Dashboard

KPI cards: active timetable status, unscheduled count, quality score, last solver run. Quick actions: Generate, View Conflicts.

### Forms

Label above field, inline validation, Save/Cancel. Required markers. Disable save while invalid.

### Data Tables

Sortable columns, search filter, row actions (Edit/Deactivate). Empty state with CTA.

### Dialogs

Modal for confirmations and short editors. Escape cancels. Destructive actions require confirm.

### Timetable Grid

Days as columns, periods as rows (or vice versa by view). Color by subject/department. Tooltips show faculty/room. Multi-period labs span visually.

### Conflict Explanation Panel

List of conflicts with severity chips, entity chips, explanation paragraph, “Show related cell” action.

### Repair Recommendation Panel

Ranked list: score, delta quality, disruption, explanation, Apply (validates again).

### Algorithm Comparison

Table: algorithm, status, completeness, quality, duration, select winner.

### Substitute Finder

Leave context → ranked substitutes with reasons for exclusion of invalid candidates.

## Feedback States

- Loading: indeterminate progress + cancel for long solves
- Empty: illustration/text + action
- Error: non-technical summary + optional details expander (no secrets)

## Accessibility

- Contrast ≥ WCAG AA where practical
- Keyboard: Tab order, Enter submits focused form, Esc closes dialogs
- Do not rely on color alone for conflict severity (icons/text)

## Resizing

Minimum ~1024×700. Sidebar collapses to icons under ~1100px width. Tables scroll horizontally if needed.

## Phase 1 Actual UI

FoundationFrame: app name, subtitle, version, foundation-running message. FlatLightLaf.
