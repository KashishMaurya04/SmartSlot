# SmartSlot — Testing and Validation Report

**Phase 8 note:** Historical Phase 6/7 acceptance is treated as accepted evidence. Phase 8 adds packaging/backup documentation tests via `mvn clean verify` (offline) and distribution inspection — **not** a fresh managed Failsafe campaign unless packaging changes materially affect DB behavior (they do not).

---

## Accepted historical baselines (Phases 6–7)

| Suite | Result | Context |
|---|---|---|
| Offline Surefire | **290 / 290** | Failures 0, Errors 0, Skipped 0 |
| Managed Failsafe (`-Pdb-it`) | **40 / 40** | Live MySQL, rollback isolation |
| Combined | **330 / 330** | Accepted 2026-12-05 |
| Dataset | **883** rows / **16** tables | `COMPARE_OK` counts + fingerprints |
| Drafts / solvers | 184, 185, 212 / 109, 110, 155 | Linked COMPLETE runs |
| Substitutions persisted | **0** | Expected for demo dataset |

Evidence directory (gitignored): `_evidence/phase7-883-20261205-011855/`.

---

## Unit testing

JUnit 5 covers domain validation, scheduling heuristics, constraint checks, quality scoring, repair presentation, substitute ranking/demo fixtures, config resolver behavior, password hashing utilities, and related pure-Java logic. Surefire excludes `*IT` / `it` packages.

## Integration testing

Failsafe under profile `-Pdb-it` exercises JDBC DAOs and service flows against live `smartslot_db` with managed authorization flags and transaction rollback. Config resolution uses `AppConfigResolver` (DPAPI when env unset).

## GUI acceptance

Operator Phase 6 demonstration GUI acceptance recorded 2026-12-05 (startup, substitute demos, repair what-if). Phase 8 packaged JAR GUI acceptance remains an **operator** checklist item.

## Security testing

- No passwords in source/logs/commits (policy + review).
- PBKDF2 hashing unit coverage.
- DPAPI local store behavior covered at unit/config level; secrets never packaged in `dist/`.
- Distribution scan refuses `.env`, `.sql`, DPAPI-like names.

## Transaction rollback

Managed ITs rely on rollback so demonstration fingerprints remain stable (`COMPARE_OK`).

## Database fingerprint verification

`ManagedDatasetAudit` verify/compare modes confirm counts and covered fingerprints. Phase 8 re-ran read-only **verify** → `VERIFY_OK demonstration_dataset=883` before logical backup.

## Constraint testing

Hard/soft constraint catalog exercised via scheduler unit tests and conflict scenarios (`CONFLICT_TEST_SCENARIOS.md`, scheduling tests).

## Negative scenarios

Invalid login, incomplete config, expired-term purpose gating, empty candidate sets, cancel/timeout paths, no-eligible substitute explanations.

## Regression testing

`mvn clean verify` is the offline regression gate. Do not report green without executing.

## Explicit coverage gap

**Absence of dedicated Phase 6 operational substitution-persistence Failsafe coverage:** operational substitute persistence via GUI/service may exist in code paths, but Phase 7/8 **do not** claim a dedicated live IT proving end-to-end persisted substitutions on the demonstration dataset (persisted substitutions remain **0**). Demonstration scenarios are in-memory by design.

---

## Phase 8 packaging verification

| Check | Expected |
|---|---|
| `mvn clean verify` | Offline Surefire green |
| Shaded JAR / assemble | No secrets in `dist/` |

## Phase 8.1 reporting verification (executed 2026-12-05)

| Check | Result |
|---|---|
| Offline Surefire | **304 / 304** |
| Managed Failsafe | **42 / 42** (includes `Phase81ReportingIT`) |
| Combined | **346** |
| COMPARE | `COMPARE_OK counts_and_fingerprints_unchanged=true` |
| Final verify | **883** |

Physical printer hardware verification remains operator-pending.
