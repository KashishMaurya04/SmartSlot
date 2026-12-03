# Scheduling Input Contract (Phase 5 readiness)

Phase 5 must load a consistent typed snapshot (existing `SchedulingSnapshotRepository.loadForTerm`).

## Inputs

- Selected academic term
- Active batches, subjects, faculty, rooms
- Faculty qualifications
- Ordered active teaching slots
- Faculty availability for the term
- Active teaching requirements

## Rules preserved by Phase 4

1. Missing availability row ⇒ unavailable.
2. Assigned faculty is mandatory when `assigned_faculty_id` is non-null.
3. Flexible faculty (`NULL`) must be chosen from qualified active faculty.
4. Room type and capacity must satisfy the requirement and batch strength.
5. Multi-period sessions need contiguous teaching slots: same weekday, consecutive period numbers, `prev.end == next.start`, both active teaching.
6. Faculty workload limits (`max_weekly_periods`) are soft readiness warnings when exceeded by mandatory assignments; NULL means unlimited.
7. Inactive entities must not be scheduled.
8. CLOSED terms are not eligible; ended ACTIVE terms may be simulated only with an ended-term warning.

Passing readiness checks does **not** prove a feasible timetable exists.

## Demonstration note (7 December 2026)

Semester I seed term ends **5 December 2026** while remaining `ACTIVE`. Phase 5 may run **explicitly labelled historical / planning simulation** against that ended ACTIVE term with the calendar ended-term warning visible. Do not treat such output as a current operational timetable. `CLOSED` terms stay ineligible unless a separately approved reopen policy exists.
