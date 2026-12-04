# Phase 6 — Operator Managed IT Procedure (883 demonstration baseline)

**Do not execute from agent sessions without operator approval.** Commands are for credential-configured PowerShell on the operator machine. **No passwords in chat or docs.**

Same safety model as Phase 5; Phase 6 adds features but **no schema migration** — post-run dataset should still verify as **883**.

| Baseline | Total | Notes |
|---|---:|---|
| Strict reference | **688** | Unchanged; reference-mode IT only |
| Historical demonstration | **818** | Evidence constant |
| **Current demonstration** | **883** | Drafts **184 / 185 / 212**; solvers **109 / 110 / 155** |

Store audit files under `_evidence/` (gitignored). **Never** under `target/` — `ManagedDatasetAudit` capture refuses `/target/` paths.

---

## Safety stops

Stop if: env missing · health fail · verify ≠ 883 · drafts/solvers/link metadata missing · compare mismatch.

If managed IT fails, **still** run after-capture + integrity check + compare + final verify.

---

## 0 — Config + evidence directory

`ManagedDatasetAudit` and Failsafe (`IntegrationDbSupport`) resolve configuration like the desktop app: **explicit `SMARTSLOT_DB_*` if any are set**, otherwise **`%LOCALAPPDATA%\SmartSlot` DPAPI store**. Incomplete explicit env does not fall back. Do not paste passwords into chat.

```powershell
cd <SmartSlot-repo-root>
Write-Output "URL_SET=$([bool]$env:SMARTSLOT_DB_URL); USER=$env:SMARTSLOT_DB_USER; PWD_SET=$(-not [string]::IsNullOrEmpty($env:SMARTSLOT_DB_PASSWORD)); URL_OK=$($env:SMARTSLOT_DB_URL -like '*smartslot_db*')"
Write-Output "LOCAL_SETTINGS=$(Test-Path $env:LOCALAPPDATA\SmartSlot\database-settings.json)"
# Prefer local DPAPI for day-to-day; for Failsafe IT you may still set SMARTSLOT_DB_* in this shell only.
$stamp = Get-Date -Format "yyyyMMdd-HHmmss"
$ev = "<SmartSlot-repo-root>\_evidence\phase6-883-$stamp"
New-Item -ItemType Directory -Force -Path $ev | Out-Null
Write-Output "EVIDENCE_DIR=$ev"
```

---

## 1 — Offline build

```powershell
mvn clean verify
echo EXIT=$LASTEXITCODE
```

Record Surefire summary from Maven output (exact count — do not assume a fixed number).

---

## 2 — Read-only baseline verification (883)

```powershell
mvn -q -DskipTests package exec:java "-Dexec.mainClass=com.smartslot.tools.ManagedDatasetAudit" "-Dsmartslot.audit.mode=verify"
echo EXIT=$LASTEXITCODE
```

Expect:

- `VERIFY_OK demonstration_dataset=883`
- `strict_reference_baseline_unchanged=688`
- Drafts 184 / 185 / 212 · solvers 109 / 110 / 155
- Exit `0`

---

## 3 — Before-test fingerprint capture

```powershell
mvn -q exec:java "-Dexec.mainClass=com.smartslot.tools.ManagedDatasetAudit" "-Dsmartslot.audit.mode=capture" "-Dsmartslot.audit.out=$ev\before.txt"
echo EXIT=$LASTEXITCODE
Get-FileHash "$ev\before.txt" -Algorithm SHA256
```

Expect: `CAPTURE_OK`, `total=883`, `fingerprint_tables=16`, exit `0`.

---

## 4 — Safe backup of before-file

```powershell
Copy-Item "$ev\before.txt" "$ev\before.backup.txt"
Get-FileHash "$ev\before.txt","$ev\before.backup.txt" -Algorithm SHA256
```

Fix path if needed: `"$ev\before.backup.txt"`. Expect identical SHA-256.

---

## 5 — Full managed integration tests

```powershell
mvn -Pdb-it clean verify "-Dsmartslot.it.dataset=managed" "-Dsmartslot.it.dataset.confirm=I_CONFIRM_MANAGED_DATASET"
echo EXIT=$LASTEXITCODE
```

Record Surefire + Failsafe summaries. **Continue even if this fails.**

Integration tests use rollback; legitimate **883** rows must not be committed away.

---

## 6 — After-test capture (always)

```powershell
mvn -q exec:java "-Dexec.mainClass=com.smartslot.tools.ManagedDatasetAudit" "-Dsmartslot.audit.mode=capture" "-Dsmartslot.audit.out=$ev\after.txt"
echo EXIT=$LASTEXITCODE
```

---

## 7 — Restore/verify before-file integrity

```powershell
$h1 = (Get-FileHash "$ev\before.txt" -Algorithm SHA256).Hash
$h2 = (Get-FileHash "$ev\before.backup.txt" -Algorithm SHA256).Hash
Write-Output "BEFORE_FILE_INTEGRITY_OK=$($h1 -eq $h2)"
if ($h1 -ne $h2) { Copy-Item -Force "$ev\before.backup.txt" "$ev\before.txt"; Write-Output "RESTORED_BEFORE_FROM_BACKUP" }
```

---

## 8 — Compare before vs after

```powershell
mvn -q exec:java "-Dexec.mainClass=com.smartslot.tools.ManagedDatasetAudit" "-Dsmartslot.audit.mode=compare" "-Dsmartslot.audit.before=$ev\before.txt" "-Dsmartslot.audit.after=$ev\after.txt"
echo EXIT=$LASTEXITCODE
```

Expect: `COMPARE_OK counts_and_fingerprints_unchanged=true`.

---

## 9 — Final verify

```powershell
mvn -q -DskipTests package exec:java "-Dexec.mainClass=com.smartslot.tools.ManagedDatasetAudit" "-Dsmartslot.audit.mode=verify"
echo EXIT=$LASTEXITCODE
```

---

## Return to agent

Provide: exit codes for steps 1–9, Maven summaries, `COMPARE_OK` status, `EVIDENCE_DIR` path. No credentials.

## Infrastructure references

- `IntegrationDbSupport.assertSafeDatabase` / `assertBaselineUnchanged` — mode-aware via `DatasetModeContext`
- `ManagedDatasetAudit` — verify / capture / compare outside `mvn clean`
- Failsafe property forward: `-Dsmartslot.it.dataset=managed` and `-Dsmartslot.it.dataset.confirm=I_CONFIRM_MANAGED_DATASET`