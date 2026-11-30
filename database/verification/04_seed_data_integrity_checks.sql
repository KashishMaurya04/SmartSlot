-- Stage 2D seed data integrity checks (read-only assertions and summaries).
-- Reusable both inside the pre-commit transaction and after COMMIT.
-- These SELECT results are NOT automatically enforced. The operator must review
-- every pass_flag / violation_count result before issuing COMMIT or ROLLBACK.

USE smartslot_db;

SELECT VERSION() AS server_version,
       DATABASE() AS current_database,
       USER() AS session_account,
       CURRENT_USER() AS authenticated_account;

-- =====================================================================
-- A01. Exact row counts for all 16 tables
-- =====================================================================
SELECT 'A01_exact_row_counts' AS assertion_id,
       expected.table_name,
       expected.expected_count,
       actual.actual_count,
       CASE WHEN expected.expected_count = actual.actual_count THEN 1 ELSE 0 END AS pass_flag
FROM (
    SELECT 'users' AS table_name, 0 AS expected_count
    UNION ALL SELECT 'academic_terms', 2
    UNION ALL SELECT 'departments', 3
    UNION ALL SELECT 'batches', 5
    UNION ALL SELECT 'faculty', 15
    UNION ALL SELECT 'subjects', 17
    UNION ALL SELECT 'faculty_subjects', 47
    UNION ALL SELECT 'rooms', 8
    UNION ALL SELECT 'time_slots', 35
    UNION ALL SELECT 'faculty_availability', 525
    UNION ALL SELECT 'teaching_requirements', 25
    UNION ALL SELECT 'timetables', 0
    UNION ALL SELECT 'timetable_entries', 0
    UNION ALL SELECT 'faculty_leaves', 5
    UNION ALL SELECT 'substitutions', 0
    UNION ALL SELECT 'solver_runs', 0
) AS expected
JOIN (
    SELECT 'users' AS table_name, COUNT(*) AS actual_count FROM users
    UNION ALL SELECT 'academic_terms', COUNT(*) FROM academic_terms
    UNION ALL SELECT 'departments', COUNT(*) FROM departments
    UNION ALL SELECT 'batches', COUNT(*) FROM batches
    UNION ALL SELECT 'faculty', COUNT(*) FROM faculty
    UNION ALL SELECT 'subjects', COUNT(*) FROM subjects
    UNION ALL SELECT 'faculty_subjects', COUNT(*) FROM faculty_subjects
    UNION ALL SELECT 'rooms', COUNT(*) FROM rooms
    UNION ALL SELECT 'time_slots', COUNT(*) FROM time_slots
    UNION ALL SELECT 'faculty_availability', COUNT(*) FROM faculty_availability
    UNION ALL SELECT 'teaching_requirements', COUNT(*) FROM teaching_requirements
    UNION ALL SELECT 'timetables', COUNT(*) FROM timetables
    UNION ALL SELECT 'timetable_entries', COUNT(*) FROM timetable_entries
    UNION ALL SELECT 'faculty_leaves', COUNT(*) FROM faculty_leaves
    UNION ALL SELECT 'substitutions', COUNT(*) FROM substitutions
    UNION ALL SELECT 'solver_runs', COUNT(*) FROM solver_runs
) AS actual
  ON actual.table_name = expected.table_name
ORDER BY expected.table_name;

SELECT 'A01_total_inserted_records' AS assertion_id,
       687 AS expected_value,
       (
           (SELECT COUNT(*) FROM academic_terms) +
           (SELECT COUNT(*) FROM departments) +
           (SELECT COUNT(*) FROM batches) +
           (SELECT COUNT(*) FROM faculty) +
           (SELECT COUNT(*) FROM subjects) +
           (SELECT COUNT(*) FROM faculty_subjects) +
           (SELECT COUNT(*) FROM rooms) +
           (SELECT COUNT(*) FROM time_slots) +
           (SELECT COUNT(*) FROM faculty_availability) +
           (SELECT COUNT(*) FROM teaching_requirements) +
           (SELECT COUNT(*) FROM faculty_leaves)
       ) AS actual_value,
       CASE WHEN (
           (SELECT COUNT(*) FROM academic_terms) +
           (SELECT COUNT(*) FROM departments) +
           (SELECT COUNT(*) FROM batches) +
           (SELECT COUNT(*) FROM faculty) +
           (SELECT COUNT(*) FROM subjects) +
           (SELECT COUNT(*) FROM faculty_subjects) +
           (SELECT COUNT(*) FROM rooms) +
           (SELECT COUNT(*) FROM time_slots) +
           (SELECT COUNT(*) FROM faculty_availability) +
           (SELECT COUNT(*) FROM teaching_requirements) +
           (SELECT COUNT(*) FROM faculty_leaves)
       ) = 687 THEN 1 ELSE 0 END AS pass_flag;

