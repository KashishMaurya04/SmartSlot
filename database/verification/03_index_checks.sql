-- Index inventory for smartslot_db only
USE smartslot_db;

SELECT table_name, index_name, non_unique, seq_in_index, column_name
FROM information_schema.statistics
WHERE table_schema = 'smartslot_db'
ORDER BY table_name, index_name, seq_in_index;

-- Representative EXPLAIN placeholders (replace literals after seed):
-- EXPLAIN SELECT * FROM faculty_availability WHERE academic_term_id = 1 AND faculty_id = 1;
-- EXPLAIN SELECT * FROM timetable_entries WHERE timetable_id = 1 AND faculty_id = 1;
-- EXPLAIN SELECT * FROM teaching_requirements WHERE academic_term_id = 1 AND batch_id = 1;
