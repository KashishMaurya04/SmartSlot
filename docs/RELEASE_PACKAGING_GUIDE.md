# SmartSlot — Release Packaging Guide

**Phase:** 8A
**Audience:** Release engineer / operator
**Distribution style:** Shaded (uber) JAR + Windows PowerShell launcher
**jpackage:** Evaluated and deferred (adds JDK packaging complexity; not required for first demonstration)

---

## Packaging architecture

| Artifact | Role |
|---|---|
| `target/smartslot-0.1.0-SNAPSHOT.jar` | Thin JAR (classes only; development / Maven classpath) |
| `target/smartslot-0.1.0-SNAPSHOT-all.jar` | Shaded runnable JAR (runtime dependencies bundled) |
| `dist/SmartSlot-0.1.0-SNAPSHOT/` | Demonstration folder assembled from the shaded JAR |

**Entry point:** `com.smartslot.app.SmartSlotApplication` (Manifest `Main-Class`).

**Not included in distribution:** `.env`, DPAPI blobs under `%LOCALAPPDATA%\SmartSlot`, `_evidence/`, `_backups/*.sql`, UNRELATED_COHOSTED_APP paths, machine-specific passwords.

---

## Build commands

From `<SmartSlot-repo-root>`:

```powershell
# Full offline verification (Surefire only; excludes *IT)
mvn clean verify

# Package thin + shaded JARs without re-running tests
mvn -DskipTests package

# Assemble demonstration folder
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\Assemble-SmartSlotDistribution.ps1 -ProjectRoot <SmartSlot-repo-root>
```

Expected shaded output: `target\smartslot-0.1.0-SNAPSHOT-all.jar`
Assemble copies it to `dist\SmartSlot-0.1.0-SNAPSHOT\SmartSlot.jar`.

---

## Demonstration launch (packaged)

```powershell
cd <SmartSlot-repo-root>\dist\SmartSlot-0.1.0-SNAPSHOT
.\Start-SmartSlot.ps1
```

Equivalent:

```powershell
java -jar .\SmartSlot.jar
```

**Prerequisites:** Java 21 on `PATH`; local MySQL with `smartslot_db` / `smartslot_app`; one-time Database settings (DPAPI) per Windows user.

---

## Development launch (unchanged)

```powershell
cd <SmartSlot-repo-root>
.\Start-SmartSlot.ps1
```

Preserved for day-to-day work (optional Maven package + `exec:java`). Does not replace the packaged launcher.

---

## Configuration compatibility

Packaged and development launches share `AppConfigResolver`:

1. Complete explicit `SMARTSLOT_DB_URL` / `SMARTSLOT_DB_USER` / `SMARTSLOT_DB_PASSWORD` → use env
2. Else Windows DPAPI store under `%LOCALAPPDATA%\SmartSlot`
3. Incomplete env does **not** silently fall back

Another Windows user or machine must configure its own credentials. Never copy another user’s DPAPI files into the distribution.

---

## Why not jpackage for demo 1

| Option | Decision |
|---|---|
| Thin JAR + `lib/` | Workable; more files to manage |
| Shaded JAR | **Selected** — single `java -jar`, maintainable |
| jpackage native installer | Deferred — requires extra JDK tooling, larger artifacts, installer friction |

---

## Security packaging checks

Before handing out `dist\`:

- Confirm no `*.sql`, `.env`, `*dpapi*`, or `_evidence` under `dist\`
- Confirm `licenses\THIRD_PARTY_NOTICES.txt` present
- Confirm `Main-Class` is `com.smartslot.app.SmartSlotApplication`
- Confirm SHA-256 of `SmartSlot.jar` matches assemble script output when recording evidence

---

## Operator GUI verification (manual)

1. Launch packaged `Start-SmartSlot.ps1`
2. Confirm login / Dashboard without Maven
3. Open **Database settings…** only if connection fails
4. Load a saved draft timetable
5. Exit normally via window close

Do not claim GUI packaging acceptance until the operator completes these steps.
