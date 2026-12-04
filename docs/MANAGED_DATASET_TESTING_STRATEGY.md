# Managed Dataset Testing Strategy

## Purpose

Support Failsafe integration tests against either:

1. **Strict reference** — exact `AcceptedBaselines.PHASE3_POST_BOOTSTRAP` (**688** records; empty timetables / entries / solver_runs).
2. **Managed demonstration** — operator-authorized non-reference datasets. Failsafe **captures** live counts/fingerprints; it does not rewrite the strict 688 reference map.
   - Historical evidence: **818** (drafts 184/185).
   - Current operator demonstration: **883** (drafts 184/185/212; solvers 109/110/155) — enforced by `ManagedDatasetAudit` verify only.

Strict **688** remains the documented reference. Managed mode never activates from counts alone.

## Authorization properties

| Property | Required value |
|---|---|
| `-Dsmartslot.it.dataset` | `managed` |
| `-Dsmartslot.it.dataset.confirm` | `I_CONFIRM_MANAGED_DATASET` |

Both are forwarded into the Failsafe JVM via `pom.xml` `systemPropertyVariables` (`${smartslot.it.dataset}` / `${smartslot.it.dataset.confirm}`). Incomplete authorization fails closed.

## Shared mechanism

| Component | Role |
|---|---|
| `DatasetModeContext` | JVM-wide mode + immutable pre-test snapshot |
| `IntegrationDbSupport.assertSafeDatabase` | Suite entry → `DatasetModeContext.ensureInitialized` |
| `IntegrationDbSupport.assertBaselineUnchanged` | Post-test preservation against the **original** capture |
| `ManagedDatasetSupport` | Capture/compare counts + credential-safe fingerprints |
| `ManagedDatasetVerifier` | Lightweight CLI probe + property helpers |
| `ManagedDatasetAudit` | Operator verify/capture/compare outside Maven clean |

Managed baseline cannot be silently recaptured to hide drift: later guards compare against the first immutable snapshot.

## Fingerprint coverage (16 tables)

Credential-safe `COUNT` + `CRC32(CONCAT_WS(...))` aggregates.

**Excluded sensitive / volatile fields:** `users.password_hash`, free-text diagnostics, `config_snapshot_json`, `session_group_id` (entries use requirement/resource/slot/offset instead).

## Fixture safety

- Prefer `SharedRollbackConnectionProvider` / `runInRollback` (rollback before auto-commit restore; covers `AssertionError`).
- `TransactionManagerIT` committed department fixtures: test-owned codes only, cleanup in `finally`, never deletes timetables/entries/solver_runs.

## Operator independent audit

Keep before-test fingerprints under **`_evidence/`** (gitignored). Never under `target/` (Maven `clean` deletes `target`; capture mode refuses `/target/` paths). See `PHASE_5_OPERATOR_MANAGED_IT_PROCEDURE.md`.
