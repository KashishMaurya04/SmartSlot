# SmartSlot — Project Specification

## Project Title

SmartSlot — Explainable Academic Scheduling Engine

## Abstract

SmartSlot is a desktop academic timetable scheduling system that generates conflict-aware weekly schedules, explains constraint violations in understandable language, and recommends ranked repairs. It uses constraint satisfaction, deterministic greedy heuristics, bounded backtracking, and quality scoring rather than machine learning or generative AI.

## Problem Statement

Institutions preparing timetables manually must simultaneously satisfy faculty availability and qualifications, room and laboratory constraints, batch schedules, weekly teaching loads, and institutional preferences. Manual processes are slow, error-prone, and rarely explain why a conflict occurred or how to resolve it.

## Existing System Limitations

Typical timetable tools either:

- Act as static editors without automated conflict reasoning.
- Produce schedules without human-readable explanations.
- Offer limited repair guidance when generation fails.
- Lack transparent comparison between alternative algorithms.

## Proposed System

SmartSlot provides:

1. Automatic timetable generation under hard constraints.
2. Structured conflict detection and explanation.
3. Ranked repair suggestions that remain hard-constraint valid.
4. Timetable quality evaluation (0–100 soft metrics, separate feasibility).
5. Substitute faculty identification for leave scenarios.
6. Parallel comparison of scheduling algorithms (P1).

## Project Objectives

- Reduce manual timetable preparation effort.
- Enforce hard academic scheduling constraints consistently.
- Make failures explainable to administrators.
- Provide measurable timetable quality feedback.
- Remain implementable and demonstrable by an individual MCA student in 3–4 weeks.

## Project Scope

**In scope:** Administrator desktop application for academic master data, timetable generation, explanation, repairs, quality scoring, and (later) substitutes/algorithm comparison.

**Out of scope:** Cloud hosting, web SPA clients, ML training pipelines, multi-tenant SaaS, automatic modification of other institutions’ systems, UNRELATED_COHOSTED_APP integration.

## Target Users

- Academic administrators / timetable officers (primary).
- Optional future roles (P2): department viewers with restricted access.

## Core Features (P0)

Authentication, departments, faculty, subjects, batches, rooms, time slots, availability, qualifications, teaching requirements, greedy generation, conflict explanation, ranked repairs, quality evaluation, timetable views.

## Advanced Features (P1)

Bounded backtracking, parallel algorithm comparison, leave management, substitute finder, CSV import/export, regeneration/manual adjustments, printable view.

## Optional Features (P2)

Simulated Annealing, undo/redo, version snapshots, extended RBAC, exam seating, advanced analytics.

## Technology Stack

Java 21, Swing, FlatLaf, MySQL, JDBC, Maven, JUnit 5, SLF4J, Git, Cursor IDE.

## Expected Outcomes

- Working desktop MVP with explainable scheduling.
- Documented architecture, SRS, database and algorithm designs.
- Demonstrable viva artifacts and test evidence.

## Project Limitations

- Single-institution, single-admin focus in MVP.
- Heuristic solvers may return partial schedules; greedy is not optimal.
- Bounded backtracking timeouts do not prove infeasibility.
- Local MySQL deployment assumed.

## Academic Relevance

Demonstrates software engineering (layered architecture, testing, security), algorithms (CSP/heuristics), databases (normalized schema, integrity), and HCI (desktop UX with FlatLaf).

## Acceptance Criteria (Project Level)

- P0 features implemented and demoable.
- Hard constraints never intentionally violated in accepted solutions.
- Explanations map to evaluated constraints.
- Runtime DB user is least-privilege; no secrets in Git.
- Documentation matches implemented behavior.
