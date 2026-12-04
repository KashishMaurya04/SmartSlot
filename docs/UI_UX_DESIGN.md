# SmartSlot — UI/UX Design

## Phase 3 visual system

| Token | Hex | Use |
|---|---|---|
| Sidebar | `#14243D` | Navigation background |
| Primary | `#2563EB` | Primary actions |
| Primary hover | `#1D4ED8` | Hover |
| Workspace | `#F1F5F9` | Main background |
| Cards | `#FFFFFF` | Panels / KPI cards |
| Text primary | `#0F172A` | Headings / body |
| Text secondary | `#64748B` | Muted labels |
| Borders | `#E2E8F0` | Dividers |
| Success / Warning / Error | `#16A34A` / `#D97706` / `#DC2626` | Status |

Typography: Segoe UI with Dialog fallback (`UiTheme`).

Tagline: **Plan smarter. Resolve conflicts. Schedule with confidence.**

## Layout refinements (post-bootstrap demo prep)

- Buttons use content-aware preferred/minimum sizes (no frozen width that caused `Refre…` / `Logo…` truncation).
- Header keeps Refresh/Logout outside compressing meta grids.
- Dashboard uses a compact 2×4 KPI grid with institution vs selected-term captions.
- Weekly demand chart: zero-based scale, gridlines, value labels, total; table includes total line.
- Sidebar: tighter spacing, hover/selected states, smoother scrolling.
- Footer shows friendly “Connected” / “Unavailable”; connection detail stays in tooltip.
- Window sizing fits 1366×768 without oversized minimums; scroll when needed.

## Content-adaptive layout (Phase 5, 2026-12-04)

- Workspace uses `VisibleCardPanel` so preferred height follows the visible module only (not max of all cards).
- Management lists use `AdaptiveTableSupport`: height tracks visible rows up to a viewport-aware cap; actions sit immediately under the table; unused space is workspace background outside the white card.
- Conflict Analysis uses `AdaptiveTextSupport` for wrapped text height.
- Availability matrices and timetable grids keep specialised scrolling — not management-table compaction.
- Details: `docs/PHASE_5_DYNAMIC_LAYOUT_REMEDIATION_REPORT.md`.

## Screens

- Login, authenticated shell, dashboard, Phase 4/5 module placeholders.

## Phase 3 acceptance note (2026-12-02)

Operator screenshots confirmed: authenticated dashboard, eight KPI cards, full Refresh/Logout/quick-action labels, weekly demand chart (values/gridlines, total 63), Connected status, Availability selection, truthful Phase 4 placeholder. Remaining login/session checklist items require explicit operator confirmation before being marked passed.
