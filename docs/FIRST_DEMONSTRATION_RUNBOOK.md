# First Demonstration Runbook — 7 December 2026

**Audience:** Operator
**Package:** `dist\SmartSlot-0.1.0-SNAPSHOT-phase82-final\`
**Dataset:** smartslot_db · **883** records · drafts 184 / 185 / 212

## Morning checks (15 minutes)

1. MySQL listening on 3306; service healthy.
2. Optional:
   `mvn -q -DskipTests exec:java "-Dexec.mainClass=com.smartslot.tools.ManagedDatasetAudit" "-Dsmartslot.audit.mode=verify"`
   Expect `VERIFY_OK demonstration_dataset=883`.
3. Launch packaged app:

```powershell
cd <SmartSlot-repo-root>\dist\SmartSlot-0.1.0-SNAPSHOT-phase82-final
.\Start-SmartSlot.ps1
```

4. Confirm admin login; working term **2026-2027 / Semester I**; drafts listed.
5. Keep open: this runbook, `FIRST_DEMONSTRATION_SCRIPT.md`, `DEMONSTRATION_FAILURE_RECOVERY_GUIDE.md`.

## Honesty framing (say early)

- Intelligence = constraints + heuristics + optimization — **not** ML/LLM.
- Drafts are **DRAFT**, not activated operational timetables.
- Historical Algorithm Performance ≠ current Conflict and Quality validation.
- Demonstration / draft simulation substitutions do **not** invent persisted operational rows.

## Suggested 10-minute path

| # | Show | Pass signal |
|---|---|---|
| 1 | Startup + login | Shell opens; DB connected |
| 2 | Dashboard / master data | Modules load |
| 3 | Timetable generation (or load Draft v3) | Completes or honest cancel/timeout |
| 4 | Greedy vs backtracking compare | Two results; no optimality claim |
| 5 | Quality score | 0–100 with context |
| 6 | Conflict Analysis what-if | Diagnosis + ranked repair; discard restores |
| 7 | Leaves / Demonstration substitute | Eligible or rejection reasons; no silent DB write |
| 8 | Reports: Timetable 212 | 63 teaching periods; DRAFT label |
| 9 | Reports: Conflict/Quality 212 | complete-and-valid; no false HC07 |
| 10 | Reports: Algorithm Performance | Run 155 historical COMPLETE / hard 0 / ~74.67 |
| 11 | Export PDF or CSV sample | Readable; cancel print OK |
| 12 | Logout / close | Clean exit |

## 5-minute fallback

Login → load Draft **212** → Conflict/Quality (valid) → Algorithm Performance (155) → one PDF export → close.

## Do not

- Activate timetables
- Change term end dates to bypass policy
- Re-run AdminBootstrap
- Persist demonstration fixtures as operational substitutions
- Drop/truncate/restore into the live demo DB mid-session
- Touch UNRELATED_COHOSTED_APP

## If something fails

Use `DEMONSTRATION_FAILURE_RECOVERY_GUIDE.md`. Prefer rollback package
`dist\SmartSlot-0.1.0-SNAPSHOT-phase81-ui-final\` only if `phase82-final` itself will not start.

Logical backup (restore **not** claimed tested live):

`_backups\smartslot_db-logical-20261205-131055.sql`
SHA-256 `cad680667b8257ef2907af2a0fa0bf36466713331270b1fc4b56378b3285eb4b`

## After demonstration

Record examiner questions. Lift freeze only by explicit decision before new feature work.
