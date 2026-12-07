-- uni-lms PostgreSQL schema.
-- Tables, keys and constraints, plus the timetable overlap trigger.
-- Role-only checks are deferred to the trigger checkpoint.

-- Class schedule overlap is checked by a trigger and GiST exclusion constraints.
-- btree_gist supplies scalar equality support for the exclusion constraints.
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

-- Course content, timetable and the exam datesheet

CREATE TABLE IF NOT EXISTS announcement (
    announcement_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    section_id INTEGER NOT NULL REFERENCES section (section_id),
    title TEXT NOT NULL,
    body TEXT NOT NULL,
    posted_by INTEGER NOT NULL REFERENCES user_account (user_id),
    posted_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT announcement_title_not_blank CHECK (title ~ '\S'),
    CONSTRAINT announcement_body_not_blank CHECK (body ~ '\S')
);

CREATE TABLE IF NOT EXISTS learning_material (
    learning_material_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    section_id INTEGER NOT NULL REFERENCES section (section_id),
    title TEXT NOT NULL,
    link_url TEXT,
    posted_by INTEGER NOT NULL REFERENCES user_account (user_id),
    posted_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT learning_material_title_not_blank CHECK (title ~ '\S')
);

CREATE TABLE IF NOT EXISTS calendar_event (
    calendar_event_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    section_id INTEGER NOT NULL REFERENCES section (section_id),
    title TEXT NOT NULL,
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ NOT NULL,
    room TEXT,
    created_by INTEGER NOT NULL REFERENCES user_account (user_id),
    CONSTRAINT calendar_event_title_not_blank CHECK (title ~ '\S'),
    CONSTRAINT calendar_event_end_after_start CHECK (ends_at > starts_at)
);

CREATE TABLE IF NOT EXISTS class_schedule (
    class_schedule_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    section_id INTEGER NOT NULL REFERENCES section (section_id),
    teacher_id INTEGER NOT NULL REFERENCES user_account (user_id),
    day_of_week TEXT NOT NULL CHECK (
        day_of_week IN (
            'monday', 'tuesday', 'wednesday', 'thursday',
            'friday', 'saturday', 'sunday'
        )
    ),
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    room TEXT,
    effective_from DATE NOT NULL,
    effective_until DATE,
    created_by INTEGER NOT NULL REFERENCES user_account (user_id),
    CONSTRAINT class_schedule_end_after_start CHECK (end_time > start_time),
    CONSTRAINT class_schedule_valid_effective_dates CHECK (
        effective_until IS NULL OR effective_until >= effective_from
    ),
    CONSTRAINT class_schedule_section_no_overlap EXCLUDE USING gist (
        section_id WITH =,
        day_of_week WITH =,
        daterange(effective_from, effective_until, '[]') WITH &&,
        tsrange(DATE '2000-01-01' + start_time, DATE '2000-01-01' + end_time) WITH &&
    ),
    CONSTRAINT class_schedule_teacher_no_overlap EXCLUDE USING gist (
        teacher_id WITH =,
        day_of_week WITH =,
        daterange(effective_from, effective_until, '[]') WITH &&,
        tsrange(DATE '2000-01-01' + start_time, DATE '2000-01-01' + end_time) WITH &&
    ),
    CONSTRAINT class_schedule_room_no_overlap EXCLUDE USING gist (
        room WITH =,
        day_of_week WITH =,
        daterange(effective_from, effective_until, '[]') WITH &&,
        tsrange(DATE '2000-01-01' + start_time, DATE '2000-01-01' + end_time) WITH &&
    ) WHERE (room IS NOT NULL)
);

-- Serialize writes for a section and reject overlapping weekly schedule slots.
-- The section exclusion constraint above remains an independent safeguard.
CREATE OR REPLACE FUNCTION reject_overlapping_class_schedule()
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
        FROM class_schedule existing
        WHERE existing.section_id = NEW.section_id
          AND existing.day_of_week = NEW.day_of_week
          AND existing.class_schedule_id IS DISTINCT FROM NEW.class_schedule_id
          AND daterange(existing.effective_from, existing.effective_until, '[]')
              && daterange(NEW.effective_from, NEW.effective_until, '[]')
          AND tsrange(
                DATE '2000-01-01' + existing.start_time,
                DATE '2000-01-01' + existing.end_time
              ) && tsrange(
                DATE '2000-01-01' + NEW.start_time,
                DATE '2000-01-01' + NEW.end_time
              )
    ) THEN
        RAISE EXCEPTION 'class schedule overlaps another slot for this section and weekday'
            USING ERRCODE = '23P01';
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER class_schedule_reject_overlap
BEFORE INSERT OR UPDATE OF section_id, day_of_week, start_time, end_time, effective_from, effective_until
ON class_schedule
FOR EACH ROW
EXECUTE FUNCTION reject_overlapping_class_schedule();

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