-- =====================================================================
-- A02. Academic-term consistency
-- =====================================================================
SELECT 'A02_term_count' AS assertion_id, 2 AS expected_value, COUNT(*) AS actual_value,
       CASE WHEN COUNT(*) = 2 THEN 1 ELSE 0 END AS pass_flag
FROM academic_terms
UNION ALL
SELECT 'A02_active_term_count', 1, COUNT(*), CASE WHEN COUNT(*) = 1 THEN 1 ELSE 0 END
FROM academic_terms WHERE status = 'ACTIVE'
UNION ALL
SELECT 'A02_planned_term_count', 1, COUNT(*), CASE WHEN COUNT(*) = 1 THEN 1 ELSE 0 END
FROM academic_terms WHERE status = 'PLANNED';

SELECT 'A02_requirements_outside_active_term' AS assertion_id, COUNT(*) AS violation_count
FROM teaching_requirements tr
JOIN academic_terms t ON t.id = tr.academic_term_id
WHERE t.status <> 'ACTIVE'
UNION ALL
SELECT 'A02_availability_outside_active_term', COUNT(*)
FROM faculty_availability fa
JOIN academic_terms t ON t.id = fa.academic_term_id
WHERE t.status <> 'ACTIVE';

-- =====================================================================
-- A03. Faculty qualification consistency
-- =====================================================================
SELECT 'A03_duplicate_qualification_mappings' AS assertion_id, COUNT(*) AS violation_count
FROM (
    SELECT faculty_id, subject_id, COUNT(*) AS c
    FROM faculty_subjects
    GROUP BY faculty_id, subject_id
    HAVING COUNT(*) > 1
) AS dup
UNION ALL
SELECT 'A03_assigned_faculty_not_qualified', COUNT(*)
FROM teaching_requirements tr
LEFT JOIN faculty_subjects fs
  ON fs.faculty_id = tr.assigned_faculty_id
 AND fs.subject_id = tr.subject_id
WHERE tr.assigned_faculty_id IS NOT NULL
  AND fs.faculty_id IS NULL
UNION ALL
SELECT 'A03_active_requirement_without_any_qualified_faculty', COUNT(*)
FROM (
    SELECT tr.id
    FROM teaching_requirements tr
    LEFT JOIN faculty_subjects fs
      ON fs.subject_id = tr.subject_id
    LEFT JOIN faculty f
      ON f.id = fs.faculty_id AND f.active = 1
    WHERE tr.active = 1
    GROUP BY tr.id
    HAVING COUNT(f.id) = 0
) AS bad;

-- =====================================================================
-- A04. Availability matrix completeness and 480/45 split
-- =====================================================================
SELECT 'A04_availability_row_count' AS assertion_id, 525 AS expected_value, COUNT(*) AS actual_value,
       CASE WHEN COUNT(*) = 525 THEN 1 ELSE 0 END AS pass_flag
FROM faculty_availability
UNION ALL
SELECT 'A04_available_records', 480,
       SUM(CASE WHEN is_available = 1 THEN 1 ELSE 0 END),
       CASE WHEN SUM(CASE WHEN is_available = 1 THEN 1 ELSE 0 END) = 480 THEN 1 ELSE 0 END
FROM faculty_availability
UNION ALL
SELECT 'A04_unavailable_records', 45,
       SUM(CASE WHEN is_available = 0 THEN 1 ELSE 0 END),
       CASE WHEN SUM(CASE WHEN is_available = 0 THEN 1 ELSE 0 END) = 45 THEN 1 ELSE 0 END
