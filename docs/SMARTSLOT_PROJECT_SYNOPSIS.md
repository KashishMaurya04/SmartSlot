# SmartSlot — Project Synopsis

**Title:** SmartSlot — Explainable Academic Scheduling Engine
**Type:** Individual MCA academic desktop application
**Stack:** Java 21, Swing, FlatLaf, MySQL, JDBC, Maven, JUnit 5
**Student / college / guide details:** *[OPERATOR TO CONFIRM — not invented]*

---

## Abstract

SmartSlot is a desktop academic scheduling system that generates weekly timetables under hard operational constraints, scores soft quality, explains conflicts in plain language, and ranks repair and substitute recommendations. Intelligence is implemented with constraint satisfaction, heuristics, and bounded search — not machine learning or large language models. The system uses a layered modular monolith (MVC + Service + DAO + independent scheduler) over a 16-table MySQL schema, with PBKDF2 authentication and Windows DPAPI-protected local database configuration for demonstration readiness.

---

## Problem statement

Institutions must assign faculty, rooms, and time slots to teaching requirements while avoiding double-bookings, respecting qualifications and availability, and balancing soft preferences such as gaps and load. Manual preparation is slow, brittle, and often fails to explain *why* a clash occurred or *how* to repair it.

---

## Motivation

Examiners and administrators need an auditable tool that:

1. Produces feasible draft timetables quickly.
2. Distinguishes hard feasibility from soft quality.
3. Explains conflicts and proposes ranked repairs.
4. Supports faculty leave impact and substitute ranking with transparent reasons.
5. Remains academically honest about algorithm limits (no false optimality claims).

---

## Objectives

- Capture academic master data and teaching demand.
- Generate draft timetables with greedy and bounded backtracking solvers.
- Validate schedules independently of the solver path.
- Score timetable quality (0–100) with explainable factors.
- Diagnose conflicts and rank repair candidates; support what-if simulation without silent persistence.
- Analyze leave impact and rank eligible substitutes (including demonstration fixtures).
- Compare algorithms and persist solver-run metadata for drafts.
- Secure login and local DB configuration suitable for Windows demonstration.

---

## Existing system limitations (manual / generic tools)

- Spreadsheets lack constraint engines and consistent conflict language.
- Commercial ERP modules may hide scoring logic and are heavy for MCA scope.
- Ad-hoc scripts rarely provide repair ranking, substitute explainability, or test evidence.

---

## Proposed system

A single-JVM Swing application with clear layer boundaries: UI never executes SQL; the scheduler never depends on Swing or JDBC; services orchestrate business rules; DAOs use prepared statements and try-with-resources. Persistence uses approved schema V001 (exactly 16 base tables) and runtime user `smartslot_app@localhost`.

---

## Project scope (demonstration)

**In scope:** Auth, academic CRUD, greedy/BT generation, quality, draft save/load, conflict diagnosis, ranked repairs (what-if), leave impact, substitute ranking (operational/draft sim/demo fixtures), parallel comparison, DPAPI startup, release packaging, documentation.

**Out of scope / deferred:** Timetable activation as production workflow, persistent repair apply, Simulated Annealing, Reports PDF, undo/redo, extra RBAC, exam seating, schema expansion.

---

## Technical innovations (relative to typical student CRUD apps)

- Independent scheduling engine with hard/soft constraint catalog.
- Independent post-solve validation and quality model.
- Explainable conflict and repair presentation.
- Deterministic substitute ranking with rejection reasons.
- Managed dataset fingerprint verification for demonstration integrity.
- Secure per-user DPAPI config without embedding secrets in distributions.

---

## Expected benefits

- Faster draft construction with transparent failure modes.
- Better teaching of CSP/heuristic concepts via a concrete product.
- Safer demonstration operations (expired-term policy, non-persisting what-if).

---

## Current limitations

- Draft-centric workflow; activation deferred.
- Repair recommendations are bounded what-if, not automatic commit.
- Live leave×draft intersections may be empty (legitimate data state).
- No dedicated Failsafe coverage claiming operational substitution persistence end-to-end.
- Not a proven global optimizer; timeouts yield honest partial/timeout statuses.

---

## Future enhancements

Activation with lineage, persistent repairs, richer operational leave/substitute workflows, Simulated Annealing, printable/PDF reports, undo/redo, additional roles, exam seating — only with separate approval and testing.
