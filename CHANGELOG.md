# Changelog

All notable changes to SmartSlot are documented in this file.

## [Unreleased]

### Added

- Phase 1 professional project initialization
- Maven project `com.smartslot:smartslot:0.1.0-SNAPSHOT` (Java 21)
- Dependencies: FlatLaf 3.8, MySQL Connector/J 26.10.0, SLF4J 2.0.17, JUnit Jupiter 5.14.5
- Application entry point `SmartSlotApplication` with FlatLaf bootstrap
- Foundation smoke-test window `FoundationFrame`
- `AppConfig` environment variable contract for future JDBC use
- Unit tests for configuration defaults and JDBC URL safety flags
- Complete documentation set under `docs/`
- Permanent Cursor rules (`.cursor/rules/smartslot.mdc`)
- `.gitignore`, `.editorconfig`, `.env.example`
- `database/README.md` placeholder for Phase 2 SQL artifacts
- Phase 1.1 quality audit ADRs (protobuf exclusion; thin JAR packaging)
- Database blueprint open-decision checklist (DB-DEC-001…007)

### Changed

- README clarifies planned vs implemented scope and thin-JAR launch limitations
- `AppConfigTest` uses assumptions when DB env vars are present; adds blank-password coverage
- `SmartSlotApplication` checks FlatLaf setup result and guards EDT UI failures
- `.gitignore` env patterns clarified (`.env.*` with `!.env.example`)

### Security

- Documented least-privilege DB plan and secret-handling rules
- Default JDBC URL avoids `useSSL=false` and `allowPublicKeyRetrieval=true`

### Changed

- Phase 1.2: database blueprint updated from 15 to **16** tables (`academic_terms` added; `timetables.academic_term_id` required)
- Phase 1.2: DB-DEC-001…007 recorded as approved; ADR-013 added

### Verified

- Manual foundation GUI startup via `mvn exec:java` (user-confirmed 2026-11-29): title, name, subtitle, version, status message, no DB credentials required, no startup exceptions
- Application shutdown behavior not separately verified

### Notes

- No MySQL schema/user provisioning executed in Phase 1 / 1.1 / 1.2
- Initial local Git commit created in Phase 1.2; no remote push