FROM faculty_availability
UNION ALL
SELECT 'A04_distinct_faculty_slot_pairs_active_term', 525,
       COUNT(*),
       CASE WHEN COUNT(*) = 525 THEN 1 ELSE 0 END
FROM (
    SELECT academic_term_id, faculty_id, time_slot_id
    FROM faculty_availability
    GROUP BY academic_term_id, faculty_id, time_slot_id
    HAVING COUNT(*) = 1
) AS uq;

SELECT 'A04_duplicate_faculty_slot_rows' AS assertion_id, COUNT(*) AS violation_count
FROM (
    SELECT academic_term_id, faculty_id, time_slot_id, COUNT(*) AS c
    FROM faculty_availability
    GROUP BY academic_term_id, faculty_id, time_slot_id
    HAVING COUNT(*) > 1
) AS dup
UNION ALL
SELECT 'A04_missing_faculty_slot_rows',
       525 - COUNT(*)
FROM faculty_availability
UNION ALL
SELECT 'A04_faculty_not_exactly_32_available',
       COUNT(*)
FROM (
    SELECT fa.faculty_id
    FROM faculty_availability fa
    GROUP BY fa.faculty_id
    HAVING SUM(CASE WHEN fa.is_available = 1 THEN 1 ELSE 0 END) <> 32
        OR SUM(CASE WHEN fa.is_available = 0 THEN 1 ELSE 0 END) <> 3
) AS bad;

SELECT faculty_code,
       SUM(CASE WHEN is_available = 1 THEN 1 ELSE 0 END) AS available_slots,
       SUM(CASE WHEN is_available = 0 THEN 1 ELSE 0 END) AS unavailable_slots
FROM faculty_availability fa
JOIN faculty f ON f.id = fa.faculty_id
GROUP BY faculty_code
ORDER BY faculty_code;

-- =====================================================================
-- A05. Time-slot uniqueness, clock ranges, lunch gap, non-overlap
-- =====================================================================
SELECT 'A05_time_slot_count' AS assertion_id, 35 AS expected_value, COUNT(*) AS actual_value,
       CASE WHEN COUNT(*) = 35 THEN 1 ELSE 0 END AS pass_flag
FROM time_slots
UNION ALL
SELECT 'A05_distinct_weekday_period_pairs', 35, COUNT(*), CASE WHEN COUNT(*) = 35 THEN 1 ELSE 0 END
FROM (
    SELECT weekday, period_number
    FROM time_slots
    GROUP BY weekday, period_number
    HAVING COUNT(*) = 1
) AS uq;

SELECT weekday, COUNT(*) AS slots_per_weekday
FROM time_slots
GROUP BY weekday
ORDER BY weekday;

SELECT 'A05_overlapping_time_slots' AS assertion_id, COUNT(*) AS violation_count
FROM time_slots a
JOIN time_slots b
  ON a.weekday = b.weekday
 AND a.id < b.id
 AND a.start_time < b.end_time
 AND b.start_time < a.end_time
UNION ALL
SELECT 'A05_non_positive_slot_duration', COUNT(*)
FROM time_slots
WHERE end_time <= start_time
UNION ALL
SELECT 'A05_weekend_slots_present', COUNT(*)
FROM time_slots
WHERE weekday NOT BETWEEN 1 AND 5
UNION ALL
SELECT 'A05_teaching_periods_during_lunch', COUNT(*)
FROM time_slots
WHERE start_time < '14:00:00'
  AND end_time > '13:00:00'
UNION ALL
SELECT 'A05_unexpected_period_numbers', COUNT(*)
FROM time_slots
WHERE period_number NOT BETWEEN 1 AND 7;

-- =====================================================================
-- A06. Teaching requirement uniqueness, demand, rooms, workload
-- =====================================================================
SELECT 'A06_requirement_count' AS assertion_id, 25 AS expected_value, COUNT(*) AS actual_value,
       CASE WHEN COUNT(*) = 25 THEN 1 ELSE 0 END AS pass_flag