-- Assignments and submissions

-- Per-section grading scheme: which categories exist for a class section and what percent each is worth.
-- (set by teacher)
CREATE TABLE IF NOT EXISTS assessment_weight (
    assessment_weight_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    section_id INTEGER NOT NULL REFERENCES section (section_id),
    category_name TEXT NOT NULL CHECK (category_name IN ('assignments', 'lab', 'quiz', 'project', 'midterm', 'final')),
    weight_percent NUMERIC(5, 2) NOT NULL CHECK (weight_percent >= 1 AND weight_percent <= 100),
    UNIQUE (section_id, category_name)
);

COMMENT ON TABLE assessment_weight IS
    'Per-section weight category. A section''s rows must total 100 percent; the sum is checked in the service, not here. Display order is the vocabulary order in the CHECK above; the view owns presentation.';

-- General assignments and labs: a deliverable students hand in as a file or physically, with its opens time and due date.
CREATE TABLE IF NOT EXISTS assignment (
    assignment_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    section_id INTEGER NOT NULL REFERENCES section (section_id),
    assessment_weight_id INTEGER NOT NULL REFERENCES assessment_weight (assessment_weight_id),
    title TEXT NOT NULL CHECK (title ~ '\S'),
    instructions TEXT,
    max_marks NUMERIC(5, 2) NOT NULL CHECK (max_marks > 0),
    opens_at TIMESTAMPTZ NOT NULL,
    deadline TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ,
    created_by INTEGER NOT NULL REFERENCES user_account (user_id),
    -- constraint to keep the due date at or after the opens time
    CONSTRAINT assignment_deadline_window CHECK (opens_at <= deadline)
);

-- Assessments: quizzes, midterms, finals and projects, and the attempts made against them.

-- A quiz, midterm, final or project, run either as questions (mcq) or as paper/upload work.
CREATE TABLE IF NOT EXISTS assessment (
    assessment_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    section_id INTEGER NOT NULL REFERENCES section (section_id),
    assessment_weight_id INTEGER NOT NULL REFERENCES assessment_weight (assessment_weight_id),
    title TEXT NOT NULL,
    instructions TEXT,
    kind TEXT NOT NULL CHECK (kind IN ('quiz', 'midterm', 'final', 'project')),
    mode TEXT NOT NULL CHECK (mode IN ('mcq', 'upload', 'paper')),
    physical_room TEXT,
    max_marks NUMERIC(5, 2) NOT NULL CHECK (max_marks > 0),
    opens_at TIMESTAMPTZ NOT NULL,
    deadline TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ,
    created_by INTEGER NOT NULL REFERENCES user_account (user_id),
    CONSTRAINT assessment_title_not_blank CHECK (title ~ '\S'),
    CONSTRAINT assessment_deadline_window CHECK (opens_at <= deadline),
    CONSTRAINT assessment_midterm_final_paper CHECK (kind NOT IN ('midterm', 'final') OR mode = 'paper'),
    CONSTRAINT assessment_physical_room CHECK (
        (mode = 'paper' AND physical_room IS NOT NULL AND physical_room ~ '\S') OR
        (mode <> 'paper' AND physical_room IS NULL)
    )
);

-- One question of an assessment: its type, prompt and marks. Not MCQ-only: an
-- mcq question has rows in assessment_option and is answered through
-- assessment_option_id, a written question is answered through text_answer,
-- and an attachment question is answered with files through assessment_answer_id.
-- Midterm and final papers are constrained to mode 'paper' on the assessment row.
CREATE TABLE IF NOT EXISTS assessment_question (
    assessment_question_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    assessment_id INTEGER NOT NULL REFERENCES assessment (assessment_id),
    question_type TEXT NOT NULL CHECK (question_type IN ('mcq', 'written', 'attachment')),
    prompt TEXT NOT NULL,
    marks NUMERIC(5, 2) NOT NULL CHECK (marks > 0),
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT assessment_question_prompt_not_blank CHECK (prompt ~ '\S')
);

