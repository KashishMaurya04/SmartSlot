# Phase 5 — Operator Managed IT Procedure (883 demonstration baseline)

Run in your **credential-configured PowerShell**. Do not paste passwords into chat.

| Baseline | Total | Notes |
|---|---:|---|
| Strict reference | **688** | Unchanged; reference-mode IT only |
| Historical demonstration | **818** | Drafts 184/185; retained as evidence constant |
| **Current demonstration** | **883** | Drafts **184 / 185 / 212**; solvers **109 / 110 / 155** |

Store audit files under `_evidence/` (gitignored). **Never** under `target/` — `mvn clean` would delete them. `ManagedDatasetAudit` capture mode refuses paths containing `/target/`.

---

## Safety stops

Stop if: env missing · health fail · verify ≠ 883 · drafts/solvers/link metadata missing · compare mismatch.

If managed IT fails, **still** run after-capture + integrity check + compare + final verify.

---

## 0 — Env + evidence directory

```powershell
cd <SmartSlot-repo-root>
Write-Output "URL_SET=$([bool]$env:SMARTSLOT_DB_URL); USER=$env:SMARTSLOT_DB_USER; PWD_SET=$(-not [string]::IsNullOrEmpty($env:SMARTSLOT_DB_PASSWORD)); URL_OK=$($env:SMARTSLOT_DB_URL -like '*smartslot_db*')"
$stamp = Get-Date -Format "yyyyMMdd-HHmmss"
$ev = "<SmartSlot-repo-root>\_evidence\final-883-$stamp"
New-Item -ItemType Directory -Force -Path $ev | Out-Null
Write-Output "EVIDENCE_DIR=$ev"
```

---

## 1 — Offline build

```powershell
mvn clean verify
echo EXIT=$LASTEXITCODE
```

Expect: `BUILD SUCCESS` and offline suite green (preparation baseline: **214+** tests; see final report for exact count).

---

## 2 — Read-only baseline verification (883)

```powershell
mvn -q exec:java "-Dexec.mainClass=com.smartslot.tools.ManagedDatasetAudit" "-Dsmartslot.audit.mode=verify"
echo EXIT=$LASTEXITCODE
```

Expect:

- `VERIFY_OK demonstration_dataset=883`
- `strict_reference_baseline_unchanged=688`
- `historical_demo_818_preserved_constant=818`
- Drafts 184 / 185 / 212 all `DRAFT`; links OK (Backtracking 70.14×2, Greedy 74.67; 58/58 sessions; 63 periods each)
- Solvers 109 / 110 / 155 present
- Exit `0`

---

## 3 — Before-test fingerprint capture (outside target)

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

Expect identical SHA-256 for both files.

---

## 5 — Full managed integration tests

```powershell
mvn -Pdb-it clean verify "-Dsmartslot.it.dataset=managed" "-Dsmartslot.it.dataset.confirm=I_CONFIRM_MANAGED_DATASET"
echo EXIT=$LASTEXITCODE
```

Record Surefire + Failsafe summaries. **Continue even if this fails.**

Fixtures remain rollback-only; legitimate 883 rows must not be committed away.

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
mvn -q exec:java "-Dexec.mainClass=com.smartslot.tools.ManagedDatasetAudit" "-Dsmartslot.audit.mode=verify"
echo EXIT=$LASTEXITCODE
```

Expect again: `VERIFY_OK demonstration_dataset=883`.

---

## Return to the agent

Provide: exit codes for steps 1–9, Maven Surefire/Failsafe summaries, `COMPARE_OK` / mismatches, and `EVIDENCE_DIR` (files are credential-safe; do not paste passwords).