FROM teaching_requirements
UNION ALL
SELECT 'A06_total_weekly_occupied_periods', 63,
       COALESCE(SUM(sessions_per_week * periods_per_session), 0),
       CASE WHEN COALESCE(SUM(sessions_per_week * periods_per_session), 0) = 63 THEN 1 ELSE 0 END
FROM teaching_requirements
UNION ALL
SELECT 'A06_classroom_demand', 53,
       COALESCE(SUM(CASE WHEN required_room_type = 'CLASSROOM' THEN sessions_per_week * periods_per_session ELSE 0 END), 0),
       CASE WHEN COALESCE(SUM(CASE WHEN required_room_type = 'CLASSROOM' THEN sessions_per_week * periods_per_session ELSE 0 END), 0) = 53 THEN 1 ELSE 0 END
FROM teaching_requirements
UNION ALL
SELECT 'A06_laboratory_demand', 10,
       COALESCE(SUM(CASE WHEN required_room_type = 'LABORATORY' THEN sessions_per_week * periods_per_session ELSE 0 END), 0),
       CASE WHEN COALESCE(SUM(CASE WHEN required_room_type = 'LABORATORY' THEN sessions_per_week * periods_per_session ELSE 0 END), 0) = 10 THEN 1 ELSE 0 END
FROM teaching_requirements;

SELECT 'A06_duplicate_term_batch_subject' AS assertion_id, COUNT(*) AS violation_count
FROM (
    SELECT academic_term_id, batch_id, subject_id, COUNT(*) AS c
    FROM teaching_requirements
    GROUP BY academic_term_id, batch_id, subject_id
    HAVING COUNT(*) > 1
) AS dup
UNION ALL
SELECT 'A06_batch_demand_over_35', COUNT(*)
FROM (
    SELECT tr.batch_id
    FROM teaching_requirements tr
    GROUP BY tr.batch_id
    HAVING SUM(tr.sessions_per_week * tr.periods_per_session) > 35
) AS bad
UNION ALL
SELECT 'A06_mandatory_faculty_over_workload', COUNT(*)
FROM (
    SELECT f.id
    FROM faculty f
    JOIN teaching_requirements tr ON tr.assigned_faculty_id = f.id
    GROUP BY f.id, f.max_weekly_periods
    HAVING SUM(tr.sessions_per_week * tr.periods_per_session) > f.max_weekly_periods
) AS bad
UNION ALL
SELECT 'A06_requirements_without_compatible_room', COUNT(*)
FROM (
    SELECT tr.id
    FROM teaching_requirements tr
    JOIN batches b ON b.id = tr.batch_id
    LEFT JOIN rooms r
      ON r.room_type = tr.required_room_type
     AND r.capacity >= b.student_strength
     AND r.active = 1
    GROUP BY tr.id
    HAVING COUNT(r.id) = 0
) AS bad
UNION ALL
SELECT 'A06_practical_not_contiguous_capable', COUNT(*)
FROM teaching_requirements
WHERE required_room_type = 'LABORATORY'
  AND periods_per_session > 1
  AND periods_per_session > 4;

SELECT b.code AS batch_code,
       SUM(tr.sessions_per_week) AS weekly_sessions,
       SUM(tr.sessions_per_week * tr.periods_per_session) AS weekly_period_demand
FROM teaching_requirements tr
JOIN batches b ON b.id = tr.batch_id
GROUP BY b.code
ORDER BY b.code;

SELECT f.faculty_code,
       f.max_weekly_periods,
       COALESCE(req.assigned_period_demand, 0) AS assigned_period_demand,
       COALESCE(avail.available_periods, 0) AS available_periods
FROM faculty f
LEFT JOIN (
    SELECT assigned_faculty_id AS faculty_id,
           SUM(sessions_per_week * periods_per_session) AS assigned_period_demand
    FROM teaching_requirements
    WHERE assigned_faculty_id IS NOT NULL
    GROUP BY assigned_faculty_id
) AS req
  ON req.faculty_id = f.id
