# Substitution Engine Design (Package 6B)

## Scope

Support **leave-driven session coverage** on persisted timetable entries using existing V001 tables — with explicit separation between **operational** (ACTIVE timetable) and **simulation** (draft analysis).

## Core services

| Type | Responsibility |
|---|---|
| `LeaveImpactAnalyzer` | Map approved leave dates/slots → grouped `AffectedSession` rows |
| `SubstituteCandidateFinder` | Pure in-memory eligibility + ranking per session group |
| `SubstitutionService` | DB orchestration, guards, suggestion/accept flows |

## Finder input snapshot

`SubstituteCandidateFinder.FinderInput` bundles:

- Affected session + base timetable entries (for load/clash)
- Faculty roster, qualifications, availability rows
- Approved leaves, effective substitutions, slot map
- Absent faculty id + department (for same-department preference)

## Hard rejection reasons (examples)

- Absent or inactive faculty
- Missing subject qualification
- Availability gap for required slot ids
- Approved leave conflict on date
- Timetable clash / existing substitution clash
- Weekly `max_weekly_periods` would be exceeded

## Lab / multi-period policy

Affected lab blocks aggregate multiple `timetable_entries` sharing a session group. Substitutes must be feasible across **all** slot ids in the block — no per-period split across unrelated faculty.

## Persistence safeguards

- `isOperationalMode(termId)` — true only when `timetables.status = ACTIVE` exists for term.
- Operational writes require Administrator session (`SessionGuard`).
- Draft-only terms: impact + ranked candidates without implying production substitution commit.

## Status lifecycle

Uses `SubstitutionStatus` (e.g. `SUGGESTED`, `ACCEPTED`) — transitions enforced in `SubstitutionService` (see source for allowed paths).

## Related

- `docs/SUBSTITUTE_RANKING_MODEL.md`
- `docs/FACULTY_LEAVE_MANAGEMENT_GUIDE.md`
- **ADR-036** (`DECISION_LOG.md`)