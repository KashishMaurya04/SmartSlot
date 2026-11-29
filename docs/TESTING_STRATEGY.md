# SmartSlot — Testing Strategy

## Goals

Provide confidence that business rules, scheduling constraints, and security-sensitive behaviors work without harming UNRELATED_COHOSTED_APP or unrelated databases.

## Test Levels

| Level | Scope | Tools |
|---|---|---|
| Unit | Domain, scoring, constraints, config | JUnit 5 |
| Integration | DAO + smartslot_db only | JUnit + JDBC test config |
| Algorithm | Greedy/backtracking on fixtures | JUnit |
| UI | Critical flows smoke | Manual + limited automated later |
| System / UAT | Admin scenarios | Checklist |
| Regression | Prior bugs | JUnit suite in CI-like local runs |
| Performance | Solver timing on seed sizes | Timed tests / manual |

## Phase 1 Coverage

- `AppConfig` defaults and JDBC URL safety properties
- No GUI tests that open windows in Surefire
- No live DB required

## Constraint Validation Testing

- Each hard constraint: positive pass + negative violation
- Multi-period lab crossing day/break → fail
- Double booking faculty/batch/room → fail

## Algorithm Testing

- Deterministic fixtures with known complete schedule
- Over-constrained fixture expecting partial + explanations
- Timeout/cancel paths return correct status enums
- Never assert “proven infeasible” on timeout

## Explanation & Repair Testing

- Explanation constraintId matches failed evaluator
- Repair candidates filtered by hard constraints
- Ranking stable for fixed seeds/weights

## Quality Scoring Testing

- Component bounds 0–100
- Invalid timetable not accepted as high-quality feasible
- Empty/partial edge cases

## Concurrency Testing

- Parallel solvers do not share mutable state
- Cancellation stops work cooperatively

## Authentication Testing

- Correct password succeeds; wrong fails
- Hash verification constant-time path covered
- Session required for protected operations

## Database Testing Rules

- Use only `smartslot_db`
- Prefer transactional tests with rollback
- Never point tests at UNRELATED_COHOSTED_APP schemas
- Credentials from env / test-only local config ignored by Git

## UI Testing

- Manual scripts per phase acceptance
- Verify EDT non-blocking during generation

## Requirements Traceability

Map FR/NFR IDs from `SRS.md` to test classes as features are implemented. Update this matrix each phase in `PROJECT_STATUS.md`.

## Representative Cases

| Case | Type | Expected |
|---|---|---|
| Valid lecture assignment | Positive | Accepted |
| Faculty double book | Negative | HC-FAC-BUSY |
| Lab needs 2 consecutive, only 1 free | Boundary | Unscheduled + explanation |
| Zero rooms of required type | Negative | Unscheduled |
| Quality with all prefs missing | Boundary | Weights redistribute / documented default |