-- One choice of an mcq question. is_correct marks the right option so the
-- attempt can be auto-marked; written and attachment questions have no rows here.
CREATE TABLE IF NOT EXISTS assessment_option (
    assessment_option_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    assessment_question_id INTEGER NOT NULL REFERENCES assessment_question (assessment_question_id),
    label TEXT NOT NULL,
    is_correct BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT assessment_option_label_not_blank CHECK (label ~ '\S')
);

-- attempt of assessment (quiz, project, mid/finals); submitted_at NULL means still in progress.
CREATE TABLE IF NOT EXISTS assessment_attempt (
    assessment_attempt_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    assessment_id INTEGER NOT NULL REFERENCES assessment (assessment_id),
    student_id INTEGER NOT NULL REFERENCES user_account (user_id),
    submitted_at TIMESTAMPTZ, -- NULL while the attempt is in progress
    UNIQUE (assessment_id, student_id) -- one attempt per student per assessment
);

-- One answer to one question in one attempt: an mcq answer sets
-- assessment_option_id, a written answer sets text_answer, an attachment answer
-- leaves both unset and attaches files through assessment_answer_id. Also carries
-- marks_awarded and the teacher's comment.
CREATE TABLE IF NOT EXISTS assessment_answer (
    assessment_answer_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    assessment_attempt_id INTEGER NOT NULL REFERENCES assessment_attempt (assessment_attempt_id),
    assessment_question_id INTEGER NOT NULL REFERENCES assessment_question (assessment_question_id),
    assessment_option_id INTEGER REFERENCES assessment_option (assessment_option_id), -- set by mcq answers
    text_answer TEXT, -- set by written answers
    marks_awarded NUMERIC(5, 2) NOT NULL DEFAULT 0 CHECK (marks_awarded >= 0),
    comment TEXT,
    CONSTRAINT assessment_answer_payload_not_both CHECK (
        NOT (assessment_option_id IS NOT NULL AND text_answer IS NOT NULL)
    ),
    UNIQUE (assessment_attempt_id, assessment_question_id)
);

-- What an assignment or assessment demands of the student, one row per demand:
-- written and attachment are separate rows, so one item can require both.
-- Exactly one parent (assignment or assessment) is enforced here.
CREATE TABLE IF NOT EXISTS requirement (
    requirement_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    assignment_id INTEGER REFERENCES assignment (assignment_id),
    assessment_id INTEGER REFERENCES assessment (assessment_id),
    requirement_type TEXT NOT NULL CHECK (requirement_type IN ('written', 'attachment')),
    is_required BOOLEAN NOT NULL,
    CONSTRAINT requirement_exactly_one_parent CHECK (
        (assignment_id IS NOT NULL AND assessment_id IS NULL)
        OR
        (assignment_id IS NULL AND assessment_id IS NOT NULL)

        -- PostgreSQL specfic syntax
        -- returns the number of non-null values isn the list of columns,
        -- 1 means only 1 non-null value needed.
        -- same as the above constraint
        -- num_nonnulls(assignment_id, assessment_id) = 1
    ),
    -----

    UNIQUE(assignment_id, requirement_type), -- so that one assignment can have at most one written and one attachment requirement
    UNIQUE(assessment_id, requirement_type) -- so that one assessment can have at most one written and one attachment requirement

);

-- One approved per-student deadline override on an assignment.
CREATE TABLE IF NOT EXISTS deadline_extension (
    deadline_extension_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    assignment_id INTEGER NOT NULL REFERENCES assignment (assignment_id),
    student_id INTEGER NOT NULL REFERENCES user_account (user_id),
    extended_until TIMESTAMPTZ NOT NULL,
    approved_by INTEGER NOT NULL REFERENCES user_account (user_id),
    approved_at TIMESTAMPTZ NOT NULL,
    reason TEXT NOT NULL,
    CONSTRAINT deadline_extension_reason_not_blank CHECK (reason ~ '\S'),
    UNIQUE (assignment_id, student_id)
);

