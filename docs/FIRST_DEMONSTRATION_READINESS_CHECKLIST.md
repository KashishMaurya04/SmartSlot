# First Demonstration Readiness Checklist

**Date:** 2026-12-07
**Project:** SmartSlot — Explainable Academic Scheduling Engine
**Audience:** Operator / examiner demonstration

Use **draft simulation** and **Demonstration scenario** modes. Do **not** activate timetables, change academic term end dates, or persist demo fixtures.

---

## Pre-demo (day before or morning)

### Accepted engineering evidence (historical)

- [x] Managed live IT + `COMPARE_OK` on **883** (2026-12-05) — `PHASE_7_FINAL_LIVE_ACCEPTANCE_REPORT.md`
- [x] Offline Surefire **290/290** (Phase 7 acceptance)
- [x] Phase 8 packaging + Phase 8.1 Reports (see `PHASE_8_1_IMPLEMENTATION_REPORT.md`)
- [x] Phase 8.2 report correctness / PDF / UI (see `PHASE_8_2_FINAL_REPORT_CORRECTNESS_AND_PRESENTATION_REPORT.md`)
- [x] Phase 8 operator acceptance + freeze (see `PHASE_8_FINAL_CLOSURE_REPORT.md`, `RELEASE_FREEZE_POLICY.md`)
- [x] Preferred package: `dist\SmartSlot-0.1.0-SNAPSHOT-phase82-final\`
- [x] Prior UI package retained: `dist\SmartSlot-0.1.0-SNAPSHOT-phase81-ui-final\`
- [x] Prior 8.1 package retained: `dist\SmartSlot-0.1.0-SNAPSHOT-phase81\`
- [x] Rollback package: `dist\SmartSlot-0.1.0-SNAPSHOT-phase8-rollback\`
- [x] Phase 8 logical backup recorded under `_backups\` (gitignored; SHA-256 in backup guide)
- [x] Managed IT Phase 8.2: 313+44, `COMPARE_OK` **883**
- [x] Closure re-verify 2026-12-05: Surefire **313/313**; `VERIFY_OK` **883**; package SHA unchanged
- [x] Runbook: `FIRST_DEMONSTRATION_RUNBOOK.md`

### Operator machine checks (must re-confirm on demo morning)

- [ ] MySQL service running (`MySQL2610` or equivalent); port 3306 listening
- [ ] `%LOCALAPPDATA%\SmartSlot` DPAPI config already saved (or complete Database settings once)
- [ ] Prefer packaged launch dry-run:
  `cd <SmartSlot-repo-root>\dist\SmartSlot-0.1.0-SNAPSHOT-phase82-final` → `.\Start-SmartSlot.ps1`
- [ ] Optional development detect: `cd <SmartSlot-repo-root>` → `.\Start-SmartSlot.ps1 -DetectOnly`
- [ ] Optional read-only check:
  `mvn -q -DskipTests package exec:java "-Dexec.mainClass=com.smartslot.tools.ManagedDatasetAudit" "-Dsmartslot.audit.mode=verify"`
  Expect `VERIFY_OK demonstration_dataset=883`
- [ ] Confirm drafts **184 / 185 / 212** still listed after login
- [ ] Working term selected; if calendar ended, choose **EXPIRED_TERM_DEMONSTRATION** purpose when generating
- [ ] Skim `FIRST_DEMONSTRATION_SCRIPT.md` (10-min + 5-min fallback)
- [ ] Keep `DEMONSTRATION_FAILURE_RECOVERY_GUIDE.md` open on a second screen

---

## Demonstration sequence (aligned with Phase 8 script)

| # | Step | How | Pass criteria |
|---|---|---|---|
| 1 | Secure startup + admin login | Packaged or project launcher | Dashboard connected; no env vars required |
| 2 | Dashboard + master data | Shell navigation | KPIs load; academic modules open |
| 3 | Database overview | Verbal / docs ER | 16 tables; honesty on security |
| 4 | Timetable generation | Timetable module | Completes or honest timeout/cancel |
| 5 | Greedy vs backtracking | Compare UI | Both results; no optimality claim |
| 6 | Quality score | Result panel | Score 0–100 with context |
| 7 | Saved timetable retrieval | Load draft 184/185/212 | Entries display |
| 8 | Conflict detection | Conflict Analysis | Room double-booking diagnosed |
| 9 | Ranked repairs | Ranked list | Readable types; destinations |
| 10 | What-if + discard | Simulate → Discard | Hard violations can improve; original restored |
| 11 | Faculty leave impact | Leaves / Substitutions | Honest impact language |
| 12 | Positive substitute | **Demonstration** → eligible | Ranked eligible; no DB write banner |
| 13 | No-eligible explanation | Demonstration → no-eligible | Rejections with reasons |
| 14 | Logout / shutdown | Normal close | Clean exit |

---

## Talking points / honesty

- Intelligence = constraints + heuristics + optimization — **not** ML/LLM
- Demonstration fixtures are **in-memory**; banner states no DB writes
- Empty live leave×draft intersection is **legitimate**, not engine failure
- Repairs are **bounded what-if**; not persisted activation
- Expired terms: demonstration/planning only
- Packaged JAR does **not** contain credentials

---

## Do not during demo

- Activate a timetable
- Run AdminBootstrap
- Paste DB passwords into chat
- Touch UNRELATED_COHOSTED_APP or change MySQL privileges
- Claim joint multi-session substitute optimality
- Claim 883 fingerprint unchanged without fresh `COMPARE_OK`
- Disable security controls to “save” the demo

---

## Rollback / recovery

If login fails: **Database settings…** → Test → Save.
If UI stuck: close via window; relaunch packaged JAR or `.\Start-SmartSlot.ps1 -SkipBuild`.
Full matrix: `DEMONSTRATION_FAILURE_RECOVERY_GUIDE.md`.
