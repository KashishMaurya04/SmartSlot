-- Data integrity checks for smartslot_db only
USE smartslot_db;

-- Orphan teaching requirements (should be 0)
SELECT tr.id
FROM teaching_requirements tr
LEFT JOIN academic_terms t ON t.id = tr.academic_term_id
WHERE t.id IS NULL;

-- Orphan timetable entries (should be 0)
SELECT te.id
FROM timetable_entries te
LEFT JOIN timetables tt ON tt.id = te.timetable_id
WHERE tt.id IS NULL;

-- Duplicate active timetables per term (should be 0 rows beyond uniqueness)
SELECT academic_term_id, COUNT(*) AS active_count
FROM timetables
WHERE status = 'ACTIVE'
GROUP BY academic_term_id
HAVING COUNT(*) > 1;

-- Invalid leave ranges (should be 0)
SELECT id FROM faculty_leaves WHERE start_date > end_date;

-- Partial leave without same-day (should be 0 if CHECKs hold)
SELECT id FROM faculty_leaves
WHERE leave_type = 'PARTIAL_DAY' AND start_date <> end_date;
