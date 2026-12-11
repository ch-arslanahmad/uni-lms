# backend

Spring Boot API between the React app and PostgreSQL.

> **Storage engine (decision 35):** the file-storage module uses **SeaweedFS**, not MinIO. `minio/minio` was archived on 25 April 2026 and is no longer maintained; SeaweedFS is Apache-2.0, widely used and actively developed. The backend talks S3 through AWS SDK v2 with generic `APP_STORAGE_*` settings, so swapping engines later is a config change, not a code change.

## Responsibilities

- Authentication and role checks (student, teacher, super admin).
- Transactions for atomic writes, including grading submissions and assessment attempts, updating project vivas, and CSV import.
- Query filtering by section membership.

## Current state

- Spring Boot scaffold, nine core academic models/mappers and five course-content/schedule/datesheet persistence models/mappers are present, alongside the `Role` type handler.
- 128 OpenAPI operations are defined across core/auth, course content, class schedules, exam datesheets, assignments, assessments, submissions, grading, student-teacher Q&A, bulk CSV transfer and reports.
- Authentication and RBAC are implemented: cookie JWT login, `/api/auth/me`, and 112 per-method role and ownership checks across the API delegates. The auth delegate has none, because login is the only public path.
- `openapi.yaml` is the contract source. It generates the interfaces; the delegates implement them and carry the guards.
- The content, schedule and exam-datesheet backend uses the proposal entities: `announcement`, `learning_material`, `calendar_event`, `class_schedule`, and admin-owned `exam_datesheet`. The public datesheet is a query over published entries; `semester.datesheetPublished` is derived, not stored, so it cannot disagree with the entries it summarises.
- Student-teacher Q&A is implemented: section-scoped questions with public/private visibility, an optional link to one assignment or assessment, and the assigned teacher's single reply; a question is resolved exactly when that reply exists.
- Admin-only bulk CSV transfer is implemented: import, export and header-only templates for users, enrolments and subjects. Imports are all-or-nothing, and a user import returns one-time credentials in its JSON response.

## Module 7 file storage

- Files use SeaweedFS through its private S3-compatible API and the backend proxies both upload and download. Clients never receive bucket credentials or presigned URLs.
- `POST /api/files` accepts multipart field `file` plus `parentType` and `parentId`; supported typed parents are `submission`, `assessment_attempt`, `assessment_answer`, `assessment`, and `learning_material`. `GET /api/files/{fileRecordId}` streams the bytes through the backend, and `DELETE` removes the record and object.
- Allowed uploads are PDF, DOCX, CSV, Markdown, and plain text. The file route caps uploads at 2 MiB; the global 5 MiB multipart cap remains for CSV imports.
- Storage configuration is environment-driven:

| Environment variable           | Local Compose value     | Purpose                                                                  |
| ------------------------------ | ----------------------- | ------------------------------------------------------------------------ |
| `APP_STORAGE_ENDPOINT`         | `http://seaweedfs:8333` | S3-compatible endpoint seen by the backend container                     |
| `APP_STORAGE_ACCESS_KEY`       | `admin`                 | Local S3 access key                                                      |
| `APP_STORAGE_SECRET_KEY`       | `secret`                | Local S3 secret; replace outside local development                       |
| `APP_STORAGE_BUCKET`           | `uni-files`             | Private bucket/container for objects                                     |
| `APP_STORAGE_PATH_STYLE`       | `true`                  | Use `endpoint/bucket/key` addressing                                     |
| `APP_STORAGE_REGION`           | `us-east-1`             | SDK signing-region label; SeaweedFS does not use it as a physical region |
| `APP_STORAGE_MAX_UPLOAD_BYTES` | `2097152`               | Optional service default, 2 MiB                                          |

Compose exposes SeaweedFS S3 on port `8333` and its master console on `9333`. Reconciliation must allow a grace period: the object write can happen before the `file_record` transaction commits.

For local setup, copy the repository's `.env.example` to `.env`:

```bash
cp .env.example .env
docker compose up -d
```

Compose reads the single `APP_STORAGE_*` source for SeaweedFS credentials, the bucket initializer, and the backend. `.env` is ignored and should contain real credentials outside this local example; `.env.example` documents the safe development defaults. For a host-side backend run, load the same values first with `set -a; . ./.env; set +a`.

## Rules

- No SQL in controllers. Controllers → services → repositories.
- Business rules that need session context live here; everything that must never be false lives in `../database/`.
- The frontend never connects to PostgreSQL directly.
- Report figures (grade points, quality points, SGPA, CGPA) are defined in `../database/README.md`.

## Assessment grading design

