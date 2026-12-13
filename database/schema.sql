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

CREATE UNIQUE INDEX IF NOT EXISTS one_admin_account
    ON user_account (global_role)
    WHERE global_role = 'admin';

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
-- A class group is (program_id, semester_id, section_code), not a stored row; section_code repeats per subject.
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
    -- Lock the section so the second writer sees the first committed slot.
    PERFORM 1
    FROM section
    WHERE section_id = NEW.section_id
    FOR UPDATE;
    -- PERFORM takes the lock without a result set.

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

-- Reject a recurring class and an exam date for the same section on the same
-- weekday while the class slot is effective. The service checks this too, but
-- the database trigger closes the race between concurrent writers.
CREATE OR REPLACE FUNCTION reject_class_exam_overlap()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    conflicting BOOLEAN;
BEGIN
    IF TG_TABLE_NAME = 'class_schedule' THEN
        SELECT EXISTS (
            SELECT 1
            FROM exam_datesheet exam
            WHERE exam.section_id = NEW.section_id
              AND lower(to_char(exam.exam_date, 'FMDay')) = lower(NEW.day_of_week)
              AND exam.exam_date >= NEW.effective_from
              AND (
                  NEW.effective_until IS NULL
                  OR exam.exam_date <= NEW.effective_until
              )
        ) INTO conflicting;
    ELSE
        SELECT EXISTS (
            SELECT 1
            FROM class_schedule schedule
            WHERE schedule.section_id = NEW.section_id
              AND lower(schedule.day_of_week) = lower(to_char(NEW.exam_date, 'FMDay'))
              AND NEW.exam_date >= schedule.effective_from
              AND (
                  schedule.effective_until IS NULL
                  OR NEW.exam_date <= schedule.effective_until
              )
        ) INTO conflicting;
    END IF;

    IF conflicting THEN
        RAISE EXCEPTION 'class schedule overlaps an exam date for this section'
            USING ERRCODE = '23P01';
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER class_schedule_reject_exam_overlap
BEFORE INSERT OR UPDATE OF section_id, day_of_week, effective_from, effective_until
ON class_schedule
FOR EACH ROW
EXECUTE FUNCTION reject_class_exam_overlap();

-- Exam datesheet: mid/final schedule the admin defines and publishes. Semester,
-- class code and weekday are derived, not stored.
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

CREATE TRIGGER exam_datesheet_reject_class_overlap
BEFORE INSERT OR UPDATE OF section_id, exam_date
ON exam_datesheet
FOR EACH ROW
EXECUTE FUNCTION reject_class_exam_overlap();

-- Assignments and submissions

-- Grading category vocabulary. Kept as rows, not column names,
-- a category is a value in grading_weight rather than a repeating group of columns.
CREATE TABLE IF NOT EXISTS weight_category (
    category_name TEXT PRIMARY KEY
        CHECK (category_name IN ('assignments', 'lab', 'quiz', 'project', 'midterm', 'final'))
);

COMMENT ON TABLE weight_category IS
    'Allowed grading categories: assignments, lab, quiz, project, midterm, final. Stored as rows so grading_weight stays normalized; presentation order belongs to the view.';

-- Six category rows per section total 100; the cross-row sum is checked in GradingWeightService.
-- Covers all graded work, not only assessment rows.
CREATE TABLE IF NOT EXISTS grading_weight (
    grading_weight_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    section_id INTEGER NOT NULL REFERENCES section (section_id),
    category_name TEXT NOT NULL REFERENCES weight_category (category_name),
    weight_percent NUMERIC(5, 2) NOT NULL CHECK (weight_percent >= 1 AND weight_percent <= 100),
    UNIQUE (section_id, category_name)
);

COMMENT ON TABLE grading_weight IS
    'Per-section weight for one grading category. Six rows per section must total 100 percent; the sum is cross-row and checked in GradingWeightService, not by a CHECK.';

CREATE OR REPLACE FUNCTION validate_grading_weight_set()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    affected_section_id INTEGER;
    weight_count INTEGER;
    weight_total NUMERIC(7, 2);
BEGIN
    affected_section_id := COALESCE(NEW.section_id, OLD.section_id);

    SELECT COUNT(*)::INTEGER, COALESCE(SUM(weight_percent), 0)
    INTO weight_count, weight_total
    FROM grading_weight
    WHERE section_id = affected_section_id;

    IF weight_count <> 6 OR weight_total <> 100 THEN
        RAISE EXCEPTION
            'section % must have exactly six grading weights totaling 100 percent',
            affected_section_id
            USING ERRCODE = '23514';
    END IF;

    RETURN NULL;
