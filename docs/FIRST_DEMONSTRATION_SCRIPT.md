# SmartSlot — First Demonstration Script

**Target date:** 7 December 2026
**Planning durations:** ~10 minutes primary; ~5 minutes fallback
**Adjust** to the professor’s actual slot.
**Safety:** Semester I ends 5 December 2026 — use demonstration/planning purposes; use existing drafts; do **not** change term dates; do **not** activate a timetable for presentation.

---

## 10-minute recommended script

| Min | Beat | Navigation / action | Expected result / talking point |
|---:|---|---|---|
| 0:00–0:40 | Introduction | Verbal | Problem: multi-constraint timetable construction; SmartSlot = CSP/heuristics, **not** ML |
| 0:40–1:10 | Secure startup | `dist\...\Start-SmartSlot.ps1` or project `Start-SmartSlot.ps1` | App launches without IDE/Maven; DPAPI config already saved |
| 1:10–1:40 | Admin login | Login form | Dashboard opens |
| 1:40–2:20 | Dashboard + master data | Shell → one academic module | KPIs + browsing terms/faculty/rooms |
| 2:20–2:50 | Database design | Verbal + optional ER slide from docs | **16** tables, FKs, term isolation, `smartslot_app` |
| 2:50–3:50 | Generation | Timetable → Greedy or BT; expired-term purpose if needed | Progress; COMPLETE/PARTIAL with honest status |
| 3:50–4:40 | Compare | Parallel/compare UI | Greedy vs BT metrics; no optimality claim |
| 4:40–5:00 | Quality | Result panel | Score 0–100 + factors |
| 5:00–5:30 | Saved drafts | Load **212** (or 184/185) | 63 periods-scale draft displays |
| 5:30–6:20 | Room double-book | Conflict Analysis | Clear room clash diagnosis |
| 6:20–7:00 | Ranked repairs | Repair list | Readable types + destinations |
| 7:00–7:40 | What-if | Simulate → Discard | Hard violations improve then restore |
| 7:40–8:20 | Leave impact | Leaves/Substitutions | Honest impact language |
| 8:20–9:10 | Eligible substitute | **Demonstration scenario** → eligible | Ranked candidate + factors; banner: no DB write |
| 9:10–9:40 | No eligible | Demonstration → no-eligible | Rejections with reasons |
| 9:10–9:35 | Reports | Reports → Timetable + Workload or Solver report; optional CSV/PDF | DRAFT labels; read-only; export works |
| 9:35–10:00 | Close | Verbal | Limits + future: activation, persistent repairs, SA |

**Priority if time slips:** startup → draft load → conflict+repair what-if → substitute demos → quality/compare.

---

## 5-minute fallback

1. Problem + not-ML (20s)
2. Launch + login (40s)
3. Load draft 212 (40s)
4. Conflict + ranked repair + simulate/discard (90s)
5. Demonstration eligible + no-eligible substitutes (90s)
6. Quality score + future work (40s)

---

## Exact honesty lines (use verbatim as needed)

- “Hard constraints are never intentionally violated; soft score is heuristic.”
- “Repairs are bounded what-if; we discard rather than activate.”
- “Demonstration substitutes are in-memory fixtures.”
- “Empty live leave impact can be legitimate data.”
- “We do not claim global optimality.”

---

## Academic-term safety (7 Dec)

- Prefer existing drafts 184/185/212.
- If generating: select supported demonstration/planning purpose.
- Do not edit term end date to “make it active.”
- Do not activate a timetable merely for show.
