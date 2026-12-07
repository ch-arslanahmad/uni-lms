-- uni-lms PostgreSQL schema.
-- Tables, keys and constraints, plus the timetable overlap trigger.
-- Role-only checks are deferred to the trigger checkpoint.

-- Timetable overlap rule: enforced twice on purpose. A trigger at the bottom of
-- this file implements the check taught in class; an exclusion constraint on
-- timetable_slot states the same rule declaratively, enabled by btree_gist.
CREATE EXTENSION IF NOT EXISTS btree_gist;

-- Academic structure

CREATE TABLE IF NOT EXISTS departments (
    department_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    department_code TEXT NOT NULL UNIQUE,
    department_name TEXT NOT NULL,
    CONSTRAINT department_code_not_blank CHECK (department_code ~ '\S'),
    CONSTRAINT department_name_not_blank CHECK (department_name ~ '\S')
);


CREATE TABLE IF NOT EXISTS user_account (
    user_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    department_id INTEGER REFERENCES departments (department_id), -- NULL allowed for admin
    username TEXT NOT NULL UNIQUE,
    email TEXT NOT NULL UNIQUE,
    full_name TEXT NOT NULL,
    global_role TEXT NOT NULL CHECK (global_role IN ('student', 'teacher', 'admin')),
    password_hash TEXT NOT NULL,
    disabled BOOLEAN NOT NULL, -- account is disabled or not
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT username_not_blank CHECK (username ~ '\S'),
    CONSTRAINT email_not_blank CHECK (email ~ '\S'),
    CONSTRAINT full_name_not_blank CHECK (full_name ~ '\S'),
    CONSTRAINT password_hash_not_blank CHECK (password_hash ~ '\S')
);

CREATE TABLE IF NOT EXISTS program (
    program_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    department_id INTEGER NOT NULL REFERENCES departments (department_id),
    program_code TEXT NOT NULL UNIQUE,
    name TEXT NOT NULL,
    program_type TEXT NOT NULL CHECK (program_type IN ('bs', 'ms', 'mphil', 'phd')),
    duration_years INTEGER NOT NULL CHECK (duration_years > 0),
    total_semesters INTEGER NOT NULL DEFAULT 8 CHECK (total_semesters = 2 * duration_years),
    CONSTRAINT program_code_not_blank CHECK (program_code ~ '\S'),
    CONSTRAINT program_name_not_blank CHECK (name ~ '\S')
);

CREATE TABLE IF NOT EXISTS subject (
    subject_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    department_id INTEGER NOT NULL REFERENCES departments (department_id),
    subject_code TEXT NOT NULL UNIQUE,
    title TEXT NOT NULL,
    credit_hours INTEGER NOT NULL CHECK (credit_hours > 0),
    CONSTRAINT subject_code_not_blank CHECK (subject_code ~ '\S'),
    CONSTRAINT subject_title_not_blank CHECK (title ~ '\S')
);

CREATE TABLE IF NOT EXISTS semester (
    semester_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    semester_no INTEGER NOT NULL CHECK (semester_no BETWEEN 1 AND 12),
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    is_active BOOLEAN NOT NULL,
    term_year TEXT GENERATED ALWAYS AS (
        CASE
            WHEN EXTRACT(MONTH FROM start_date) BETWEEN 1 AND 3 THEN 'winter'
            WHEN EXTRACT(MONTH FROM start_date) BETWEEN 4 AND 6 THEN 'spring'
            WHEN EXTRACT(MONTH FROM start_date) BETWEEN 7 AND 9 THEN 'summer'
            ELSE 'fall'
        END || '-' || EXTRACT(YEAR FROM start_date)::TEXT
    ) STORED,
    CHECK (end_date >= start_date),
    UNIQUE (semester_no, term_year)
);

CREATE TABLE IF NOT EXISTS section (
    section_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    subject_id INTEGER NOT NULL REFERENCES subject (subject_id),
    semester_id INTEGER NOT NULL REFERENCES semester (semester_id),
    program_id INTEGER NOT NULL REFERENCES program (program_id),
    section_code TEXT NOT NULL,
    results_published_at TIMESTAMPTZ,
    published_by INTEGER REFERENCES user_account (user_id),
    UNIQUE (program_id, semester_id, subject_id, section_code), -- one row per course, term, program and class group
    CONSTRAINT section_code_not_blank CHECK (section_code ~ '\S'),
    CONSTRAINT result_must_have_valid_date_publisher CHECK (
        (results_published_at IS NULL AND published_by IS NULL)
        OR (results_published_at IS NOT NULL AND published_by IS NOT NULL)
    )
);

