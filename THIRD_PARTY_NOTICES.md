# Third-Party Notices — SmartSlot

This document records **verified** third-party components used by SmartSlot (`com.smartslot:smartslot:0.1.0-SNAPSHOT`), based on `pom.xml`, local Maven artifacts under the developer machine’s `.m2` repository, and embedded license files in the project.

It does **not** grant SmartSlot an open-source license. Application copyright remains with the author pending an approved proprietary notice (see `docs/COPYRIGHT_AND_LICENSE_PROPOSAL.md`).

**Verification date:** 2026-12-07 (Phase G2)
**Scope:** Direct runtime/test dependencies and notable embedded resources. Transitive dependency trees may include additional Apache-licensed or similarly licensed libraries pulled by Maven; review `mvn dependency:tree` before public binary redistribution.

---

## Summary table

| Component | Maven coordinates | Version | License (verified source) | Notes |
|---|---|---|---|---|
| FlatLaf | `com.formdev:flatlaf` | 3.8 | Apache-2.0 (JAR `META-INF` / POM) | Runtime UI L&F |
| MySQL Connector/J | `com.mysql:mysql-connector-j` | 26.10.0 | GPL-2.0-or-later **with Universal FOSS Exception** (upstream / POM) | **Redistribution flag — see below** |
| JNA | `net.java.dev.jna:jna` | 5.17.0 | Dual: Apache-2.0 **or** LGPL-2.1 (JAR `META-INF/AL2.0`, `LGPL2.1`) | DPAPI bridge |
| JNA Platform | `net.java.dev.jna:jna-platform` | 5.17.0 | Same dual licensing as JNA | Windows helpers |
| Apache PDFBox | `org.apache.pdfbox:pdfbox` | 3.0.3 | Apache-2.0 (JAR `META-INF/LICENSE`) | PDF export |
| Apache Commons Logging | `commons-logging:commons-logging` | 3.0.3 transitive → 1.3.3 | Apache-2.0 (JAR LICENSE) | PDFBox transitive |
| SLF4J API | `org.slf4j:slf4j-api` | 2.0.17 | MIT (JAR `META-INF/LICENSE.txt`) | Logging facade |
| SLF4J Simple | `org.slf4j:slf4j-simple` | 2.0.17 | MIT (same family) | Console binding |
| JUnit Jupiter | `org.junit.jupiter:junit-jupiter` | 5.14.5 | EPL-2.0 (POM / upstream) | **Test scope only** |
| DejaVu Fonts | Embedded TTFs | project resources | Bitstream Vera / DejaVu terms | See `src/main/resources/fonts/DejaVu-LICENSE.txt` |

Protobuf was **excluded** from the MySQL Connector/J dependency in `pom.xml`.

---

## Component notices

### FlatLaf 3.8

- **Copyright:** FormDev Software GmbH and contributors (see upstream project notices)
- **License:** Apache License 2.0
- **Obligations:** Retain license/notice text for redistributed binaries; no trademark misuse

### MySQL Connector/J 26.10.0

- **Copyright:** Oracle and/or its affiliates (see driver LICENSE)
- **License family:** GNU General Public License, Version 2, with the Universal FOSS Exception
- **Obligations / open questions:**
  - SmartSlot packages a **shaded** runnable JAR (`*-all.jar` / distribution `SmartSlot.jar`) that **bundles** Connector/J classes.
  - GPL + FOSS Exception terms affect how proprietary application code may be combined and redistributed with the driver.
  - **Unresolved for public release binaries:** author must confirm redistribution posture (e.g., ship driver separately, rely on FOSS Exception conditions, or obtain alternative licensing) before publishing shaded release artifacts outside a private academic portfolio context.
  - Do **not** assume MIT/Apache compatibility for Connector/J.

### JNA / JNA Platform 5.17.0

- **Copyright:** Timothy Wall and contributors / JNA project
- **License:** Dual Apache-2.0 or LGPL-2.1 (consumer may choose per upstream packaging)
- **Obligations:** Follow the chosen license’s notice and, if LGPL is selected, corresponding library obligations

### Apache PDFBox 3.0.3 and Commons Logging 1.3.3

- **Copyright:** The Apache Software Foundation
- **License:** Apache License 2.0
- **Obligations:** Retain Apache license and NOTICE attributions in redistributions

### SLF4J 2.0.17

- **Copyright:** QOS.ch Sarl (Switzerland) and contributors
- **License:** MIT
- **Obligations:** Retain copyright and permission notice

### JUnit Jupiter 5.14.5

- **Copyright:** JUnit team / Eclipse Foundation contributors
- **License:** Eclipse Public License 2.0
- **Scope:** Test dependency — not required on the demonstration runtime classpath

### DejaVu Fonts

- **Files:** `src/main/resources/fonts/DejaVuSans.ttf`, `DejaVuSans-Bold.ttf`
- **License file:** `src/main/resources/fonts/DejaVu-LICENSE.txt` (also copied into distribution `licenses/`)
- **Obligations:** Preserve the Bitstream/DejaVu license text with redistributed font files; renaming rules apply if fonts are modified

---

## Distribution practice

Demonstration packages under `dist/` (gitignored) currently ship:

- `licenses/DejaVu-LICENSE.txt`
- `licenses/THIRD_PARTY_NOTICES.txt` (short distribution summary)

This repository-root `THIRD_PARTY_NOTICES.md` is the **tracked**, more detailed Phase G2 notice for GitHub presentation. Keep distribution notices in sync when assembling future packages.

---

## Disclaimer

License identification here is based on local artifact inspection and upstream packaging as of the verification date. It is **not** a formal legal opinion. Unresolved MySQL Connector/J redistribution questions must be cleared before publishing release binaries beyond private academic use.
