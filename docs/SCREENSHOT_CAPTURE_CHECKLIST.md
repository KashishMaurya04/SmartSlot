# Screenshot Capture Checklist — Phase G2

**Status:** Explicitly deferred until after the first private GitHub push (Phase G2.1)
**Target directory (relative):** `docs/screenshots/`
**Rule:** Do not invent or reference nonexistent PNG/JPG files from the README until captures are approved and added. Pending screenshots are **not** a publication blocker for the initial private source push.

---

## Safety rules

- Never show real passwords (login fields empty or masked; Database settings password blank/masked).
- Prefer demonstration / synthetic academic data only.
- Do not show personal filesystem paths in title bars, file dialogs, or console panes.
- Do not capture `%LOCALAPPDATA%` paths, `.env` contents, or backup dump paths.
- Prefer the packaged demo app window only (crop OS taskbar if it shows usernames).

---

## Required captures

| # | File name | Scene | Notes |
|---|---|---|---|
| 1 | `01-login.png` | Login screen | Username visible OK; password field empty/masked |
| 2 | `02-dashboard.png` | Administrator dashboard | KPIs / navigation visible |
| 3 | `03-academic-data.png` | Academic data management | e.g., faculty/subjects/batches table |
| 4 | `04-faculty-availability.png` | Faculty availability matrix | Weekly grid |
| 5 | `05-timetable-generation.png` | Timetable generation controls | Algorithm selection / progress idle or complete |
| 6 | `06-algorithm-comparison.png` | Greedy vs Backtracking comparison | Metrics table |
| 7 | `07-timetable-grid.png` | Generated timetable grid | Draft 212 preferred if available |
| 8 | `08-conflict-analysis.png` | Explainable conflict analysis | Prefer a clear empty-hard-conflict success state or labeled demo |
| 9 | `09-ranked-repairs.png` | Ranked repair recommendations | Clarify what-if / non-persisting in caption if needed |
| 10 | `10-substitute-analysis.png` | Substitute faculty analysis | Leave impact + rankings |
| 11 | `11-reports-analytics.png` | Reports and analytics | Report type selector + table |
| 12 | `12-pdf-preview.png` | PDF report preview / export dialog | No secret paths in save dialog |

---

## Capture procedure (operator)

1. Launch preferred package: `dist/SmartSlot-0.1.0-SNAPSHOT-phase82-final/Start-SmartSlot.ps1` (from repository root via relative path).
2. Confirm dataset still `VERIFY_OK` **883** if a read-only audit is authorized.
3. Capture each scene at a consistent window size (e.g., 1440×900 or native maximized crop).
4. Save PNGs under `docs/screenshots/` using the exact filenames above.
5. Update README gallery section to embed the images with relative Markdown links.
6. Re-scan with Gitleaks (already installed: 8.30.1) before any screenshot commit.

---

## README embed template (after files exist)

```markdown
## Screenshots

| Login | Dashboard |
|---|---|
| ![Login](docs/screenshots/01-login.png) | ![Dashboard](docs/screenshots/02-dashboard.png) |

… (continue for remaining captures)
```
