# Phase 6 Demonstration Guide

**Audience:** viva / stakeholder demo on **883** demonstration dataset
**Prerequisite:** Phase 5 timetabling flow working; Administrator logged in

## Suggested narrative (≈15–20 min)

### 1. Baseline scheduling (Phase 5 recap) — 3 min

- **Timetables** → select reference term → Generate / Compare (sequential).
- Show quality breakdown, conflict explanations, saved draft list (184/185/212 untouched).

### 2. Parallel & optimization (6C) — 4 min

- Enable **Run algorithms in parallel** → Compare; note wall-clock vs sequential (typical).
- Toggle **Quality-aware candidate ordering** → re-run; explain optional soft heuristic (default off = Phase 5 parity).
- On a **complete valid** result, **Optimize selected** → show delta or honest no-improvement message.

### 3. Conflict intelligence (6A) — 4 min

- **Conflict Analysis** tab → switch to **Demonstration** source.
- Prefer **`REPAIRABLE_ROOM_CLASH`** first: isolated room double-booking with a known alternate room; show human-readable diagnosis → **Find ranked repairs** → **Simulate** → **Discard**.
- Optionally show **`FACULTY_CLASH`** as a multi-violation case (may honestly return no single-focus repair within budget).
- Show **`UNSCHEDULED_NO_FACULTY`** as the honest no-feasible-repair control.
- On a complete live schedule: confirm compact “no conflict list needed” empty state (lists hidden).

### 4. Faculty leave & substitution (6B) — 5 min

- **Management → Faculty Leaves** → compact table; Full day / Partial day and status labels; tooltip for full reason.
- Preview impact — note **OPERATIONAL** vs **DRAFT SIMULATION** prefix.
- **Management → Substitutions** — on entry, approved leaves and drafts must load (Refresh data if needed after Dashboard term selection).
- Confirm **Timetable source** and **Draft timetable** appear on their own control row beneath leave/date (not missing/clipped).
- For viva ranking: set source to **Demonstration scenario** → **Leave with eligible substitutes** → Analyze → select session → show ranked eligible + rejection reasons (banner: in-memory only).
- Also show **no eligible** and **zero affected** demo scenarios as distinct honest outcomes.
- Live draft simulation may legitimately show zero impact (operator MySQL empty-set evidence against drafts 184/185/212).
- Conflict Analysis: `REPAIRABLE_ROOM_CLASH` → readable repair labels / quality N/A handling → Simulate → Discard.

### 5. Honest limitations — 2 min

- Repairs and some sub flows are simulation-first / bounded search.
- Activation lineage, SA, PDF reports deferred (Phase 7+).

## Do not demo live

- Dropping database tables or switching to UNRELATED_COHOSTED_APP
- Claiming optimality from heuristics
- Fabricated test counts — cite Maven output if asked

## Evidence to prepare

- Screenshot: parallel compare + optimize report
- Screenshot: ranked repair simulate
- Screenshot: substitute eligible/rejected tables
- Optional: `_evidence/` managed IT compare file paths (no credentials)