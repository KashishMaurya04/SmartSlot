# First Demonstration Readiness Checklist

**Date:** 2026-12-07
**Project:** SmartSlot — Explainable Academic Scheduling Engine
**Audience:** Operator / examiner demonstration

Use **draft simulation** and **Demonstration scenario** modes. Do **not** activate timetables, change academic term end dates, or persist demo fixtures.

---

## Pre-demo (day before or morning)

- [x] Managed live IT + `COMPARE_OK` on **883** (2026-12-05) — see `PHASE_7_FINAL_LIVE_ACCEPTANCE_REPORT.md`
- [ ] MySQL service running (`MySQL2610` or equivalent); port 3306 listening
- [ ] `%LOCALAPPDATA%\SmartSlot` DPAPI config already saved (or complete Database settings once)
- [ ] Fresh PowerShell: `cd <SmartSlot-repo-root>` → `.\Start-SmartSlot.ps1 -DetectOnly` succeeds
- [ ] Optional read-only check:
  `mvn -q -DskipTests package exec:java "-Dexec.mainClass=com.smartslot.tools.ManagedDatasetAudit" "-Dsmartslot.audit.mode=verify"`
  Expect `VERIFY_OK demonstration_dataset=883`
- [ ] Confirm drafts **184 / 185 / 212** still listed after login
- [ ] Working term selected; if calendar ended, choose **EXPIRED_TERM_DEMONSTRATION** purpose when generating

---

## Demonstration sequence (12 steps)

| # | Step | How | Pass criteria |
|---|---|---|---|
| 1 | Secure startup + admin login | `.\Start-SmartSlot.ps1` | Dashboard connected; no env vars required |
| 2 | Dashboard + master data | Shell navigation | KPIs load; academic modules open |
| 3 | Timetable generation | Timetable module | Generate completes or honest timeout/cancel |
| 4 | Greedy vs backtracking | Parallel compare (if shown) or sequential runs | Both results visible; no optimality claim |
| 5 | Quality score | Result panel | Score 0–100 with explanation context |
| 6 | Saved timetable retrieval | Load draft 184/185/212 | Entries display; fingerprint/version labels sane |
| 7 | Conflict detection | Conflict Analysis + demo clash if needed | Room double-booking diagnosed |
| 8 | Ranked repairs | Ranked list | Readable types; destinations; no raw null quality |
| 9 | What-if + discard | Simulate → Discard | Hard violations can go 1→0; original restored |
| 10 | Faculty leave impact | Leaves / Substitutions | Impact language honest (live may be zero-impact) |
| 11 | Positive substitute | Substitutions → **Demonstration** → eligible scenario | **DEMO-ELIG** (or equivalent) ranked; workload shown |
| 12 | No-eligible explanation | Demonstration → no-eligible | Affected session exists; candidates rejected with reasons |

---

## Talking points / honesty

- Intelligence = constraints + heuristics + optimization — **not** ML/LLM
- Demonstration fixtures are **in-memory**; banner states no DB writes
- Empty live leave×draft intersection is **legitimate**, not engine failure
- Repairs are **bounded what-if**; not persisted activation
- Expired terms: demonstration/planning only

---

## Do not during demo

- Activate a timetable
- Run AdminBootstrap
- Paste DB passwords into chat
- Touch UNRELATED_COHOSTED_APP or change MySQL privileges
- Claim joint multi-session substitute optimality
- Claim 883 fingerprint unchanged without fresh `COMPARE_OK`

---

## Rollback / recovery

If login fails: **Database settings…** → Test → Save.
If UI stuck: close via window (application shutdown); relaunch `.\Start-SmartSlot.ps1 -SkipBuild`.
