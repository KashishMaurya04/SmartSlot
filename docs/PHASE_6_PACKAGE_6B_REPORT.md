# Phase 6 — Package 6B Report (Faculty Leave & Substitution)

**Date:** 2026-12-04
**Baseline HEAD:** `63f2c187990928922b53e8932199032ef9e151b5`
**Schema:** V001 only (`faculty_leaves`, `substitutions` — no migration)

## Delivered

| Layer | Types |
|---|---|
| Service | `FacultyLeaveService` (PENDING create/edit; approve/reject/cancel) |
| Analysis | `LeaveImpactAnalyzer`, `AffectedSession`, `LeaveImpactReport` |
| Substitution | `SubstituteCandidateFinder`, `EligibleSubstitute`, `RejectedSubstitute`, `SubstituteSearchResult` |
| Orchestration | `SubstitutionService` — impact preview, candidate search, lifecycle with operational safeguards |
| UI | `FacultyLeaveManagementPanel`, `SubstitutionManagementPanel` |
| Wiring | `ApplicationContext`, `AcademicServices`, `AcademicModuleFactory` |
| DAO | existing `JdbcFacultyLeaveDao`, `JdbcSubstitutionDao` |

## Operational vs simulation

```mermaid
flowchart TB
  L[Approved leave] --> A[LeaveImpactAnalyzer]
  A --> S[SubstituteCandidateFinder]
  S --> U[SubstitutionManagementPanel]
  U --> SS[SubstitutionService]
  SS -->|OPERATIONAL_ACTIVE| DB[(substitutions)]
  SS -->|SIMULATION_DRAFT| MEM[Analysis only]
```

- `SubstitutionService.TimetableSource.OPERATIONAL_ACTIVE`: writes allowed when term has **ACTIVE** timetable (see `isOperationalMode`).
- `SIMULATION_DRAFT`: explicit draft timetable — ranking/impact without implying production commit.
- Partial-day / lab blocks: substitute must cover **all** periods in the affected contiguous block atomically.

## Leave lifecycle

| Status | Transitions |
|---|---|
| PENDING | create, update (pending only), cancel |
| APPROVED | approve from PENDING |
| REJECTED | reject from PENDING |
| CANCELLED | cancel from PENDING |

Overlap validation on approve; slot boundaries validated against `time_slots`.

## Offline tests (Package 6B)

| Class | `@Test` methods |
|---|:---:|
| `LeaveImpactAnalyzerTest` | 3 |
| `SubstituteCandidateFinderTest` | 4 |
| `FacultyLeaveServiceTest` | 1 |

Live DB substitution flows: **not executed by agent**.

## Deferred

- ACTIVE timetable activation policy (ADR-025 lineage)
- Reports/PDF module (placeholder remains)

## Gate

**IMPLEMENTED** — agent offline suite **245/245**. Managed IT and operator GUI walkthrough still pending.