-- Schema verification for smartslot_db only (run as admin after V001)
USE smartslot_db;

SELECT COUNT(*) AS table_count
FROM information_schema.tables
WHERE table_schema = 'smartslot_db' AND table_type = 'BASE TABLE';
-- Expect: 16

SELECT table_name, engine, table_collation
FROM information_schema.tables
WHERE table_schema = 'smartslot_db' AND table_type = 'BASE TABLE'
ORDER BY table_name;

SELECT constraint_name, table_name, constraint_type
FROM information_schema.table_constraints
WHERE table_schema = 'smartslot_db'
ORDER BY table_name, constraint_type, constraint_name;
