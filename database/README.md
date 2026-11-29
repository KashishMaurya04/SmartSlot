# SmartSlot Database Artifacts

This directory will hold version-controlled SQL scripts for Phase 2 and later.

## Planned contents (not created in Phase 1)

- Schema DDL for `smartslot_db`
- Index and constraint scripts
- Seed data for academic demo scenarios
- Optional migration notes

## Rules

- Do **not** store passwords or connection secrets in this folder.
- Schema changes are executed only by an authorized administrator account.
- The runtime application account (`smartslot_app`) receives DML privileges only.
- Never target UNRELATED_COHOSTED_APP or any unrelated database.

Phase 1 status: blueprint documented in `docs/DATABASE_DESIGN.md`. No SQL executed.
