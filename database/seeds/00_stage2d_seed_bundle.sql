-- Stage 2D transactional seed bundle (operator convenience wrapper).
-- Prefer the sequential SOURCE procedure in SEED_RUNBOOK.md to avoid nested SOURCE risk.
-- This file intentionally does NOT COMMIT.
-- Review all assertion output and issue COMMIT or ROLLBACK manually.
-- Portability: run the mysql client with the working directory set to the SmartSlot repository root
-- so that relative SOURCE paths resolve correctly.

USE smartslot_db;
SET autocommit = 0;
START TRANSACTION;

-- Nested SOURCE is supported by the mysql client, but Stage 2C showed SOURCE parsing
-- can be fragile. If any SOURCE path fails to resolve, abandon this wrapper and use
-- the sequential SOURCE steps documented in SEED_RUNBOOK.md in the same session.
SOURCE database/seeds/01_academic_master_data.sql;
SOURCE database/seeds/02_demo_scheduling_data.sql;
SOURCE database/verification/04_seed_data_integrity_checks.sql;

SELECT 'MANUAL_REVIEW_REQUIRED' AS status,
       'If every assertion PASS flag is 1 and every violation count is 0, issue COMMIT; otherwise issue ROLLBACK.' AS operator_instruction;