END;
$$;

CREATE CONSTRAINT TRIGGER grading_weight_set_is_valid
AFTER INSERT OR UPDATE OR DELETE ON grading_weight
DEFERRABLE INITIALLY DEFERRED
FOR EACH ROW
EXECUTE FUNCTION validate_grading_weight_set();

-- General assignments and labs: a deliverable students hand in as a file or physically, with its opens time and due date.
CREATE TABLE IF NOT EXISTS assignment (
    assignment_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    section_id INTEGER NOT NULL REFERENCES section (section_id),
    grading_weight_id INTEGER NOT NULL REFERENCES grading_weight (grading_weight_id),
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
    grading_weight_id INTEGER NOT NULL REFERENCES grading_weight (grading_weight_id),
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

-- Quiz and paper questions only; projects have none and are graded by viva.
-- Marks derive from assessment.max_marks; answer type comes from assessment.mode.
CREATE TABLE IF NOT EXISTS assessment_question (
    assessment_question_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    assessment_id INTEGER NOT NULL REFERENCES assessment (assessment_id),
    prompt TEXT NOT NULL,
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

-- One answer per question per attempt; MCQ sets assessment_option_id, written sets
-- text_answer, attachment uses files. Carries marks_awarded and teacher comment.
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

-- One row per demand of an assignment or assessment, which can require both types.
-- Exactly one parent is enforced here.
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

        -- PostgreSQL num_nonnulls: exactly one parent column must be non-null.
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

-- Overall result for one student's work, with its publication and correction stamps.
-- Exactly one parent: an assignment submission or an assessment attempt.
CREATE TABLE IF NOT EXISTS grade (
    grade_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    submission_id INTEGER REFERENCES assignment_submission (submission_id),
    assessment_attempt_id INTEGER REFERENCES assessment_attempt (assessment_attempt_id),
    graded_by INTEGER NOT NULL REFERENCES user_account (user_id),
    marks_awarded NUMERIC(5, 2) NOT NULL CHECK (marks_awarded >= 0),
    feedback TEXT,
    graded_at TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ,
    updated_by INTEGER NOT NULL REFERENCES user_account (user_id),
    updated_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT grade_exactly_one_parent CHECK (
        num_nonnulls(submission_id, assessment_attempt_id) = 1
    ),
    UNIQUE (submission_id),
    UNIQUE (assessment_attempt_id)

);

-- Viva for physical work: assignment submission or project attempt, one row per parent.
-- Required before publication; status 'absent' records a missed viva worth 0 marks.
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

-- File metadata with exactly one parent (submission, answer, assessment, material or
-- saved report); bytes live in object storage, never in this database.
CREATE TABLE IF NOT EXISTS file_record (
    file_record_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    submission_id INTEGER REFERENCES assignment_submission (submission_id) ,

    -- parent columns
    assessment_attempt_id INTEGER REFERENCES assessment_attempt (assessment_attempt_id),
    assessment_answer_id INTEGER REFERENCES assessment_answer (assessment_answer_id),
    assessment_id INTEGER REFERENCES assessment (assessment_id),
    learning_material_id INTEGER REFERENCES learning_material (learning_material_id),


    -- is this file a saved report
    saved_report_key TEXT,
    saved_by INTEGER REFERENCES user_account (user_id),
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
        num_nonnulls(submission_id, assessment_attempt_id, assessment_answer_id, assessment_id, learning_material_id, saved_report_key) = 1
    ),
    UNIQUE (saved_by, saved_report_key),
    -- separately added for readability
    UNIQUE (submission_id),
    UNIQUE (assessment_answer_id)
);

-- Student-teacher Q&A: a student asks in one section, optionally about an
-- assignment or an assessment; the section's teacher writes the one reply.
-- A question is resolved exactly when that reply exists.

CREATE TABLE IF NOT EXISTS question (
    question_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    section_id INTEGER NOT NULL REFERENCES section (section_id),
    assignment_id INTEGER REFERENCES assignment (assignment_id),
    assessment_id INTEGER REFERENCES assessment (assessment_id),
    student_id INTEGER NOT NULL REFERENCES user_account (user_id),
    title TEXT NOT NULL,
    body TEXT NOT NULL,
    visibility TEXT NOT NULL DEFAULT 'public' CHECK (visibility IN ('public', 'private')),
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT question_title_not_blank CHECK (title ~ '\S'),
    CONSTRAINT question_body_not_blank CHECK (body ~ '\S'),
    -- a question is about at most one linked item, never both
    CONSTRAINT question_at_most_one_link CHECK (num_nonnulls(assignment_id, assessment_id) <= 1)
);

-- The teacher's single answer to a question. UNIQUE (question_id) is the
-- one-reply-per-question rule, so a second reply is a 409, not a second row.
CREATE TABLE IF NOT EXISTS question_reply (
    question_reply_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    question_id INTEGER NOT NULL REFERENCES question (question_id),
    author_id INTEGER NOT NULL REFERENCES user_account (user_id),
    body TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT question_reply_body_not_blank CHECK (body ~ '\S'),
    UNIQUE (question_id)
);

-- Reports, transcript and CGPA

-- The fixed grade scale is mapped in report_course_result below.

-- One row per student, section and category.
-- Assignment grades live on submissions;
-- assessment grades live on attempts.
-- UNION ALL gives both the same shape before averaging each item's percentage.
-- Missing marks count as zero, matching the course-result rule.
CREATE OR REPLACE VIEW report_category_score AS
SELECT
    item.student_id,
    item.section_id,
    item.semester_id,
    item.category_name,
    COUNT(*) AS items_total,
    -- round the category percentage to two decimal places, using COALESCE to treat NULL as 0
    ROUND(
        100 * COALESCE(SUM(item.marks_awarded / item.max_marks), 0) / COUNT(*),
        2
    ) AS category_percent
-- derived table: every enrolled student paired with each assignment and assessment, marks attached through submission/attempt and grade
FROM (
    -- get all assignments with their marks and max_marks
    SELECT
        e.student_id,
        sec.section_id,
        sec.semester_id,
        gw.category_name,
        a.max_marks,
        g.marks_awarded
    FROM enrollment e
    JOIN section sec
        ON sec.section_id = e.section_id
    JOIN assignment a
        ON a.section_id = sec.section_id
    JOIN grading_weight gw
        ON gw.grading_weight_id = a.grading_weight_id
    LEFT JOIN assignment_submission subs -- keeps the row when nothing was submitted, so NULL marks score zero
        ON subs.assignment_id = a.assignment_id
       AND subs.student_id = e.student_id
    LEFT JOIN grade g
        ON g.submission_id = subs.submission_id
    UNION ALL

    -- get all assessments with their marks and max_marks
    SELECT
        e.student_id,
        sec.section_id,
        sec.semester_id,
        gw.category_name,
        a.max_marks,
        g.marks_awarded
    FROM enrollment e
    JOIN section sec
        ON sec.section_id = e.section_id
    JOIN assessment a
        ON a.section_id = sec.section_id
    JOIN grading_weight gw
        ON gw.grading_weight_id = a.grading_weight_id
    LEFT JOIN assessment_attempt att
        ON att.assessment_id = a.assessment_id
       AND att.student_id = e.student_id
    LEFT JOIN grade g
        ON g.assessment_attempt_id = att.assessment_attempt_id
) item
-- this groups by student, section, semester and category to calculate the average percentage for each category
-- this makes the COUNT(*) give the total number of items in that category for that student and section
GROUP BY item.student_id, item.section_id, item.semester_id, item.category_name;

COMMENT ON VIEW report_category_score IS
    'Per-student category percentage. Assignment and assessment grades are combined; missing grades contribute zero.';

-- One row per enrolled student and course offering.
-- Weighted categories produce the course percentage; the fixed proposal scale maps it to a letter and points.
-- A course is ready when both required paper exams have submitted, graded work.
--
--
CREATE OR REPLACE VIEW report_course_result AS
SELECT
    w.student_id,
    w.section_id,
    w.semester_id,
    w.credit_hours,
    w.course_percent,
    w.final,
    w.results_published_at,
    CASE
        WHEN w.course_percent >= 85 THEN 'A'
        WHEN w.course_percent >= 80 THEN 'A-'
        WHEN w.course_percent >= 75 THEN 'B+'
        WHEN w.course_percent >= 70 THEN 'B'
        WHEN w.course_percent >= 65 THEN 'C+'
        WHEN w.course_percent >= 60 THEN 'C'
        WHEN w.course_percent >= 55 THEN 'D+'
        WHEN w.course_percent >= 50 THEN 'D'
        ELSE 'F'
    END AS grade_letter,
    CASE
        WHEN w.course_percent >= 85 THEN 4.00
        WHEN w.course_percent >= 80 THEN 3.75
        WHEN w.course_percent >= 75 THEN 3.50
        WHEN w.course_percent >= 70 THEN 3.00
        WHEN w.course_percent >= 65 THEN 2.50
        WHEN w.course_percent >= 60 THEN 2.00
        WHEN w.course_percent >= 55 THEN 1.50
        WHEN w.course_percent >= 50 THEN 1.00
        ELSE 0.00
    END::NUMERIC(3, 2) AS grade_points
FROM (
    SELECT
        e.student_id,
        sec.section_id,
        sec.semester_id,
        sub.credit_hours,
        sec.results_published_at,
        ROUND(COALESCE(SUM(cs.category_percent * gw.weight_percent / 100), 0), 2) AS course_percent,
        (
        -- a midterm and final are required for a course to be ready;
        -- the section may have no mid/final, in which case the course is not ready
            EXISTS (
                SELECT 1
                FROM assessment a
                JOIN assessment_attempt att
                    ON att.assessment_id = a.assessment_id
                   AND att.student_id = e.student_id
                JOIN grade g
                    ON g.assessment_attempt_id = att.assessment_attempt_id
                WHERE a.section_id = sec.section_id
                  AND a.kind = 'midterm'
                  AND att.submitted_at IS NOT NULL
            )
            -- check for final
            AND EXISTS (
                SELECT 1
                FROM assessment a
                JOIN assessment_attempt att
                    ON att.assessment_id = a.assessment_id
                   AND att.student_id = e.student_id
                JOIN grade g
                    ON g.assessment_attempt_id = att.assessment_attempt_id
                WHERE a.section_id = sec.section_id
                  AND a.kind = 'final'
                  AND att.submitted_at IS NOT NULL
            )
        ) AS final
    FROM enrollment e
    JOIN section sec
        ON sec.section_id = e.section_id
    JOIN subject sub
        ON sub.subject_id = sec.subject_id
    JOIN grading_weight gw
        ON gw.section_id = sec.section_id
    LEFT JOIN report_category_score cs
        ON cs.section_id = sec.section_id
       AND cs.category_name = gw.category_name
       AND cs.student_id = e.student_id
    GROUP BY e.student_id, sec.section_id, sec.semester_id, sub.credit_hours, sec.results_published_at
) w;

COMMENT ON VIEW report_course_result IS
    'One student-course result: category-weighted percentage, proposal grade, and readiness requiring submitted, graded midterm and final work.';
COMMENT ON COLUMN report_course_result.results_published_at IS
    'Section-level results publication stamp. Null until the section publishes.';



-- Get semester GPA for each student.
-- The semester GPA is the weighted average of the grade points for all courses taken in that semester, weighted by credit hours. Only courses with published results are included in the calculation.

CREATE OR REPLACE VIEW report_semester_gpa AS
SELECT r.student_id,
    r.semester_id,
    SUM(r.credit_hours) AS total_credits,
    SUM(r.grade_points * r.credit_hours) AS total_quality_points,
    ROUND(
        SUM(r.grade_points * r.credit_hours) / SUM(r.credit_hours),
        2
    ) AS semester_gpa
FROM report_course_result r
WHERE r.final
  AND r.results_published_at IS NOT NULL
GROUP BY r.student_id, r.semester_id;

-- One row per student: the credit-weighted average across all published final courses.
CREATE OR REPLACE VIEW report_student_cgpa AS
SELECT r.student_id,
    SUM(r.credit_hours) AS total_credits,
    SUM(r.grade_points * r.credit_hours) AS total_quality_points,
    ROUND(
        SUM(r.grade_points * r.credit_hours) / SUM(r.credit_hours),
        2
    ) AS cgpa
FROM report_course_result r
WHERE r.final
  AND r.results_published_at IS NOT NULL
GROUP BY r.student_id; -- this gives the cumulative GPA for each student across all semesters with published results.

CREATE OR REPLACE VIEW report_enrollment_summary AS
SELECT s.section_id,
    s.section_code,
    s.semester_id,
    s.subject_id,
    s.program_id,

    -- so does not repeat a student/teacher who is enrolled in multiple sections of the same course
    COUNT(DISTINCT(e.student_id)) AS enrolled_students,
    COUNT(DISTINCT(ts.teacher_id)) AS assigned_teachers
FROM section s
LEFT JOIN enrollment e
    -- count is zero for a section with no students
    ON e.section_id = s.section_id
LEFT JOIN teacher_section ts
    -- count is zero for a section with no teachers
    ON ts.section_id = s.section_id
GROUP BY s.section_id, s.section_code, s.semester_id, s.subject_id, s.program_id;
