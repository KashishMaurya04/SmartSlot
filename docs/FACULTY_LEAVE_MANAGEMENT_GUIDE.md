# Faculty Leave Management Guide (Operator)

## Access

**Management → Faculty Leaves** (Administrator session required).

## Workflow

1. **Create leave** — status starts `PENDING`; specify faculty, date range, type (`FULL_DAY`, `PARTIAL_DAY`, etc.), optional slot bounds for partial leave, reason.
2. **Edit** — only while `PENDING`.
3. **Approve** — moves to `APPROVED`; overlap with other approved leaves for same faculty is rejected.
4. **Reject** — from `PENDING`.
5. **Cancel** — from `PENDING`.

Approved leaves feed substitution impact analysis and substitute eligibility checks.

## Impact preview

From a selected **approved** leave, use **Analyze impact** (background worker):

- Resolves timetable source: **ACTIVE** operational timetable when present, else explicit draft (**simulation**).
- Shows `LeaveImpactReport` summary (`SubstitutionService.formatImpactSummary`).

Simulation drafts display analysis-only messaging; operational mode is required for persistent substitution records.

## Data rules (service-enforced)

- Faculty must exist and be active at save time.
- Partial leave requires valid start/end `time_slot_id` references.
- Approved overlapping leaves blocked.

## Related UI

**Management → Substitutions** — candidate search and substitution lifecycle (see `docs/SUBSTITUTION_ENGINE_DESIGN.md`).

## Schema reference

Table `faculty_leaves` (V001). No Phase 6 migration.