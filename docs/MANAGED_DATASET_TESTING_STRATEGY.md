# Managed Dataset Testing Strategy

## Mode A — Accepted reference dataset

Strict Phase 3 post-bootstrap baseline:

- 16 tables, total **688**, users=1 legitimate ACTIVE ADMIN
- Exact per-table counts in `IntegrationDbSupport.PHASE3_POST_BOOTSTRAP_BASELINE`
- Smoke: `-Dsmartslot.smoke.mode=phase3-admin`

Use for demonstration integrity and Failsafe guards.

## Mode B — Managed academic dataset

Explicitly selected only when the operator authorizes a non-reference dataset.

### Exact selection (both properties required)

```powershell
mvn -Pdb-it verify `
  "-Dsmartslot.it.dataset=managed" `
  "-Dsmartslot.it.dataset.confirm=I_CONFIRM_MANAGED_DATASET"

mvn -q exec:java `
  "-Dexec.mainClass=com.smartslot.tools.ManagedDatasetVerifier" `
  "-Dsmartslot.it.dataset=managed" `
  "-Dsmartslot.it.dataset.confirm=I_CONFIRM_MANAGED_DATASET"
```

Default / omitted properties ⇒ **reference mode** only. Mismatched counts never auto-select managed mode.

Before tests (`ManagedDatasetSupport.capture`):

1. Validate DB identity (`smartslot_db` / `smartslot_app`)
2. Validate schema (16 tables)
3. Validate legitimate administrator
4. Reject leaked `it_*` fixtures
5. Capture counts + academic fingerprints + admin identity (never log password hashes)

After tests (`assertUnchanged`):

1. Compare counts **and** fingerprints (detects same-count rewrite)
2. Ensure administrator identity unchanged
3. Fail closed on drift

Mode B must **not** auto-activate merely because counts differ from 688.

## Fixture policy

Prefer rollback-only fixtures. Never TRUNCATE/DROP/broad DELETE. Never delete the administrator or seed academic rows.
