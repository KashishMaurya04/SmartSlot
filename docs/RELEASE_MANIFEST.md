# SmartSlot Release Manifest — Phase 8 Demonstration Freeze

**Freeze date:** 2026-12-05
**First demonstration:** 2026-12-07
**Version:** 0.1.0-SNAPSHOT (demonstration package label `phase82-final`)

## Preferred package

| Field | Value |
|---|---|
| Path | `dist\SmartSlot-0.1.0-SNAPSHOT-phase82-final\` |
| Launcher | `Start-SmartSlot.ps1` |
| Application JAR | `SmartSlot.jar` |
| SHA-256 | `776A5FCAC8BE9FC9C67AB2971D02B8AA134153EBE4F10D9209AFFB2D880419F6` |
| Main-Class | `com.smartslot.app.SmartSlotApplication` |
| JDK build spec | 21 |

## Package contents (accepted)

- `SmartSlot.jar` — shaded runtime (FlatLaf, MySQL Connector/J, JNA, PDFBox, SLF4J, embedded DejaVu fonts)
- `Start-SmartSlot.ps1` — `java -jar` launcher (no embedded passwords)
- `README.txt`
- `docs/` — installation, startup, demo script, readiness, backup, packaging guides (subset)
- `licenses/THIRD_PARTY_NOTICES.txt`
- `licenses/DejaVu-LICENSE.txt`

## Explicitly excluded from distribution

- `.env`, DPAPI blobs, `%LOCALAPPDATA%\SmartSlot`
- `_evidence/`, `_backups/`, database dumps
- Maven `target/` tree, source IDE configs
- UNRELATED_COHOSTED_APP or unrelated projects

## Rollback packages retained on disk (gitignored `dist/`)

| Label | Path |
|---|---|
| Phase 8.1 UI | `dist\SmartSlot-0.1.0-SNAPSHOT-phase81-ui-final\` |
| Phase 8.1 | `dist\SmartSlot-0.1.0-SNAPSHOT-phase81\` |
| Phase 8 | `dist\SmartSlot-0.1.0-SNAPSHOT-phase8-rollback\` |

## Automated acceptance snapshot

| Suite | Count | Notes |
|---|---|---|
| Offline Surefire (closure re-run) | 313/313 | 2026-12-05 |
| Managed Failsafe (Phase 8.2) | 44/44 | historical accepted; COMPARE_OK 883 |
| Combined | 357/357 | |

## Dataset snapshot

883 records / 16 tables · drafts 184, 185, 212 · solvers 109, 110, 155 · entries 189 · substitutions 0.

## Logical backup (gitignored)

| Field | Value |
|---|---|
| Path | `_backups\smartslot_db-logical-20261205-131055.sql` |
| SHA-256 | `cad680667b8257ef2907af2a0fa0bf36466713331270b1fc4b56378b3285eb4b` |
| Restore tested live | **No** (integrity hash verified only) |

## Source freeze anchor

| Item | Value |
|---|---|
| Parent (Phases 6–7) | `d685bc5` |
| Release commit | `99c5ce6` / `99c5ce694fc938e66ad71b54fbb11d6828c520d1` |
| Release message | `feat: finalize SmartSlot release packaging, reporting and demonstration readiness` |
| Docs follow-up | `1c476e9` — `docs: record final SmartSlot release closure and verification` |
| Branch | `main` |
| Remotes / push | none / not pushed |
| Post-commit Surefire | **313 / 313** |
| Post-commit DB verify | `VERIFY_OK demonstration_dataset=883` |
