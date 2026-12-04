# Phase 5 — Global Dynamic Content Layout and Intelligent Scrolling Remediation

**Date:** 2026-12-04
**Workspace:** `<SmartSlot-repo-root>`
**Git:** branch `main` · HEAD `43a9cbc` (Phase 5 still uncommitted)
**Verdict:** **PHASE_5_OFFICIALLY_CLOSED_AND_COMMITTED** (operator GUI accepted 2026-12-04; included in Phase 5 commit)

---

## 1. Root causes

| Defect | Root cause |
|---|---|
| Short management modules (e.g. Rooms with 8 rows) show a huge empty white table and actions far below | (1) `ManagementPagePanel` forced `JScrollPane` preferred height **360** / minimum **200**, with `fillsViewportHeight(true)`. (2) Table lived in `BorderLayout.CENTER` while actions were `SOUTH` of the full page — extra height expanded the table, not free workspace. |
| Unnecessary workspace scrolling on short modules | Standard `CardLayout` preferred size is the **maximum of every card**. Tall Timetables preferred height inflated Rooms / Conflict / placeholders. |
| Conflict Analysis tall empty panel | `JTextArea` + `JScrollPane` in `BorderLayout.CENTER` expanded to fill the shell; no content-based preferred height. |
| Dashboard / placeholders | Dashboard body used `CENTER` expansion; placeholders were already compact but gained a clearer content card. |
| Availability / Timetable grids | Legitimate multi-axis scrolling — **not** treated as management lists. |

---

## 2. Shared layout architecture

| Component | Role |
|---|---|
| `VisibleCardPanel` | Card host whose preferred/minimum size follows the **visible** card only |
| `AdaptiveTableSupport` | Header + visible rows + insets; viewport-aware max rows; `fillsViewportHeight(false)`; AS_NEEDED scrollbars; EDT refresh on model/filter/resize |
| `AdaptiveTextSupport` | Wrapped-line height for Conflict Analysis; grow then cap; AS_NEEDED vertical scrollbar |
| `ManagementPagePanel` | Top-aligned stack: header → white content card (adaptive table NORTH + action FlowLayout SOUTH) |
| `MainShellFrame` | Workspace switched to `VisibleCardPanel` |
| `NestedScrollSupport` / module scroll reset | Preserved |

Dynamic table height (conceptually):

```text
height = tableHeaderHeight
       + min(visibleRowCount, maxVisibleRows) * rowHeight
       + scroll border / insets
maxVisibleRows = min(absoluteCap, f(primaryWorkspaceViewportHeight − chromeReserve))
```

Empty table body uses a compact pad shorter than one data row. Zero-record UX continues to use `EmptyStatePanel` (padding tightened).

---

## 3. Module-by-module status

| Module | Status |
|---|---|
| Terms, Departments, Faculty, Subjects, Batches, Rooms, Time Slots, Qualifications, Teaching Requirements | Remediated via shared `ManagementPagePanel` |
| Conflict Analysis | Content-adaptive text card |
| Dashboard | Top-aligned stack; demand table adaptive (cap 8); chart size retained |
| Leaves / Substitutions / Reports | Compact placeholder content card; no fabricated Phase 6 features |
| Availability matrix | Unchanged (special grid) |
| Timetables generate / saved / grids | Unchanged special scrolling; shell no longer inflates other modules via CardLayout max |
| FlatLaf button styles | Untouched — no unsupported STYLE keys reintroduced |

---

## 4. Scrollbar behaviour

- Policies remain **AS_NEEDED** (vertical/horizontal where appropriate).
- Short content: preferred sizes shrink so primary workspace need not scroll.
- Large tables: bounded inner table scroll; actions remain immediately under the table viewport (always reachable without hunting below empty filler).
- Nested wheel passthrough and sidebar scroll preserved.
- Module-entry / tab-switch workspace scroll reset preserved.

**Automation limit:** native scrollbar *visibility* is environment-dependent; tests assert preferred dimensions and layout geometry on the EDT, not pixel-perfect bar presence.

---

## 5. Before / after

| Scenario | Before | After |
|---|---|---|
| Rooms · 8 rows | ~360px forced viewport + white filler; actions at bottom of stretched page | ~header + 8×rowHeight; actions directly under table; unused area is workspace grey |
| Conflict · complete valid preview | Tall empty CENTER pane | Compact card sized to text |
| Navigate short ↔ tall modules | Short modules inherit tall CardLayout preferred height | Visible-card preferred size only |

---

## 6. Regression tests

| Test | Coverage |
|---|---|
| `AdaptiveTableSupportTest` | 0/1/8/15/large row heights; model refresh; filter shrink |
| `AdaptiveTextSupportTest` | Wrap line count; short vs long preferred height |
| `VisibleCardPanelTest` | Preferred/minimum follow visible card |
| `ManagementPagePanelLayoutTest` | Row scaling, filter, `fillsViewportHeight` false, actions below table |
| `ConflictAnalysisPanelSyncTest` | Existing sync + compact complete-schedule height |
| Existing FlatLaf / viewport / workspace tests | Still green |

### Offline verify (agent, 2026-12-04)

```text
mvn clean verify
Tests run: 227, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS · ~50 s · exit 0
```

Prior FlatLaf-fix offline baseline was **219**; +8 layout tests → **227**.

`git --no-pager diff --check` → exit **0** (CRLF conversion warnings only).

No production `UnknownStyleException` introduced.

Live IT **not** re-run (operator authorization required). Prior accepted live evidence remains 40/40 on baseline **883**.

---

## 7. Manual GUI acceptance checklist

1. **Rooms** (≈8 rows): table hugs content; Add / Edit / Activate-Deactivate / Refresh sit immediately under the table; no large white void; workspace grey below the card.
2. **Departments / Faculty / other CRUD**: same compact behaviour; search filter shrinks height when rows disappear.
3. **Large list** (or many teaching requirements): table scrolls internally after the row cap; actions still under the table.
4. **Conflict Analysis** with a complete valid live preview: short card, no tall empty panel.
5. **Conflict Analysis** with long explanations (if available): grows then scrolls; window resize reflows wrap height.
6. **Dashboard**: KPIs and demand card compact; chart readable; no huge blank card interiors.
7. **Leaves / Substitutions / Reports**: compact placeholder cards only.
8. **Availability** and **Timetables**: grids still scroll usefully; controls reachable; saved retrieval / algorithm selection unchanged.
9. Module switch resets workspace scroll to top; sidebar still scrolls independently.
10. Primary / secondary / sidebar button contrast unchanged (FlatLaf styles intact).

**Operator result (2026-12-04):** Accepted — meets requirements; no further cosmetic development required.

---

## 8. Remaining limitations

- Preferred-size heuristics approximate wrap height; extremely exotic fonts/DPI may need a one-pixel visual tweak.
- Native scrollbar visibility not asserted in CI.
- Timetable generate text areas still use fixed row hints (special layout; not management-table rules).
- Phase 6 operational modules remain placeholders.
- Live integration evidence (257/257) predates these UI-only layout corrections; DB was not re-tested live after layout.

---

## 9. Database and scheduler isolation

- No schema, migration, seed, privilege, UNRELATED_COHOSTED_APP, or credential changes.
- Drafts **184 / 185 / 212** and solvers **109 / 110 / 155** untouched.
- Baselines **688 / 818 / 883** untouched.
- Scheduling algorithms and persistence unchanged.

---

## 10. Verdict

Included in Phase 5 official closure: **PHASE_5_OFFICIALLY_CLOSED_AND_COMMITTED**