- `AssessmentService` validates assessment kind, mode, weight and time window. It derives each question's share from the assessment maximum; questions do not store their own marks.
- Attempt answers and viva records store the marks used to calculate an attempt's grade. `GradeService.saveAttemptGrade` validates those marks and calculates the total instead of trusting a client-supplied total. Written-answer marks cannot be changed after the grade is published.
- `VivaRecordService` owns the project-viva workflow: confirm the attempt belongs to a project assessment, use the authenticated caller as teacher, and enforce the conducted/absent rules. A project grade cannot be published until its viva record exists, and its viva cannot change after publication.
- PostgreSQL enforces row-level facts such as one attempt per student and assessment, valid parent relationships, and absent-viva rows having no conducted time and zero marks. Session-dependent rules stay in the services and delegate authorization checks.

## CSV transfer design

- Every import validates the header and all rows before it writes: any row error means the whole file is rejected, and all row errors come back in one response. Row numbers are 1-based with the header excluded; file-level problems (header mismatch, no data rows, over 5000 rows) arrive as a single row-0 error. One `@Transactional` per import keeps the write atomic.
- A user has no username column in the CSV, so the username is derived from the email local-part and a collision is a row error. Each imported account gets a cryptographically random one-time password (never `java.util.Random`); only its BCrypt hash is stored and the plaintext is returned once, in the `credentials` array of the response.
- Enrolments are resolved by natural key: `student_roll_no` is the student's user id, `term_name` is `semester.term_year`, and `class_section_code` is `section.section_code`. Term names repeat across semesters in the data, and a section code repeats across subjects in a term, so a row is only accepted when term, code and roll number single out exactly one section and one student.
- Exports and templates are written with Apache Commons CSV (RFC 4180 quoting), so a comma, a quote or a line break inside a field survives the round trip. A cell starting with `=`, `+`, `-` or `@` is prefixed with an apostrophe: Excel would otherwise evaluate it as a formula when the admin opens the file.
- Duplicates are rejected as row errors. The unique keys in the database stay the real guard, so two simultaneous imports racing past the pre-checks end in a 409 and a rollback rather than a duplicate row.

## Reports design

- Report calculations live in `../database/schema.sql` as five views; this API reads them and adds the joins those views deliberately omit (student names, subject and program labels, semester numbers). No GPA arithmetic is duplicated in Java.
- The gradebook shows a section's students with category percentages and the weighted course result. It is a teacher's working view, so it shows unpublished figures; `section.results_published_at` decides what students see.
- A student's transcript lists only `final` courses in published sections. SGPA comes from `report_semester_gpa` grouped by `semester_id`, not `semester_no`, so different semester records for the same year are not merged. CGPA comes from `report_student_cgpa` across all semesters.
- The enrolment summary is an administrative report over `report_enrollment_summary`, filterable by semester, program or subject. It counts distinct students and distinct teachers, so the two counts stay independent.
- Result publication is a stamp on the section, not on each grade: `publishSectionResults` stamps the pair only when it is currently null and `retractSectionResults` clears it, so both a double publish and a double retract are a 409. Retracting drops final courses out of student-facing reports immediately, because those views filter on the stamp.

## Authentication

- `POST /api/auth/login` and `GET /api/datesheet` are public. Login accepts a username **or** an email plus a password; the datesheet returns only entries whose publication metadata is set.
- Login returns a HS256 JWT: `sub` = user id, `username`, `role`, `exp` = 2 hours. The server sets it as the httpOnly `jwt_token` cookie and returns the same token in the body; the cookie is what `CookieBearerTokenResolver` reads on later requests.
- The API is stateless. No session is created and nothing is stored server-side to revoke: the token lives at most 2 hours, and the client logs out by discarding it or clearing the cookie.
- An unknown login, a wrong password, and a disabled account all return the **same** 401 body. A different response per case is an account-enumeration oracle.
- `GET /api/auth/me` loads the row by the id in the token, so the returned role and disabled flag are current, never a copy of the claim.

## Delivery sequence

Implementation follows dependency order. A module begins only after its prerequisites have been verified. Modules that share a session are built in the order listed.

| Module                                           | Scope                                                                                     | Prerequisites |
| ------------------------------------------------ | ----------------------------------------------------------------------------------------- | ------------- |
| 0 Core sync                                      | Baseline schema and API alignment                                                         | None          |
| 1 Authentication and role-based access control   | Login, profile, and per-method authorization                                              | 0             |
| 2 Course content, timetable, and exam datesheet  | Proposal-aligned course content, recurring schedules, and admin-owned mid/final datesheet | 1             |
| 3 Assessments, submissions, grading, and results | Proposal-aligned assignments, assessments, submissions, grading, and result publication   | 1, 2          |
| 4 Student-teacher questions and answers          | Section-scoped questions and replies                                                      | 1             |
| 5 CSV import and export                          | Bulk transfer of users, subjects, and enrollments                                         | 0, 1          |
| 6 Reports, transcript, and CGPA                  | Administrative and student reports                                                        | 1, 3          |
| 7 Object storage and file handling               | SeaweedFS S3 object storage and file attachments                                          | 2, 3, 5, 6    |