-- One student's delivered work against an assignment.
CREATE TABLE IF NOT EXISTS assignment_submission (
    submission_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    assignment_id INTEGER NOT NULL REFERENCES assignment (assignment_id),
    student_id INTEGER NOT NULL REFERENCES user_account (user_id),
    submission_mode TEXT NOT NULL CHECK (submission_mode IN ('upload', 'physical')),
    first_submitted_at TIMESTAMPTZ NOT NULL,
    submitted_at TIMESTAMPTZ NOT NULL,
    is_locked BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT assignment_submission_first_before_submitted CHECK (first_submitted_at <= submitted_at),

    UNIQUE (assignment_id, student_id)

);

-- The mark recorded for one submission, with its publication state and any correction stamp.
CREATE TABLE IF NOT EXISTS grade (
    grade_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    submission_id INTEGER NOT NULL REFERENCES assignment_submission (submission_id),
    graded_by INTEGER NOT NULL REFERENCES user_account (user_id),
    marks_awarded NUMERIC(5, 2) NOT NULL CHECK (marks_awarded >= 0),
    feedback TEXT,
    graded_at TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ,
    updated_by INTEGER NOT NULL REFERENCES user_account (user_id),
    updated_at TIMESTAMPTZ NOT NULL,

    UNIQUE(submission_id)

);

-- The oral defense, part of the parent grading which are physical submission (assignment, lab, project, assessment).
-- A physical assignment viva points at the assignment_submission, a project viva at the assessment_attempt.
-- Exactly one parent and at most one viva per parent are enforced here.
-- Required before publication for physical assignments and projects: a row must
-- exist. status 'absent' records a missed viva and contributes 0 marks.
CREATE TABLE IF NOT EXISTS viva_record (
    viva_record_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    submission_id INTEGER REFERENCES assignment_submission (submission_id), -- physical assignment viva
    assessment_attempt_id INTEGER REFERENCES assessment_attempt (assessment_attempt_id), -- project viva
    teacher_id INTEGER NOT NULL REFERENCES user_account (user_id), -- who conducted or recorded the absence
    status TEXT NOT NULL CHECK (status IN ('conducted', 'absent')),
    conducted_at TIMESTAMPTZ, -- NULL when status = 'absent'
    marks_awarded NUMERIC(5, 2) NOT NULL CHECK (marks_awarded >= 0),
    room TEXT,
    comment TEXT,
    CONSTRAINT viva_record_status_consistency CHECK (
        (status = 'conducted' AND conducted_at IS NOT NULL) OR
        (status = 'absent' AND conducted_at IS NULL AND marks_awarded = 0)
    ),
    CONSTRAINT viva_record_exactly_one_parent CHECK (num_nonnulls(submission_id, assessment_attempt_id) = 1),

    UNIQUE (submission_id), -- so that one viva per physical assignment submission
    UNIQUE (assessment_attempt_id) -- so that one viva per assessment/assignment
);

-- File metadata; exactly one parent is enforced here:
-- assignment_submission or assessment_answer for students, assessment
-- (a teacher-posted file) or learning_material (course material) for teachers;
-- the bytes live in object storage, never in this database.
CREATE TABLE IF NOT EXISTS file_record (
    file_record_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    submission_id INTEGER REFERENCES assignment_submission (submission_id) ,
    assessment_answer_id INTEGER REFERENCES assessment_answer (assessment_answer_id),
    assessment_id INTEGER REFERENCES assessment (assessment_id),
    learning_material_id INTEGER REFERENCES learning_material (learning_material_id),
    original_name TEXT NOT NULL,
    stored_location TEXT,
    mime_type TEXT NOT NULL,
    byte_size INTEGER NOT NULL CHECK (byte_size >= 0),
    sha256 TEXT NOT NULL,
    uploaded_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT file_record_original_name_not_blank CHECK (original_name ~ '\S'),
    CONSTRAINT file_record_mime_type_not_blank CHECK (mime_type ~ '\S'),
    CONSTRAINT file_record_sha256_not_blank CHECK (sha256 ~ '\S'),
    CONSTRAINT file_record_exactly_one_parent CHECK (
        num_nonnulls(submission_id, assessment_answer_id, assessment_id, learning_material_id) = 1
    ),
    -- seperately added for readability
    UNIQUE (submission_id),
    UNIQUE (assessment_answer_id)
);
