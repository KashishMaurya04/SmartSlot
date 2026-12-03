# Phase 4 — Implementation Report

**Date:** 2026-12-02  
**Scope:** Stages 4A–4H — Academic data management and scheduling configuration  
**Starting checkpoint:** `61bfb76589d4403a38177f847088ea7305750b73`  
**Status:** Implementation + targeted completion + **final GUI remediation** COMPLETED offline. Live db-it / manual GUI PENDING. **No Phase 4 Git commit yet.** See `PHASE_4_TARGETED_COMPLETION_REPORT.md` and `PHASE_4_FINAL_REMEDIATION_REPORT.md`.

## Executive summary

Phase 4 replaces academic management placeholders with database-connected administrator modules for terms, departments, faculty, subjects, batches, rooms, time slots, qualifications, availability and teaching requirements. Services enforce validation, dependency protection and session authorization. UI runs JDBC work off the EDT. Scheduling algorithms remain Phase 5.

## Stage status

| Stage | Status |
|---|---|
| 4A Preflight / reusable CRUD chrome | COMPLETED |
| 4B Terms + departments | COMPLETED |
| 4C Faculty, subjects, batches | COMPLETED |
| 4D Rooms + time slots | COMPLETED |
| 4E Qualifications | COMPLETED |
| 4F Availability matrix | COMPLETED + remediations (AsyncUi busy nested-load fix; dynamic period columns) |
| 4G Teaching requirements + readiness | COMPLETED |
| 4H Tests + documentation | COMPLETED (offline); live PENDING |

## Architecture

```text
Swing management panels → DesktopApplicationController / AsyncUi
    → AcademicServices (*Service)
    → JDBC DAOs + TransactionManager
    → smartslot_db
```

Composition: `ApplicationContext` → `AcademicServices` → `AcademicModuleFactory` → `MainShellFrame` cards.

## Key behaviours

- Prefer deactivation over deletion; qualifications may be removed with dependency checks.
- Missing faculty availability = unavailable.
- Flexible teaching requirement = `assigned_faculty_id` NULL.
- Assigned faculty must be qualified and active.
- Application-level single ACTIVE term enforcement (`FOR UPDATE`).
- Time-slot overlap uses half-open `[start, end)`; adjacency requires clock continuity.
- Ended ACTIVE terms: configuration allowed with calendar warning; CLOSED terms read-only.
- ADR-025 preserved; no schema/MySQL privilege changes.

## Dataset verification

- Mode A (reference): strict Phase 3 baseline **688 / users=1**.
- Mode B (managed): documented separately; must not auto-activate from mismatched counts.
- Live fixtures must remain rollback/temporary; do not permanently alter seed data without authorization.

## Limitations

- Live Failsafe Phase 4 CRUD ITs not expanded in this pass beyond existing 26 (offline unit coverage added).
- Manual GUI acceptance pending operator.
- Concurrency of single-ACTIVE term / overlap locks is application-scoped, not a DB uniqueness guarantee for ACTIVE status.
- Direct SQL still bypasses Java validation (including ADR-025 composite FK limitation).