Module 3 follows Module 2 because its paper midterm/final assessments and course workflows depend on the proposal-aligned academic schedule. The datesheet is not generated from assessments: a paper exam needs no submission record, so assessments cannot be its source. There is no persisted semester publication flag; the centrally administered `exam_datesheet` table is the datesheet source of truth.

Modules 6 and 7 are never paired with other work. Module 7 adds an external service and builds on the proposal's `attachment` model. Module 6 verifies the figures Module 3 produced, so pairing it would hide which layer is wrong.

## Status codes

| Status | Meaning                                                                                  |
| ------ | ---------------------------------------------------------------------------------------- |
| 400    | The request body is missing a required field or fails validation                         |
| 401    | No token, malformed token, bad signature, expired token, or login rejected               |
| 403    | Authenticated, but the role or ownership rule refused                                    |
| 404    | The path or the row does not exist                                                       |
| 409    | The write conflicts with existing data: a unique key, a foreign key, or a database check |

## Testing

Proof does not require test code. With the app running from source

```bash
env -u JWT_SECRET ./mvnw -q spring-boot:run
```

every rule here can be checked black-box with `curl`, an HTTP client such as Postman, or a browser:

```bash
curl -c /tmp/admin.jar -H 'Content-Type: application/json' \
  -d '{"login":"admin001","password":"Pass@123"}' http://localhost:8080/api/auth/login
curl -b /tmp/admin.jar -o /dev/null -w '%{http_code}\n' http://localhost:8080/api/users
```

`-c` stores the `jwt_token` cookie, `-b` sends it back. Automated tests are still worth having for regression, but a recorded curl run is valid proof for the Module 1 checks: login 200, wrong password 401, disabled account 401, student write 403, unassigned teacher 403, unenrolled student 403, missing id 404.

## Authorization matrix

| Resource                                                      | Read                                                                                                     | Write (POST / PUT / DELETE)                     |
| ------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------- | ----------------------------------------------- |
| departments, programs, subjects, program_curricula, semesters | any authenticated role                                                                                   | admin only                                      |
| users                                                         | admin only                                                                                               | admin only                                      |
| sections                                                      | admin: every section; teacher: the sections assigned to them; student: the sections they are enrolled in | admin only                                      |
| teacher_sections                                              | admin, and the teacher named in the row                                                                  | admin only                                      |
| enrollments                                                   | admin, the student named in the row, or a teacher of its section                                         | admin only                                      |
| announcements, learning materials, calendar events            | admin, assigned teacher, or enrolled student                                                             | assigned teacher for its section                |
| class schedules                                               | admin, assigned teacher, or enrolled student                                                             | admin only                                      |
| exam datesheet                                                | public: published entries only; admin: all rows                                                          | admin only                                      |
| questions, question replies                                   | admin, assigned teacher, or enrolled student (students see public questions plus their own private ones) | enrolled student asks; assigned teacher replies |
| transfer import/export/templates                              | admin only                                                                                               | admin only                                      |
| section gradebooks                                            | admin, and the teacher assigned to the section                                                           | none; read-only report                          |
| student results, transcripts and CGPA                         | the student themselves, or an admin                                                                      | none; read-only report                          |
| enrolment summary                                             | admin only                                                                                               | none; read-only report                          |
| section result publication                                    | admin, and the teacher assigned to the section                                                           | admin, or the teacher assigned to the section   |

A `section` is one course taught to one class group in a term; see `../database/README.md` for the vocabulary. `teacher_section` therefore records "this teacher teaches this course to this class group", not a class-adviser role.

## Ownership rules

- Teacher: `teacher_section.teacher_id` must match the caller.
- Student: `enrollment.student_id` must match the caller.
- Both are expressed once, on the method, through a Spring bean that answers a boolean. They cannot live in the URL rules: a URL pattern sees neither the path variable nor the database.
- A resource that exists returns 403 to a caller who does not own it, and 404 only when the id never existed.

## Decisions

- JWT only, no refresh tokens. Refresh needs storage, rotation and revocation; none of it is used before the 24-hour submission window ends.
- The revocation trade-off: disabling an account takes effect at next login, and an already-issued token lives at most 2 hours. Stated, not hidden.
- `JWT_SECRET` is read from the environment; a development-only fallback exists so the app starts on a fresh checkout.
