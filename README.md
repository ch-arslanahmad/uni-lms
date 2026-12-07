# uni-lms

A university learning management system, where students, instructors and administrators share one platform for the full course lifecycle.

## Features

- **Students** enroll in courses, view announcements, submit assignments and track grades and retake results.
- **Instructors** manage course offerings, create and grade assignments, and publish announcements.
- **Administrators** maintain users, courses and enrollment, with validated data-entry forms behind every write.

The database and Spring Boot API cover the nine core academic tables plus the proposal-aligned course content, class schedule and exam datesheet tables. The React single-page app is the only client; it never talks to PostgreSQL directly.

## Stack

- **Frontend:** React + TypeScript
- **Backend:** Spring Boot + Spring Security
- **Database:** PostgreSQL
- **Containerization:** Docker Compose

## Structure

```
uni-lms/
├── frontend/   React + TypeScript app (Vite, Tailwind v4, shadcn/ui)
├── backend/    Spring Boot API (controllers → services → repositories)
├── database/   Schema, seeds, queries, reports, tests, docs
```

Each directory has its own README with the rules code there must follow — read it before writing code in that directory.

- [frontend/README.md](frontend/README.md), screens, phases, UI rules
- [backend/README.md](backend/README.md), layering, security, atomic ops
- [database/README.md](database/README.md), layout, schema/seed rules, tests

## Status (6 Dec 2026)

| Area | State |
| --- | --- |
| Frontend | Phase 1 complete. Role screens run on `src/mock/` with `localStorage`; Phase 2 HTTP wiring is pending. |
| Backend | 66 OpenAPI operations are defined. Core auth/RBAC and the content, schedule and exam-datesheet operations are implemented; the public datesheet exposes only published midterm/final rows. |
| Database | `schema.sql` has 14 tables (9 core + 5 course-content/schedule/datesheet). Those tables use the submitted proposal names and columns; `seed.sql` gives each 60 scenario-valid rows. |
| Verification | Fresh Docker database initialization and backend compile pass. Targeted curl proof covers publication, access control, CRUD mappings, and schedule conflict behavior. |
| Deliverables still open | Assessment and grading implementation, Crow's Foot ERD, final forms/reports set, file storage backend, and the DB queries, reports and constraint tests. |

The exam datesheet is administered centrally: one midterm and one final per section, each with a date, time and room, and publication recorded on the rows themselves. A single semester-level flag could only say that a datesheet existed, not what it contained, and it would have to agree with a second source of truth. The semester, class code and weekday are derived through the section and exam date instead of stored again.

The next code milestone is assignments, assessments, submissions, grading and result publication. Its tables must follow the submitted proposal; the exam datesheet remains admin-owned in `exam_datesheet`.

## Setup

After cloning, activate the Git hooks once:

```bash
git config core.hooksPath scripts/hooks
```

This wires up pre-commit (lint + type-check), commit-msg (Conventional Commits), and pre-push (full build) for your local clone. Ahsan needs to run this too.

## Commands

Frontend, from `frontend/`:

```bash
npm install
npm run dev
npm run lint
npx tsc -b
npm run build
```

Backend, from `backend/`:

```bash
./mvnw spring-boot:run
./mvnw test
```

Full stack, from the repo root:

```bash
docker compose up --build
```

> [!note] It is to note that it is recommended to use Docker to run the application, as it will ensure that all dependencies are correctly installed and configured. However, if you prefer to run the application without Docker, you can follow the commands above for frontend and backend separately.

The database can also be checked on a fresh PostgreSQL without the app:

```bash
psql -v ON_ERROR_STOP=1 -f database/schema.sql
psql -v ON_ERROR_STOP=1 -f database/seed/seed.sql
```
