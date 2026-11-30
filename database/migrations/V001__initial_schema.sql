-- =============================================================================
-- SmartSlot V001 — Initial schema (16 tables)
-- Target database: smartslot_db ONLY
-- Engine: InnoDB | Charset: utf8mb4 | Collation: utf8mb4_unicode_ci
--
-- DO NOT EXECUTE until Phase 2 Gate 1 approval and Stage 2C authorization.
-- Administrative DDL only (never smartslot_app).
-- MySQL DDL statements may implicitly commit; this file is NOT rollback-safe.
-- Does NOT contain DROP DATABASE / DROP TABLE / TRUNCATE.
-- =============================================================================

USE smartslot_db;

-- -----------------------------------------------------------------------------
-- 1. users
-- -----------------------------------------------------------------------------
CREATE TABLE users (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    username        VARCHAR(64)  NOT NULL,
    password_hash   VARCHAR(255) NOT NULL,
    display_name    VARCHAR(128) NOT NULL,
    role            VARCHAR(32)  NOT NULL DEFAULT 'ADMIN',
    status          VARCHAR(32)  NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at      TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uq_users_username UNIQUE (username),
    CONSTRAINT ck_users_role CHECK (role IN ('ADMIN')),
    CONSTRAINT ck_users_status CHECK (status IN ('ACTIVE', 'DISABLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 2. academic_terms
-- -----------------------------------------------------------------------------
CREATE TABLE academic_terms (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    academic_year   VARCHAR(16)  NOT NULL COMMENT 'e.g. 2026-27',
    term_name       VARCHAR(64)  NOT NULL COMMENT 'e.g. Odd Semester',
    start_date      DATE         NOT NULL,
    end_date        DATE         NOT NULL,
    status          VARCHAR(32)  NOT NULL DEFAULT 'PLANNED',
    created_at      TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at      TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    CONSTRAINT pk_academic_terms PRIMARY KEY (id),
    CONSTRAINT uq_academic_terms_year_name UNIQUE (academic_year, term_name),
    CONSTRAINT ck_academic_terms_dates CHECK (start_date <= end_date),
    CONSTRAINT ck_academic_terms_status CHECK (status IN ('PLANNED', 'ACTIVE', 'CLOSED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 3. departments
-- -----------------------------------------------------------------------------
CREATE TABLE departments (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    code            VARCHAR(32)  NOT NULL,
    name            VARCHAR(128) NOT NULL,
    active          TINYINT(1)   NOT NULL DEFAULT 1,
    created_at      TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at      TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    CONSTRAINT pk_departments PRIMARY KEY (id),
    CONSTRAINT uq_departments_code UNIQUE (code),
    CONSTRAINT ck_departments_active CHECK (active IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 4. batches
-- -----------------------------------------------------------------------------
CREATE TABLE batches (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    department_id   BIGINT UNSIGNED NOT NULL,
    code            VARCHAR(32)  NOT NULL,
    name            VARCHAR(128) NOT NULL,
    programme       VARCHAR(128) NOT NULL,
    semester        TINYINT UNSIGNED NOT NULL,
    student_strength INT UNSIGNED NOT NULL,
    active          TINYINT(1)   NOT NULL DEFAULT 1,
    created_at      TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at      TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    CONSTRAINT pk_batches PRIMARY KEY (id),
    CONSTRAINT uq_batches_dept_code UNIQUE (department_id, code),
    CONSTRAINT fk_batches_department
        FOREIGN KEY (department_id) REFERENCES departments (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT ck_batches_semester CHECK (semester BETWEEN 1 AND 10),
    CONSTRAINT ck_batches_strength CHECK (student_strength > 0),
    CONSTRAINT ck_batches_active CHECK (active IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 5. faculty
-- Workload unit: occupied teaching periods per week (not minutes).
-- -----------------------------------------------------------------------------
CREATE TABLE faculty (
    id                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    department_id       BIGINT UNSIGNED NOT NULL,
    faculty_code        VARCHAR(32)  NOT NULL,
    full_name           VARCHAR(128) NOT NULL,
    email               VARCHAR(255) NULL,
    max_weekly_periods  INT UNSIGNED NULL COMMENT 'Occupied teaching periods/week limit',
    active              TINYINT(1)   NOT NULL DEFAULT 1,
    created_at          TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at          TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    CONSTRAINT pk_faculty PRIMARY KEY (id),
    CONSTRAINT uq_faculty_code UNIQUE (faculty_code),
    CONSTRAINT fk_faculty_department
        FOREIGN KEY (department_id) REFERENCES departments (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT ck_faculty_active CHECK (active IN (0, 1)),
    CONSTRAINT ck_faculty_max_load CHECK (max_weekly_periods IS NULL OR max_weekly_periods > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 6. subjects
-- -----------------------------------------------------------------------------
CREATE TABLE subjects (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    department_id   BIGINT UNSIGNED NOT NULL,
    code            VARCHAR(32)  NOT NULL,
    name            VARCHAR(128) NOT NULL,
    classification  VARCHAR(32)  NOT NULL COMMENT 'THEORY or PRACTICAL',
    active          TINYINT(1)   NOT NULL DEFAULT 1,
    created_at      TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at      TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    CONSTRAINT pk_subjects PRIMARY KEY (id),
    CONSTRAINT uq_subjects_dept_code UNIQUE (department_id, code),
    CONSTRAINT fk_subjects_department
        FOREIGN KEY (department_id) REFERENCES departments (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT ck_subjects_classification CHECK (classification IN ('THEORY', 'PRACTICAL')),
    CONSTRAINT ck_subjects_active CHECK (active IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 7. faculty_subjects (qualification mapping — not a teaching assignment)
-- -----------------------------------------------------------------------------
CREATE TABLE faculty_subjects (
    faculty_id      BIGINT UNSIGNED NOT NULL,
    subject_id      BIGINT UNSIGNED NOT NULL,
    created_at      TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    CONSTRAINT pk_faculty_subjects PRIMARY KEY (faculty_id, subject_id),
    CONSTRAINT fk_faculty_subjects_faculty
        FOREIGN KEY (faculty_id) REFERENCES faculty (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_faculty_subjects_subject
        FOREIGN KEY (subject_id) REFERENCES subjects (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX ix_faculty_subjects_subject ON faculty_subjects (subject_id);

-- -----------------------------------------------------------------------------
-- 8. rooms
-- -----------------------------------------------------------------------------
CREATE TABLE rooms (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    code            VARCHAR(32)  NOT NULL,
    name            VARCHAR(128) NOT NULL,
    room_type       VARCHAR(32)  NOT NULL,
    capacity        INT UNSIGNED NOT NULL,
    active          TINYINT(1)   NOT NULL DEFAULT 1,
    created_at      TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at      TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    CONSTRAINT pk_rooms PRIMARY KEY (id),
    CONSTRAINT uq_rooms_code UNIQUE (code),
    CONSTRAINT ck_rooms_type CHECK (room_type IN ('CLASSROOM', 'LABORATORY')),
    CONSTRAINT ck_rooms_capacity CHECK (capacity > 0),
    CONSTRAINT ck_rooms_active CHECK (active IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX ix_rooms_type_capacity ON rooms (room_type, capacity);

-- -----------------------------------------------------------------------------
-- 9. time_slots
-- Weekday: 1=Monday ... 5=Friday (MVP).
-- end_time > start_time => no midnight-crossing slots under MVP TIME model.
-- Overlapping active ranges on the same weekday: Java validation (not CHECK).
-- Multi-period consecutiveness requires ALL of:
--   same weekday, consecutive period_number, prev.end_time = next.start_time,
--   both is_teaching_slot=1. Period-number adjacency alone is insufficient
--   (P4→P5 crosses lunch clock gap 13:00-14:00 in the MVP seed).
-- -----------------------------------------------------------------------------
CREATE TABLE time_slots (
    id                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    weekday             TINYINT UNSIGNED NOT NULL COMMENT '1=Mon .. 5=Fri',
    period_number       TINYINT UNSIGNED NOT NULL,
    start_time          TIME NOT NULL,
    end_time            TIME NOT NULL,
    is_teaching_slot    TINYINT(1) NOT NULL DEFAULT 1,
    active              TINYINT(1) NOT NULL DEFAULT 1,
    created_at          TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at          TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    CONSTRAINT pk_time_slots PRIMARY KEY (id),
    CONSTRAINT uq_time_slots_weekday_period UNIQUE (weekday, period_number),
    CONSTRAINT ck_time_slots_weekday CHECK (weekday BETWEEN 1 AND 5),
    CONSTRAINT ck_time_slots_period CHECK (period_number BETWEEN 1 AND 12),
    CONSTRAINT ck_time_slots_duration CHECK (end_time > start_time),
    CONSTRAINT ck_time_slots_teaching CHECK (is_teaching_slot IN (0, 1)),
    CONSTRAINT ck_time_slots_active CHECK (active IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX ix_time_slots_teaching ON time_slots (weekday, is_teaching_slot, period_number);

-- -----------------------------------------------------------------------------
-- 10. faculty_availability (term-scoped)
-- Missing row => unavailable (application semantics).
-- -----------------------------------------------------------------------------
CREATE TABLE faculty_availability (
    id                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    academic_term_id    BIGINT UNSIGNED NOT NULL,
    faculty_id          BIGINT UNSIGNED NOT NULL,
    time_slot_id        BIGINT UNSIGNED NOT NULL,
    is_available        TINYINT(1) NOT NULL DEFAULT 1,
    created_at          TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at          TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    CONSTRAINT pk_faculty_availability PRIMARY KEY (id),
    CONSTRAINT uq_faculty_availability_term_faculty_slot
        UNIQUE (academic_term_id, faculty_id, time_slot_id),
    CONSTRAINT fk_faculty_availability_term
        FOREIGN KEY (academic_term_id) REFERENCES academic_terms (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_faculty_availability_faculty
        FOREIGN KEY (faculty_id) REFERENCES faculty (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_faculty_availability_slot
        FOREIGN KEY (time_slot_id) REFERENCES time_slots (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT ck_faculty_availability_flag CHECK (is_available IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX ix_faculty_availability_term_faculty
    ON faculty_availability (academic_term_id, faculty_id);

-- -----------------------------------------------------------------------------
-- 11. teaching_requirements (term-scoped)
-- sessions_per_week = weekly session occurrences
-- periods_per_session = consecutive occupied periods per session
-- weekly occupied periods = sessions_per_week * periods_per_session
-- -----------------------------------------------------------------------------
CREATE TABLE teaching_requirements (
    id                      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    academic_term_id        BIGINT UNSIGNED NOT NULL,
    batch_id                BIGINT UNSIGNED NOT NULL,
    subject_id              BIGINT UNSIGNED NOT NULL,
    assigned_faculty_id     BIGINT UNSIGNED NULL COMMENT 'Optional preferred/assigned faculty',
    sessions_per_week       TINYINT UNSIGNED NOT NULL,
    periods_per_session     TINYINT UNSIGNED NOT NULL,
    required_room_type      VARCHAR(32) NOT NULL,
    priority                TINYINT UNSIGNED NOT NULL DEFAULT 5,
    active                  TINYINT(1) NOT NULL DEFAULT 1,
    created_at              TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at              TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    CONSTRAINT pk_teaching_requirements PRIMARY KEY (id),
    CONSTRAINT uq_teaching_requirements_term_batch_subject
        UNIQUE (academic_term_id, batch_id, subject_id),
    -- Supporting unique keys for composite FKs from timetable_entries
    CONSTRAINT uq_teaching_requirements_term_id UNIQUE (academic_term_id, id),
    CONSTRAINT uq_teaching_requirements_id_batch_subject UNIQUE (id, batch_id, subject_id),
    CONSTRAINT fk_teaching_requirements_term
        FOREIGN KEY (academic_term_id) REFERENCES academic_terms (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_teaching_requirements_batch
        FOREIGN KEY (batch_id) REFERENCES batches (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_teaching_requirements_subject
        FOREIGN KEY (subject_id) REFERENCES subjects (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_teaching_requirements_faculty
        FOREIGN KEY (assigned_faculty_id) REFERENCES faculty (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT ck_teaching_requirements_sessions CHECK (sessions_per_week BETWEEN 1 AND 10),
    CONSTRAINT ck_teaching_requirements_periods CHECK (periods_per_session BETWEEN 1 AND 4),
    CONSTRAINT ck_teaching_requirements_room_type
        CHECK (required_room_type IN ('CLASSROOM', 'LABORATORY')),
    CONSTRAINT ck_teaching_requirements_priority CHECK (priority BETWEEN 1 AND 10),
    CONSTRAINT ck_teaching_requirements_active CHECK (active IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX ix_teaching_requirements_term_batch
    ON teaching_requirements (academic_term_id, batch_id);

-- -----------------------------------------------------------------------------
-- 12. timetables (lightweight versioning; institution-wide scope per term)
-- At most one ACTIVE timetable per academic_term via generated unique key.
-- -----------------------------------------------------------------------------
CREATE TABLE timetables (
    id                      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    academic_term_id        BIGINT UNSIGNED NOT NULL,
    name                    VARCHAR(128) NOT NULL,
    version_number          INT UNSIGNED NOT NULL,
    parent_timetable_id     BIGINT UNSIGNED NULL,
    status                  VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
    quality_score           DECIMAL(5,2) NULL,
    created_by_user_id      BIGINT UNSIGNED NULL,
    created_at              TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at              TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    active_term_key         BIGINT UNSIGNED
        GENERATED ALWAYS AS (
            CASE WHEN status = 'ACTIVE' THEN academic_term_id ELSE NULL END
        ) STORED,
    CONSTRAINT pk_timetables PRIMARY KEY (id),
    CONSTRAINT uq_timetables_term_version UNIQUE (academic_term_id, version_number),
    CONSTRAINT uq_timetables_one_active_per_term UNIQUE (active_term_key),
    -- Supports composite FKs (same-term parent + entry/solver term consistency)
    CONSTRAINT uq_timetables_term_id UNIQUE (academic_term_id, id),
    CONSTRAINT fk_timetables_term
        FOREIGN KEY (academic_term_id) REFERENCES academic_terms (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    -- Same-term parent: NULL parent allowed (MATCH SIMPLE); non-null parent must share academic_term_id
    CONSTRAINT fk_timetables_parent_same_term
        FOREIGN KEY (academic_term_id, parent_timetable_id)
        REFERENCES timetables (academic_term_id, id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_timetables_created_by
        FOREIGN KEY (created_by_user_id) REFERENCES users (id)
        ON UPDATE RESTRICT ON DELETE SET NULL,
    CONSTRAINT ck_timetables_status CHECK (status IN ('DRAFT', 'ACTIVE', 'ARCHIVED')),
    CONSTRAINT ck_timetables_version CHECK (version_number >= 1),
    CONSTRAINT ck_timetables_quality
        CHECK (quality_score IS NULL OR (quality_score >= 0 AND quality_score <= 100))
    -- Self-parent / ancestry cycles: NOT enforced by CHECK.
    -- MySQL ERROR 3818: CHECK cannot refer to an AUTO_INCREMENT column (id).
    -- Enforcement: Java TimetableService (planned) — direct self-parent, indirect
    -- cycles, same-term parent consistency (defense in depth beyond composite FK),
    -- and valid version relationships. See ADR-016 / Stage 2C migration incident.
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX ix_timetables_term_status ON timetables (academic_term_id, status);

-- -----------------------------------------------------------------------------
-- 13. timetable_entries
-- One row per occupied period; session_group_id links multi-period sessions.
-- academic_term_id + composite FKs enforce cross-term consistency with
-- timetables and teaching_requirements; (TR,batch,subject) composite FK
-- keeps denormalized batch/subject aligned with the requirement.
-- faculty_id/room_id remain denormalized for occupancy UNIQUEs (Java ensures
-- faculty qualification / room rules; optional assigned_faculty may be NULL).
-- -----------------------------------------------------------------------------
CREATE TABLE timetable_entries (
    id                          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    academic_term_id            BIGINT UNSIGNED NOT NULL,
    timetable_id                BIGINT UNSIGNED NOT NULL,
    teaching_requirement_id     BIGINT UNSIGNED NOT NULL,
    batch_id                    BIGINT UNSIGNED NOT NULL,
    subject_id                  BIGINT UNSIGNED NOT NULL,
    faculty_id                  BIGINT UNSIGNED NOT NULL,
    room_id                     BIGINT UNSIGNED NOT NULL,
    time_slot_id                BIGINT UNSIGNED NOT NULL,
    session_group_id            CHAR(36) NOT NULL COMMENT 'UUID linking multi-period session rows',
    period_offset               TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '0..periods_per_session-1',
    created_at                  TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    CONSTRAINT pk_timetable_entries PRIMARY KEY (id),
    CONSTRAINT uq_timetable_entries_faculty_slot UNIQUE (timetable_id, faculty_id, time_slot_id),
    CONSTRAINT uq_timetable_entries_batch_slot UNIQUE (timetable_id, batch_id, time_slot_id),
    CONSTRAINT uq_timetable_entries_room_slot UNIQUE (timetable_id, room_id, time_slot_id),
    CONSTRAINT uq_timetable_entries_id_slot UNIQUE (id, time_slot_id),
    CONSTRAINT fk_timetable_entries_timetable_term
        FOREIGN KEY (academic_term_id, timetable_id)
        REFERENCES timetables (academic_term_id, id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_timetable_entries_requirement_term
        FOREIGN KEY (academic_term_id, teaching_requirement_id)
        REFERENCES teaching_requirements (academic_term_id, id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_timetable_entries_requirement_batch_subject
        FOREIGN KEY (teaching_requirement_id, batch_id, subject_id)
        REFERENCES teaching_requirements (id, batch_id, subject_id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_timetable_entries_faculty
        FOREIGN KEY (faculty_id) REFERENCES faculty (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_timetable_entries_room
        FOREIGN KEY (room_id) REFERENCES rooms (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_timetable_entries_slot
        FOREIGN KEY (time_slot_id) REFERENCES time_slots (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT ck_timetable_entries_offset CHECK (period_offset < 4)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX ix_timetable_entries_timetable_faculty
    ON timetable_entries (timetable_id, faculty_id);
CREATE INDEX ix_timetable_entries_timetable_room
    ON timetable_entries (timetable_id, room_id);
CREATE INDEX ix_timetable_entries_timetable_batch
    ON timetable_entries (timetable_id, batch_id);
CREATE INDEX ix_timetable_entries_session_group
    ON timetable_entries (timetable_id, session_group_id);

-- -----------------------------------------------------------------------------
-- 14. faculty_leaves (full-day range + single-day partial)
-- -----------------------------------------------------------------------------
CREATE TABLE faculty_leaves (
    id                      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    faculty_id              BIGINT UNSIGNED NOT NULL,
    start_date              DATE NOT NULL,
    end_date                DATE NOT NULL,
    leave_type              VARCHAR(32) NOT NULL,
    start_time_slot_id      BIGINT UNSIGNED NULL,
    end_time_slot_id        BIGINT UNSIGNED NULL,
    reason                  VARCHAR(255) NULL,
    status                  VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    created_at              TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at              TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    CONSTRAINT pk_faculty_leaves PRIMARY KEY (id),
    CONSTRAINT fk_faculty_leaves_faculty
        FOREIGN KEY (faculty_id) REFERENCES faculty (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_faculty_leaves_start_slot
        FOREIGN KEY (start_time_slot_id) REFERENCES time_slots (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_faculty_leaves_end_slot
        FOREIGN KEY (end_time_slot_id) REFERENCES time_slots (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT ck_faculty_leaves_dates CHECK (start_date <= end_date),
    CONSTRAINT ck_faculty_leaves_type CHECK (leave_type IN ('FULL_DAY', 'PARTIAL_DAY')),
    CONSTRAINT ck_faculty_leaves_status
        CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED')),
    -- FULL_DAY: both slot FKs must be NULL (AND of IS NULL avoids UNKNOWN bypass).
    CONSTRAINT ck_faculty_leaves_full_day_slots CHECK (
        leave_type <> 'FULL_DAY'
        OR (start_time_slot_id IS NULL AND end_time_slot_id IS NULL)
    ),
    -- PARTIAL_DAY: same calendar day and both slots present (IS NOT NULL rejects NULL).
    CONSTRAINT ck_faculty_leaves_partial_day CHECK (
        leave_type <> 'PARTIAL_DAY'
        OR (
            start_date = end_date
            AND start_time_slot_id IS NOT NULL
            AND end_time_slot_id IS NOT NULL
        )
    )
    -- Java (planned): same weekday for both slots; period/time order;
    -- overlap detection among APPROVED leaves; only APPROVED affects substitutes.
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX ix_faculty_leaves_faculty_dates
    ON faculty_leaves (faculty_id, start_date, end_date);
CREATE INDEX ix_faculty_leaves_status
    ON faculty_leaves (status);

-- -----------------------------------------------------------------------------
-- 15. substitutions (date-specific exceptions; do not overwrite recurring entries)
-- time_slot_id denormalized but FK-tied to the original entry's slot.
-- Generated unique keys apply only to SUGGESTED/ACCEPTED so REJECTED/CANCELLED
-- history does not permanently block future assignments (NULLs in UNIQUE allowed).
-- -----------------------------------------------------------------------------
CREATE TABLE substitutions (
    id                          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    timetable_entry_id          BIGINT UNSIGNED NOT NULL,
    time_slot_id                BIGINT UNSIGNED NOT NULL,
    faculty_leave_id            BIGINT UNSIGNED NULL,
    substitute_faculty_id       BIGINT UNSIGNED NOT NULL,
    substitution_date           DATE NOT NULL,
    status                      VARCHAR(32) NOT NULL DEFAULT 'SUGGESTED',
    notes                       VARCHAR(255) NULL,
    created_at                  TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at                  TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    effective_entry_date_key VARCHAR(64)
        GENERATED ALWAYS AS (
            CASE
                WHEN status IN ('SUGGESTED', 'ACCEPTED')
                    THEN CONCAT(timetable_entry_id, ':', DATE_FORMAT(substitution_date, '%Y-%m-%d'))
                ELSE NULL
            END
        ) STORED,
    effective_faculty_slot_date_key VARCHAR(96)
        GENERATED ALWAYS AS (
            CASE
                WHEN status IN ('SUGGESTED', 'ACCEPTED')
                    THEN CONCAT(
                        substitute_faculty_id, ':',
                        time_slot_id, ':',
                        DATE_FORMAT(substitution_date, '%Y-%m-%d')
                    )
                ELSE NULL
            END
        ) STORED,
    CONSTRAINT pk_substitutions PRIMARY KEY (id),
    CONSTRAINT uq_substitutions_effective_entry_date UNIQUE (effective_entry_date_key),
    CONSTRAINT uq_substitutions_effective_faculty_slot_date
        UNIQUE (effective_faculty_slot_date_key),
    CONSTRAINT fk_substitutions_entry_slot
        FOREIGN KEY (timetable_entry_id, time_slot_id)
        REFERENCES timetable_entries (id, time_slot_id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_substitutions_leave
        FOREIGN KEY (faculty_leave_id) REFERENCES faculty_leaves (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_substitutions_faculty
        FOREIGN KEY (substitute_faculty_id) REFERENCES faculty (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT ck_substitutions_status
        CHECK (status IN ('SUGGESTED', 'ACCEPTED', 'REJECTED', 'CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX ix_substitutions_date_faculty
    ON substitutions (substitution_date, substitute_faculty_id);

-- -----------------------------------------------------------------------------
-- 16. solver_runs
-- -----------------------------------------------------------------------------
CREATE TABLE solver_runs (
    id                      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    academic_term_id        BIGINT UNSIGNED NOT NULL,
    timetable_id            BIGINT UNSIGNED NULL,
    algorithm_name          VARCHAR(64) NOT NULL,
    status                  VARCHAR(32) NOT NULL,
    started_at              TIMESTAMP(3) NOT NULL,
    finished_at             TIMESTAMP(3) NULL,
    duration_ms             BIGINT UNSIGNED NULL,
    scheduled_session_count INT UNSIGNED NULL,
    required_session_count  INT UNSIGNED NULL,
    hard_conflict_count     INT UNSIGNED NULL,
    quality_score           DECIMAL(5,2) NULL COMMENT 'Soft score; interpret with status',
    random_seed             BIGINT NULL,
    config_snapshot_json    JSON NULL,
    diagnostic_summary      VARCHAR(512) NULL,
    created_at              TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    CONSTRAINT pk_solver_runs PRIMARY KEY (id),
    CONSTRAINT fk_solver_runs_term
        FOREIGN KEY (academic_term_id) REFERENCES academic_terms (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    -- When timetable_id is set, it must belong to the same academic_term_id
    CONSTRAINT fk_solver_runs_timetable_term
        FOREIGN KEY (academic_term_id, timetable_id)
        REFERENCES timetables (academic_term_id, id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT ck_solver_runs_status CHECK (status IN (
        'RUNNING', 'COMPLETE', 'PARTIAL', 'TIMEOUT',
        'CANCELLED', 'PROVEN_INFEASIBLE', 'FAILED'
    )),
    CONSTRAINT ck_solver_runs_quality
        CHECK (quality_score IS NULL OR (quality_score >= 0 AND quality_score <= 100))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX ix_solver_runs_term_algorithm
    ON solver_runs (academic_term_id, algorithm_name);
CREATE INDEX ix_solver_runs_status
    ON solver_runs (status);

-- =============================================================================
-- End V001
-- Expected base table count: 16
-- =============================================================================