-- we can create a view to get BSIET-1K, {Program, SemesterNo, SectionCode}.

-- a section row is one course offered to one class group in one term.
-- The class group (for example BSIET-1K-J) is identified by (program_id, semester_id, section_code) and is not stored as a row of its own, which is why the same section_code repeats once per subject.
COMMENT ON TABLE section IS
    'One course offered to one class group in one term. A class group is identified by (program_id, semester_id, section_code) and has no row of its own.';
COMMENT ON COLUMN section.section_code IS
    'Class-group label (J, K, L, ...) this course is taught to. Unique per (program_id, semester_id, subject_id), so the same label repeats across subjects for one class group and may be reused by another program.';

CREATE TABLE IF NOT EXISTS program_curriculum (
    program_curriculum_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    program_id INTEGER NOT NULL REFERENCES program (program_id),
    subject_id INTEGER NOT NULL REFERENCES subject (subject_id),
    program_semester_no INTEGER NOT NULL CHECK (program_semester_no BETWEEN 1 AND 12),
    UNIQUE (program_id, subject_id)
);

CREATE TABLE IF NOT EXISTS enrollment (
    enrollment_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    section_id INTEGER NOT NULL REFERENCES section (section_id),
    student_id INTEGER NOT NULL REFERENCES user_account (user_id),
    enrolled_at TIMESTAMPTZ NOT NULL,
    UNIQUE (section_id, student_id)
);

COMMENT ON COLUMN enrollment.student_id IS
    'Student taking this course in this section. Enrolment is per section, not per class group.';

CREATE TABLE IF NOT EXISTS teacher_section (
    teacher_section_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    section_id INTEGER NOT NULL REFERENCES section (section_id),
    teacher_id INTEGER NOT NULL REFERENCES user_account (user_id),
    assigned_by INTEGER NOT NULL REFERENCES user_account (user_id),
    assigned_at TIMESTAMPTZ NOT NULL,
    UNIQUE (section_id, teacher_id)
);

COMMENT ON TABLE teacher_section IS
    'Teacher of one course in one section. This is instructional responsibility, not a class-adviser role.';
COMMENT ON COLUMN teacher_section.teacher_id IS
    'Teacher assigned to this section row. One row per teacher, so a section may have several teachers.';

-- Course content, timetable and the semester datesheet flag

CREATE TABLE IF NOT EXISTS announcement (
    announcement_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    section_id INTEGER NOT NULL REFERENCES section (section_id),
    title TEXT NOT NULL,
    body TEXT NOT NULL,
    created_by INTEGER NOT NULL REFERENCES user_account (user_id),
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT announcement_title_not_blank CHECK (title ~ '\S'),
    CONSTRAINT announcement_body_not_blank CHECK (body ~ '\S')
);

CREATE TABLE IF NOT EXISTS course_material (
    material_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    section_id INTEGER NOT NULL REFERENCES section (section_id),
    name TEXT NOT NULL,
    material_type TEXT NOT NULL CHECK (material_type IN ('link', 'file')),
    external_url TEXT,
    file_id INTEGER, -- nullable; the stored_file FK lands in Module 4
    uploaded_by INTEGER NOT NULL REFERENCES user_account (user_id),
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT material_name_not_blank CHECK (name ~ '\S'),
    -- A file material gets its CHECK when stored_file exists.
    CONSTRAINT material_link_requires_url CHECK (
        material_type <> 'link' OR external_url IS NOT NULL
    )
);

CREATE TABLE IF NOT EXISTS course_event (
    event_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    section_id INTEGER NOT NULL REFERENCES section (section_id),
    title TEXT NOT NULL,
    start_at TIMESTAMPTZ NOT NULL,
    end_at TIMESTAMPTZ NOT NULL,
    room TEXT,
    created_by INTEGER NOT NULL REFERENCES user_account (user_id),
    CONSTRAINT event_title_not_blank CHECK (title ~ '\S'),
    CONSTRAINT event_end_not_before_start CHECK (end_at >= start_at)
);

