# Release Freeze Policy — First Demonstration

**Effective:** 2026-12-05
**Applies until:** first demonstration on **2026-12-07** (and immediately afterward unless explicitly lifted)

## Purpose

Protect the operator-accepted Phase 8 demonstration baseline (package `phase82-final`, dataset **883**) from non-essential churn.

## Frozen

- Timetable generation / repair / reporting behaviour accepted for demonstration
- Database schema, seeds, privileges, academic configuration
- Saved drafts 184 / 185 / 212 and solver runs 109 / 110 / 155
- Packaged JAR checksum `776A5FCAC8BE9FC9C67AB2971D02B8AA134153EBE4F10D9209AFFB2D880419F6` unless a critical defect forces a new candidate with renewed acceptance

## Allowed until demonstration (exceptional only)

1. Critical startup corrections (cannot launch / cannot connect with valid DPAPI config)
2. Data integrity corrections that prevent honest demonstration
3. Security corrections (credential exposure, auth bypass)
4. Demonstration-blocking defects confirmed by the operator
5. Documentation and presentation preparation (slides, runbook wording) that do **not** change product behaviour

Any allowed code change that touches JDBC, reporting calculations, or persistence requires:

- Offline `mvn clean verify`
- Read-only `VERIFY_OK` **883**
- Managed Failsafe + before/after fingerprint `COMPARE_OK` when behaviour could mutate data

## Deferred (do not start before demonstration)

- Timetable activation
- Persistent ranked-repair apply
- Simulated Annealing
- Undo / redo
- Additional RBAC
- Exam seating
- jpackage native installer
- Expanding operational substitute persistence into a newly claimed Failsafe-certified scope
- Changing academic term dates/statuses to bypass expired-term policy

## Operational substitute persistence

Simulation and Demonstration modes must remain non-persisting for demo fixtures.
Operational ACTIVE-mode writes remain available in code but are **outside** the fully live-tested acceptance claim (persisted substitutions on the demo dataset remain **0**). Prefer draft simulation / demonstration scenarios on 7 December.

## Package discipline

- Do **not** silently overwrite `dist\SmartSlot-0.1.0-SNAPSHOT-phase82-final\`
- If a rebuild is required, create a **new** labeled candidate, record SHA-256, and obtain renewed GUI acceptance when behaviour or presentation changed
- Keep prior rollback packages

## Git / secrets

- No commit of `.env`, DPAPI secrets, `_evidence/`, `_backups/`, `dist/`, `target/`
- No push or remote publish without separate operator approval
- Parent home Git and UNRELATED_COHOSTED_APP remain untouched

## Lift condition

Freeze lifts only by explicit operator decision after the demonstration (or after a documented emergency exception).
