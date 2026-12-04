# Timetable User Guide (Phase 5 MVP)

## Open the module

1. Sign in as administrator.
2. Navigate to **Timetables**.
3. Use the tabs **Generate Timetable** and **Saved Timetables**.
4. (Optional) Open **Conflict analysis** after a generation run.

## Generate a preview

1. Select the academic term.
2. Select scheduling purpose (human-readable labels):
   - **Current term draft** — while the term calendar is still open
   - **Expired-term demonstration** — after the end date (requires acknowledgement)
   - **Future planning** — planned/future context
3. Choose **Greedy** or **Backtracking**, or click **Compare Algorithms**.
4. Click **Generate Timetable**. Work runs off the UI thread; use **Cancel** to stop cooperatively.
5. Review outcome, completeness, quality, and the weekly grid.
6. After **Compare Algorithms**, explicitly select **Use Greedy result** or **Use Backtracking result** before saving. Backtracking is not automatically higher quality than Greedy.

## Views

Use the grid view selector:

- Batch view
- Faculty view
- Classroom view
- Laboratory view

Status text separates **global** scheduled periods from **selected-resource** period counts. Hover cells for full subject, faculty, batch, and room details. Theory vs laboratory sessions are tagged `THY` / `LAB`. Lunch gaps appear as a lunch row when detected.

## Saved Timetables (read-only)

1. Open the **Saved Timetables** tab (heading and controls should appear at the top of the workspace).
2. Choose the academic term. The term field uses flexible width; **Refresh** and **Open / View** stay visible on the right (they wrap cleanly on narrower windows).
3. The saved list stays compact for a small number of drafts and scrolls inside a bounded viewport when there are more rows.
4. Select a row → **Open / View**. Summary text appears directly under the list; the weekly grid sits in the lower split pane.
5. Algorithm names display as readable labels (Greedy / Backtracking). Created times use `yyyy-MM-dd HH:mm`; hover the cell or read the summary for the full value.
6. Status lines distinguish **global** persisted period/session totals from **selected-resource** filtered grid counts.
7. Historical drafts reopen after application restart without regenerating or writing new rows.
8. Missing solver metadata is shown as “not recorded”; quality breakdowns are not invented.

## Conflicts

Open **Conflict analysis** and click **Refresh from last run** to see explanations and suggested actions. Incomplete schedules are not shown as complete merely because existing cells are collision-free.

## Save Draft

**Save Draft** is enabled only for a complete, independently validated, **explicitly selected** result.

- Preview generation does **not** write to the database.
- Saving creates a new DRAFT version with a null parent and a matching `solver_runs` row.
- Accidental re-saves of the same content (same term, same allocations ignoring generated IDs) are rejected with a message and an option to open the existing draft.
- Application-level duplicate protection does not stop direct SQL inserts outside the app.

Operational activation is not available in Phase 5.