LEFT JOIN (
    SELECT faculty_id,
           SUM(CASE WHEN is_available = 1 THEN 1 ELSE 0 END) AS available_periods
    FROM faculty_availability
    GROUP BY faculty_id
) AS avail
  ON avail.faculty_id = f.id
ORDER BY f.faculty_code;

SELECT tr.required_room_type,
       SUM(tr.sessions_per_week * tr.periods_per_session) AS weekly_period_demand
FROM teaching_requirements tr
GROUP BY tr.required_room_type
ORDER BY tr.required_room_type;

-- =====================================================================
-- A07. Leave date/slot consistency and approved overlap
-- =====================================================================
SELECT 'A07_leave_count' AS assertion_id, 5 AS expected_value, COUNT(*) AS actual_value,
       CASE WHEN COUNT(*) = 5 THEN 1 ELSE 0 END AS pass_flag
FROM faculty_leaves;

SELECT 'A07_invalid_leave_date_ranges' AS assertion_id, COUNT(*) AS violation_count
FROM faculty_leaves
WHERE start_date > end_date
UNION ALL
SELECT 'A07_full_day_with_slots_present', COUNT(*)
FROM faculty_leaves
WHERE leave_type = 'FULL_DAY'
  AND (start_time_slot_id IS NOT NULL OR end_time_slot_id IS NOT NULL)
UNION ALL
SELECT 'A07_partial_day_without_same_day_or_slots', COUNT(*)
FROM faculty_leaves
WHERE leave_type = 'PARTIAL_DAY'
  AND (start_date <> end_date OR start_time_slot_id IS NULL OR end_time_slot_id IS NULL)
UNION ALL
SELECT 'A07_partial_day_cross_weekday_slots', COUNT(*)
FROM faculty_leaves fl
JOIN time_slots sts ON sts.id = fl.start_time_slot_id
JOIN time_slots ets ON ets.id = fl.end_time_slot_id
WHERE fl.leave_type = 'PARTIAL_DAY'
  AND sts.weekday <> ets.weekday
UNION ALL
SELECT 'A07_overlapping_approved_leaves_same_faculty', COUNT(*)
FROM faculty_leaves a
JOIN faculty_leaves b
  ON a.faculty_id = b.faculty_id
 AND a.id < b.id
 AND a.status = 'APPROVED'
 AND b.status = 'APPROVED'
 AND a.start_date <= b.end_date
 AND b.start_date <= a.end_date;

-- =====================================================================
-- A08. Operational tables must remain empty
-- =====================================================================
SELECT 'A08_operational_tables_empty' AS assertion_id,
       0 AS expected_non_empty_tables,
       SUM(CASE WHEN row_count = 0 THEN 0 ELSE 1 END) AS actual_non_empty_tables,
       CASE WHEN SUM(CASE WHEN row_count = 0 THEN 0 ELSE 1 END) = 0 THEN 1 ELSE 0 END AS pass_flag
FROM (
    SELECT COUNT(*) AS row_count FROM users
    UNION ALL SELECT COUNT(*) FROM timetables
    UNION ALL SELECT COUNT(*) FROM timetable_entries
    UNION ALL SELECT COUNT(*) FROM substitutions
    UNION ALL SELECT COUNT(*) FROM solver_runs
) AS operational;

-- =====================================================================
-- A09. Session-local controls helper (operator review, not auto-enforced)
-- NOTE: information_schema.innodb_trx requires PROCESS and is intentionally
-- omitted for the DML-only smartslot_app runtime account (ERROR 1227).
-- Uncommitted state is confirmed by an independent Session B visibility
-- check documented in database/seeds/SEED_RUNBOOK.md.
-- =====================================================================
SELECT 'A09_session_controls' AS assertion_id,
       @@autocommit AS session_autocommit,
       CONNECTION_ID() AS connection_id,
       @@session.transaction_isolation AS trx_isolation;

SELECT 'MANUAL_ASSERTION_REVIEW_REQUIRED' AS review_status,
       'COMMIT is permitted only when every A01-A08 pass_flag = 1, every violation_count = 0, A08 operational empty pass_flag = 1, session_autocommit = 0, connection_id unchanged, and independent Session B still sees all 16 tables empty.' AS operator_instruction;
