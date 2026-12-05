# SmartSlot — Demonstration Failure Recovery Guide

**Principle:** Recover honestly. Do not disable security, do not alter live academic data to hide problems, do not touch UNRELATED_COHOSTED_APP, do not activate timetables to “force” a demo.

---

## MySQL unavailable

**Symptoms:** Connection refused; startup health failure.
**Actions:** Confirm MySQL Windows service is running; port 3306 listening; retry launch. If service cannot start, switch to **offline verbal + docs** (architecture, algorithms, ER) and show packaged JAR presence — do not invent DB results.

## Database configuration failure

**Actions:** Login screen → **Database settings…** → correct URL/`smartslot_app` → **Test** → **Save**. Do not paste passwords into chat or slides. Do not copy another user’s DPAPI folder.

## Application startup failure

**Actions:** `java -version` (need 21); relaunch packaged `Start-SmartSlot.ps1`; if using development tree, `.\Start-SmartSlot.ps1 -DetectOnly` then `-SkipBuild` after a known-good package. Check console for actionable category messages (not raw secrets).

## Incorrect administrator credentials

**Actions:** Re-enter carefully. Do **not** run `AdminBootstrap` mid-demo. If account is truly unknown, stop and use documented read-only architecture discussion until credentials are recovered offline.

## Slow scheduling execution

**Actions:** Explain budgets/timeouts; show cancel; switch to **saved drafts 184/185/212** for grid and quality discussion; compare using already-persisted solver_run metadata.

## No eligible substitute

**Actions:** This can be a **successful** explainability demo — show rejection reasons. Prefer **Demonstration scenario → no-eligible** fixture for a guaranteed path.

## Expired academic term

**Actions:** Use demonstration/planning purpose; load existing drafts; do **not** change term end dates; do **not** activate.

## Missing ACTIVE timetable

**Actions:** Expected for draft-centric demo. Use DRAFT loaders; state activation is deferred. Do not activate merely for presentation.

## Unexpected UI issue

**Actions:** Navigate away/back; Refresh where available; close and relaunch with `-SkipBuild` / packaged JAR. Fallback to script sections that still work (draft load, viva diagrams). Never claim features that are not responding.
