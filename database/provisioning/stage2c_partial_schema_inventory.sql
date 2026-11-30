-- Stage 2C — read-only partial schema inventory (SOURCE-safe).
-- Run as local_mysql_admin. SmartSlot only. No DDL. No UNRELATED_COHOSTED_APP.
-- Terminators: standard semicolons only (no \G — \G breaks under SOURCE).

USE smartslot_db;

SELECT VERSION() AS server_version,
       USER() AS connection_identity,
       CURRENT_USER() AS authenticated_account,
       @@port AS server_port,
       DATABASE() AS current_database;

SELECT COUNT(*) AS base_table_count
FROM INFORMATION_SCHEMA.TABLES
WHERE TABLE_SCHEMA = 'smartslot_db'
  AND TABLE_TYPE = 'BASE TABLE';

SELECT TABLE_NAME AS table_name,
       ENGINE AS storage_engine,
       TABLE_COLLATION AS table_collation
FROM INFORMATION_SCHEMA.TABLES
WHERE TABLE_SCHEMA = 'smartslot_db'
  AND TABLE_TYPE = 'BASE TABLE'
ORDER BY TABLE_NAME;

SELECT TABLE_NAME AS approved_name_present
FROM INFORMATION_SCHEMA.TABLES
WHERE TABLE_SCHEMA = 'smartslot_db'
  AND TABLE_TYPE = 'BASE TABLE'
  AND TABLE_NAME IN (
      'users',
      'academic_terms',
      'departments',
      'batches',
      'faculty',
      'subjects',
      'faculty_subjects',
      'rooms',
      'time_slots',
      'faculty_availability',
      'teaching_requirements',
      'timetables',
      'timetable_entries',
      'faculty_leaves',
      'substitutions',
      'solver_runs'
  )
ORDER BY TABLE_NAME;

-- Exact empty-baseline row counts (fully qualified; expected 11 present tables).
SELECT tbl.table_name, tbl.row_count
FROM (
    SELECT 'users' AS table_name, COUNT(*) AS row_count FROM smartslot_db.users
    UNION ALL
    SELECT 'academic_terms', COUNT(*) FROM smartslot_db.academic_terms
    UNION ALL
    SELECT 'departments', COUNT(*) FROM smartslot_db.departments
    UNION ALL
    SELECT 'batches', COUNT(*) FROM smartslot_db.batches
    UNION ALL
    SELECT 'faculty', COUNT(*) FROM smartslot_db.faculty
    UNION ALL
    SELECT 'subjects', COUNT(*) FROM smartslot_db.subjects
    UNION ALL
    SELECT 'faculty_subjects', COUNT(*) FROM smartslot_db.faculty_subjects
    UNION ALL
    SELECT 'rooms', COUNT(*) FROM smartslot_db.rooms
    UNION ALL
    SELECT 'time_slots', COUNT(*) FROM smartslot_db.time_slots
    UNION ALL
    SELECT 'faculty_availability', COUNT(*) FROM smartslot_db.faculty_availability
    UNION ALL
    SELECT 'teaching_requirements', COUNT(*) FROM smartslot_db.teaching_requirements
) AS tbl
ORDER BY tbl.table_name;

-- Full CREATE definitions for all 11 expected tables (semicolon form; no \G).
SHOW CREATE TABLE smartslot_db.users;
SHOW CREATE TABLE smartslot_db.academic_terms;
SHOW CREATE TABLE smartslot_db.departments;
SHOW CREATE TABLE smartslot_db.batches;
SHOW CREATE TABLE smartslot_db.faculty;
SHOW CREATE TABLE smartslot_db.subjects;
SHOW CREATE TABLE smartslot_db.faculty_subjects;
SHOW CREATE TABLE smartslot_db.rooms;
SHOW CREATE TABLE smartslot_db.time_slots;
SHOW CREATE TABLE smartslot_db.faculty_availability;
SHOW CREATE TABLE smartslot_db.teaching_requirements;

-- Supporting metadata for comparison vs corrected V001 (read-only).
SELECT TABLE_NAME AS table_name,
       COLUMN_NAME AS column_name,
       COLUMN_TYPE AS column_type,
       IS_NULLABLE AS is_nullable,
       COLUMN_KEY AS column_key,
       EXTRA AS extra,
       COLUMN_DEFAULT AS column_default
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_SCHEMA = 'smartslot_db'
  AND TABLE_NAME IN (
      'users',
      'academic_terms',
      'departments',
      'batches',
      'faculty',
      'subjects',
      'faculty_subjects',
      'rooms',
      'time_slots',
      'faculty_availability',
      'teaching_requirements'
  )
ORDER BY TABLE_NAME, ORDINAL_POSITION;

SELECT TABLE_NAME AS table_name,
       CONSTRAINT_NAME AS constraint_name,
       CONSTRAINT_TYPE AS constraint_type
FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS
WHERE TABLE_SCHEMA = 'smartslot_db'
  AND TABLE_NAME IN (
      'users',
      'academic_terms',
      'departments',
      'batches',
      'faculty',
      'subjects',
      'faculty_subjects',
      'rooms',
      'time_slots',
      'faculty_availability',
      'teaching_requirements'
  )
ORDER BY TABLE_NAME, CONSTRAINT_TYPE, CONSTRAINT_NAME;

SELECT TABLE_NAME AS table_name,
       INDEX_NAME AS index_name,
       NON_UNIQUE AS non_unique,
       GROUP_CONCAT(COLUMN_NAME ORDER BY SEQ_IN_INDEX SEPARATOR ',') AS index_columns
FROM INFORMATION_SCHEMA.STATISTICS
WHERE TABLE_SCHEMA = 'smartslot_db'
  AND TABLE_NAME IN (
      'users',
      'academic_terms',
      'departments',
      'batches',
      'faculty',
      'subjects',
      'faculty_subjects',
      'rooms',
      'time_slots',
      'faculty_availability',
      'teaching_requirements'
  )
GROUP BY TABLE_NAME, INDEX_NAME, NON_UNIQUE
ORDER BY TABLE_NAME, INDEX_NAME;
