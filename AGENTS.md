# AGENTS.md

Instructions for AI agents working in this repo. Each directory README is the authority for code in that directory; read it before changing anything there: [`backend/`](backend/README.md), [`frontend/`](frontend/README.md), [`database/`](database/README.md).

## What this repo is

DBMS + React course project, Submission deadline: 2026-12-07.

Graded authority is the course briefs (DBMS deliverables; React deliverables). The repo docs describe the implementation, not the grading contract. Current status lives in [`README.md`](README.md); the module order lives in [`backend/README.md`](backend/README.md) under "Delivery sequence".

## Commands

After cloning, activate the hooks once: `git config core.hooksPath scripts/hooks`. They run on commit/push and will block you:

- `pre-commit`: frontend `lint` + `tsc -b` if frontend code or build inputs are staged; backend compile if backend code or build inputs are staged. Docs-only changes under those directories do not trigger a build.
- `commit-msg`: Conventional Commits (`feat|fix|docs|chore|refactor|test|style|build|ci|revert`).
- `pre-push`: frontend production build and backend package for the code or build inputs being pushed; docs-only commits skip both builds.

Backend, from `backend/`:

```bash
env -u JWT_SECRET ./mvnw -q spring-boot:run   # unset the shell var: a short JWT_SECRET fails HS256
./mvnw -q -DskipTests compile
./mvnw test                                  # only a context-load test exists today
```

Frontend, from `frontend/`: `npm run lint` (oxlint), `npx tsc -b`, `npm run build`.

Full stack, from the repo root: `docker compose up --build`. For black-box verification run the backend from source, not the container; the image only rebuilds on `up --build`.

## Backend

Contract-first: `backend/openapi.yaml` is the source of truth. Maven generates the `*Api` interfaces, controllers and models into `com.unilms.backend.api` / `com.unilms.backend.model.generated` under `target/generated-sources/openapi`.

- Never edit generated code. Change the YAML, implement the `*ApiDelegate`.
- Generated controllers inject the delegate bean, which is why `@PreAuthorize` belongs on delegate methods. SpEL parameter names must match the Java parameter names exactly.
- Roles are `STUDENT | TEACHER | ADMIN` and the JWT claim is uppercase. Write `hasRole('ADMIN')`; Spring adds the `ROLE_` prefix, so `hasRole('ROLE_ADMIN')` never matches.
- Jackson is v3 (`tools.jackson.databind.ObjectMapper`), not `com.fasterxml.jackson.databind`. Spring Boot 4, Java 21.
- Errors go through `GlobalExceptionHandler` as the generated `ErrorResponse`; never hand-build error JSON in a handler. Validation → 400, missing row → 404, unique/FK/CHECK violation → 409.
- MyBatis SQL lives in `src/main/resources/mapper/*.xml` (annotations in the mapper interfaces are also used); `map-underscore-to-camel-case` is on.
- Add a table through schema, mapper/service and OpenAPI/delegate as one unit. Do not expose a path before its table exists, or vice versa.

## Database

- During development, edit `database/schema.sql` and `database/seed/seed.sql` directly, then recreate the Docker database volume: `docker compose down -v && docker compose up -d db`. Init scripts only run against an empty data directory.
- `schema.sql` then `seed/seed.sql` must run on a fresh PostgreSQL with nothing else.
- Invariants that must never be false live in `schema.sql` (keys, `NOT NULL`, `UNIQUE`, `CHECK`); rules needing a session live in `backend/`.
- Naming traps: table `departments` is plural, ID columns are singular (`department_id`), the subject code column is `subject_code`, and `program_type` is lowercase (`bs | ms | mphil | phd`).
- Demo accounts use password `Pass@123`; `admin001` is the admin, `student017` is disabled.

## Frontend

- Phase 1 runs on `src/mock/` and `localStorage`; `src/api/` is the swap point for Phase 2. The browser never talks to PostgreSQL.
- Stack: React + TypeScript, Tailwind v4, shadcn/ui, React Router v7, oxlint.

## Scope and conventions

- Previous decisions stand unless a change is demonstrably better. Do not silently reopen closed scope.
- Chosen readings of the brief that must stay: one attempt per student per assessment (retakes are not supported); MCQ scores and correct options are revealed on submission while other grades wait for teacher publication; proposals already submitted are reference only.
- Black-box proof (curl, Postman, browser) is valid test evidence. The only test code is the context-load test.
- CI (`.github/workflows/ci.yml`) builds the frontend only (`npm ci`, lint, build). Backend correctness is enforced by the local hooks, not CI.
- No local-state leakage: tracked artifacts (code, comments, docs, commits, PRs) must not name paths that `git ls-files` does not list. Check before citing a path; a path that is untracked or machine-specific stays out.
- Keep existing prose when editing docs; do not rewrite sections wholesale.

<!-- CODEGRAPH_START -->

## CodeGraph

In repositories indexed by CodeGraph (a `.codegraph/` directory exists at the repo root), reach for it BEFORE grep/find or reading files when you need to understand or locate code:

- **MCP tool** (when available): `codegraph_codegraph_explore` answers most code questions in one call — the relevant symbols' verbatim source plus the call paths between them, including dynamic-dispatch hops grep can't follow. Name a file or symbol in the query to read its current line-numbered source. If it's listed but deferred, load it by name via tool search.
- **Shell** (always works): `codegraph explore "<symbol names or question>"` prints the same output.

If there is no `.codegraph/` directory, skip CodeGraph entirely — indexing is the user's decision.

OpenCode puts the MCP server's key in front of each tool's name, so it lists this tool as `codegraph_codegraph_explore` where other agents list `codegraph_explore`; if the server is registered under another key, that key replaces the first `codegraph_`.

If outdated index then run in CLI, `codegraph sync`.
<!-- CODEGRAPH_END -->