CREATE TABLE IF NOT EXISTS timetable_slot (
    slot_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    section_id INTEGER NOT NULL REFERENCES section (section_id),
    day_of_week TEXT NOT NULL CHECK (
        day_of_week IN (
            'monday', 'tuesday', 'wednesday', 'thursday',
            'friday', 'saturday', 'sunday'
        )
    ),
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    room TEXT,
    CONSTRAINT timetable_end_after_start CHECK (end_time > start_time),
    -- Prevent overlapping slots for one section on one weekday.
    -- The fixed date turns TIME values into a range;
    -- btree_gist supplies equality support for section_id and day_of_week in this GiST exclusion constraint.
    CONSTRAINT timetable_section_no_overlap EXCLUDE USING gist (
        section_id WITH =,
        day_of_week WITH =,
        tsrange(
            DATE '2000-01-01' + start_time, -- date is irrelevant, just a fixed date to convert TIME to TIMESTAMP
            DATE '2000-01-01' + end_time
        ) WITH &&
    )
);

-- More conventional implementation of the same rule: serialize timetable writes for a section, then reject an overlapping slot.
-- The exclusion constraint above remains as PostgreSQL's declarative safeguard; the redundancy is intentional so both approaches are present in the project (for learning purposes).
CREATE OR REPLACE FUNCTION reject_overlapping_timetable_slot()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    -- Concurrent writes for the same section wait here, so the second check sees the first transaction's committed slot.
    PERFORM 1
    FROM section
    WHERE section_id = NEW.section_id
    FOR UPDATE;
    -- we use PERFORM because we don't need the result, just the lock this provides (in MYSQL we would use SELECT ... FOR UPDATE)

    IF EXISTS (
        SELECT 1
        FROM timetable_slot existing
        WHERE existing.section_id = NEW.section_id
          AND existing.day_of_week = NEW.day_of_week
          AND existing.slot_id IS DISTINCT FROM NEW.slot_id
          AND tsrange(
                DATE '2000-01-01' + existing.start_time,
                DATE '2000-01-01' + existing.end_time
              ) && tsrange(
                DATE '2000-01-01' + NEW.start_time,
                DATE '2000-01-01' + NEW.end_time
              )
    ) THEN
        RAISE EXCEPTION 'timetable slot overlaps another slot for this section and weekday'
            USING ERRCODE = '23P01';
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER timetable_slot_reject_overlap
BEFORE INSERT OR UPDATE OF section_id, day_of_week, start_time, end_time
ON timetable_slot
FOR EACH ROW
EXECUTE FUNCTION reject_overlapping_timetable_slot();

-- Exam datesheet: the mid/final schedule the admin defines and publishes.
-- The semester, class code (<subject_code>-<section_code>) and weekday are
-- derived from the section and exam_date, so none are stored.
CREATE TABLE IF NOT EXISTS exam_datesheet (
    exam_datesheet_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    section_id INTEGER NOT NULL,
    exam_type TEXT NOT NULL CHECK (exam_type IN ('midterm', 'final')),
    exam_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    room TEXT NOT NULL,
    published_at TIMESTAMPTZ,
    published_by INTEGER REFERENCES user_account (user_id),
    CONSTRAINT exam_datesheet_section_fk
        FOREIGN KEY (section_id)
        REFERENCES section (section_id) ON DELETE RESTRICT,
    CONSTRAINT exam_datesheet_end_after_start CHECK (end_time > start_time),
    -- One midterm and one final per course offering.
    CONSTRAINT exam_datesheet_one_per_type UNIQUE (section_id, exam_type),
    -- Publication is both columns or neither.
    CONSTRAINT exam_datesheet_publish_pair CHECK (
        (published_at IS NULL AND published_by IS NULL)
        OR (published_at IS NOT NULL AND published_by IS NOT NULL)
    )
);

COMMENT ON TABLE exam_datesheet IS
    'Centrally defined midterm and final datesheet. Entries are visible to teachers and students only after publication.';
COMMENT ON COLUMN exam_datesheet.section_id IS
    'Course offering whose exam is scheduled. One midterm and one final per section.';
