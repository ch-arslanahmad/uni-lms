# Object Storage Architecture

This document describes the object storage implementation in the backend, covering file uploads, downloads, and CSV report persistence. The system uses **SeaweedFS** for object storage via its S3-compatible API and **PostgreSQL** for metadata.

> [!NOTE]
> PostgreSQL is used **only for metadata** (e.g., `file_record` table). File bytes are stored in SeaweedFS, not in `BYTEA` or `LO` columns. This avoids performance bottlenecks, scalability limits, and cost inefficiencies associated with storing large binary objects in PostgreSQL.

> [!NOTE]
> CSV import/export logic (parsing, validation, and transactions) is tightly coupled with object storage when files are saved or persisted. Non-persistent CSV operations (e.g., one-time exports) bypass object storage entirely. All files, including generated exports, are capped at **2 MB**.

The CSV Service and `FileStorageService` are Spring Boot services that handle file and CSV operations, respectively.

---

## Architecture Overview

### Conceptual Architecture

```text
                         React Frontend
                               |
                         HTTP Requests
                               |
                        Spring Boot API
                         /           \
                        /             \
                PostgreSQL        FileStorageService
                - App Data        (S3-compatible API)
                - File Metadata   ----------------> SeaweedFS
                - Import Results       (Object Storage)
```

### Component Responsibilities

| Component | Handles | Layer |
|-----------|---------|-------|
| **React Frontend** | File selection, uploads, download requests, save prompts | Frontend |
| **Spring Boot API** | Authentication, authorization, validation, orchestration | Backend |
| **CSV Service** | CSV parsing, validation, import/export logic, report generation | Spring Boot |
| **FileStorageService** | S3 operations (upload, download, delete) via AWS SDK for Java v2 | Spring Boot |
| **PostgreSQL** | Application data, file metadata, parent record relationships | Database |
| **SeaweedFS** | Object storage (S3-compatible) for file bytes | Storage |

---

## Configuration

SeaweedFS runs locally with the following configuration:

- **S3 API port:** `8333`
- **Admin console port:** `9333`
- The backend connects via the Docker Compose service name.

Configuration is managed via environment variables:

```properties
APP_STORAGE_ENDPOINT=http://seaweedfs-s3:8333
APP_STORAGE_ACCESS_KEY=<YOUR_ACCESS_KEY>
APP_STORAGE_SECRET_KEY=<YOUR_SECRET_KEY>
APP_STORAGE_BUCKET=uni-lms-files
APP_STORAGE_PATH_STYLE=true
```

> [!NOTE]
> Configuration is managed via environment variables, and credentials are not stored in source control.

---

## File Handling

All files, including generated exports, adhere to the following rules:

- **Supported formats:** `application/pdf`, DOCX, `text/csv`, `text/markdown`, `text/plain`. Individual endpoints may restrict this list further (e.g., a materials upload may accept only PDF).
- **Size limit:** All files are capped at **2 MB**. The backend enforces this limit and rejects oversized content with a clear error.
- **Validation:** The server validates all uploads by checking for non-empty content, size, allowed MIME type, correct format (e.g., PDF signature, CSV parsing), and caller permissions.
- **Object keys:** The system generates object keys server-side and stores original filenames as metadata only.

---

## Workflows

### Upload Flow

```text
Browser --------------------> Spring Boot (validate)
                              |
                              --> SeaweedFS (store bytes)
                              |
                              --> PostgreSQL (save metadata)
                              |
<---------------------------- Return fileRecordId
```

1. The frontend sends a file via multipart upload.
2. Spring Boot validates the file and checks the caller’s permissions.
3. The backend generates a safe object key and uploads the bytes to SeaweedFS.
4. After successful upload, the metadata is saved to PostgreSQL.
5. Spring Boot returns the `fileRecordId` to the frontend.

> [!NOTE]
> PostgreSQL and SeaweedFS operations are not atomic. If metadata persistence fails, the backend attempts to delete the uploaded object to avoid orphans.

---

### Download Flow

```text
Browser --> Spring Boot (check access)
                 |
                 --> SeaweedFS (fetch bytes)
                 |
<---------------- Return file bytes
```

1. The frontend requests a file download.
2. Spring Boot checks the caller’s access permissions.
3. The backend retrieves the file bytes from SeaweedFS.
4. Spring Boot returns the file bytes to the frontend as an HTTP response.

---

### One-Time CSV Export

```text
Frontend --> Spring Boot --> Query PostgreSQL --> Generate CSV --> Return CSV
```

1. The frontend requests an export (e.g., student list).
2. Spring Boot checks the caller’s role and data scope.
3. The service queries PostgreSQL and generates the CSV bytes.
4. The backend verifies the CSV is ≤ 2 MB and returns it directly with headers:
   - `Content-Type: text/csv; charset=UTF-8`
   - `Content-Disposition: attachment; filename="students.csv"`

> [!NOTE]
> No SeaweedFS storage or metadata row is created for one-time exports.

---

### Save a Generated Report

```text
Frontend --> Spring Boot --> Generate CSV --> SeaweedFS (store bytes)
                              |
                              --> PostgreSQL (save metadata)
                              |
<---------------------------- Return success response
```

1. The user requests to save a report (e.g., `admin-overview`, `student-results`, `sections/{sectionId}/gradebook`).
2. Spring Boot generates the CSV and checks the size limit.
3. The bytes are uploaded to SeaweedFS.
4. Metadata (including `saved_report_key` and `saved_by`) is saved to PostgreSQL.
5. Spring Boot returns a success response to the frontend.

> [!NOTE]
> Reports are owner-only. Even admins cannot access another user’s saved reports. One saved copy is allowed per `(user, report_key)`, and re-saving replaces the existing copy. No version history is retained.

---

### CSV Bulk Import

```text
Frontend --> Spring Boot --> Validate --> Parse CSV --> Validate Rows --> Insert Records (Transaction)
                              |
<---------------------------- Return import summary or errors
```

1. An admin uploads a CSV file (≤ 2 MB).
2. Spring Boot validates the file and parses it with a proper CSV library (not `String.split(",")`).
3. Headers, required values, formats, duplicates, and references are checked.
4. If any row fails validation, the entire import is rejected.
5. Valid imports are committed in a single PostgreSQL transaction.
6. For imported users, the system generates a unique random password per user, stores it as a BCrypt hash, and returns one-time credentials in the response.

> [!NOTE]
> Import files are temporary. The records they produce are stored in PostgreSQL, not the CSV itself.

---

## Storage Abstraction

The backend depends on a `FileStorageService` interface for storage operations:

```java
interface FileStorageService {
    void put(String objectKey, byte[] content, String contentType);
    InputStream get(String objectKey);
    void delete(String objectKey);
}
```

- **Purpose:** The storage engine is replaceable (e.g., switch from SeaweedFS to AWS S3).
- **Implementation:** The system uses AWS SDK for Java v2, configured via environment variables.
- **Usage:** Business services call `FileStorageService` and do not interact with SeaweedFS directly.

---

## Database Schema

### `file_record` Table

| Column | Type | Description |
|--------|------|-------------|
| `file_record_id` | INTEGER | Primary key |
| `submission_id` | INTEGER | Foreign key to `assignment_submission` |
| `assessment_answer_id` | INTEGER | Foreign key to `assessment_answer` |
| `assessment_id` | INTEGER | Foreign key to `assessment` |
| `learning_material_id` | INTEGER | Foreign key to `learning_material` |
| `original_name` | TEXT | User-provided filename (for display only) |
| `stored_location` | TEXT | Object key in SeaweedFS |
| `mime_type` | TEXT | MIME type of the file |
| `byte_size` | INTEGER | Size in bytes |
| `sha256` | TEXT | SHA-256 hash for integrity checks |
| `uploaded_at` | TIMESTAMP | Upload timestamp |
| `saved_report_key` | TEXT | Report identifier (e.g., `admin-overview`) |
| `saved_by` | INTEGER | User ID of the report owner |

### Constraints
- `UNIQUE (submission_id)`: One file per submission.
- `UNIQUE (assessment_answer_id)`: One file per assessment answer.
- `UNIQUE (saved_by, saved_report_key)`: One saved report per user and report type.
- A file cannot be deleted if referenced by a parent (returns `409 Conflict`).

---

## API Endpoints

| Endpoint | Method | Action | Notes |
|----------|--------|--------|-------|
| `/api/files` | POST | Upload a file | Returns `fileRecordId`. |
| `/api/files/{id}` | GET | Download a file | Access-checked; returns the file bytes. |
| `/api/files/{id}` | DELETE | Delete a file | Fails if referenced (`409`). |

---

## Authorization

Access is determined by role and ownership. Knowing a `fileRecordId` or object key does not grant access—checks run before every operation.

| Role | Access |
|------|--------|
| **Teacher** | Files in their assigned sections (materials, submissions, assessment answers). |
| **Student** | Course materials in enrolled sections and only their own submissions/answers. |
| **Admin** | All files except other users’ saved reports. |
| **Others** | Denied with `403 Forbidden`. |

---

## Error Handling

| Scenario | HTTP Status | Layer | Notes |
|----------|-------------|-------|-------|
| Invalid file (empty, oversized, wrong type) | `400 Bad Request` | Backend | Check file content and size. |
| Missing/invalid credentials | `401 Unauthorized` | Spring Security | Authentication required. |
| Access denied (e.g., wrong owner) | `403 Forbidden` | Backend | Check permissions. |
| File not found | `404 Not Found` | Backend | Metadata or object is missing. |
| Referenced file (delete attempt) | `409 Conflict` | Backend | File is referenced by a parent record. |

---

## Partial Failure Cases

Since PostgreSQL and SeaweedFS operations are not atomic, the system handles these edge cases:

1. **Object uploaded, metadata insert fails:**
   - The backend attempts to delete the uploaded object.
   - If cleanup fails, it logs the `fileRecordId` and object key for manual orphan cleanup.

2. **Metadata exists, object missing:**
   - The system returns `404 Not Found` and does not serve a broken reference.

3. **Object deleted, metadata delete fails:**
   - The system avoids leaving a metadata row that points to a missing object.

4. **Replacing a saved report:**
   - The system uploads the replacement first, then updates the metadata.
   - The old object is not deleted until the replacement is confirmed.

> [!NOTE]
> The system logs failures with the `fileRecordId` or object key but does not log file contents or secrets.

---

## Design

1. PostgreSQL is the source of truth for application records and metadata.
2. SeaweedFS is the source of truth for file bytes.
3. One-time exports bypass storage. They are generated and returned directly.
4. Saved exports are stored files. Their bytes are kept in SeaweedFS and metadata in PostgreSQL.
5. An import file and imported records are separate. The CSV is temporary; the records are permanent.
6. The 2 MB limit applies to all files, including generated exports.
7. Authorization belongs in the backend. A `fileRecordId` or object key alone is insufficient for access.
8. The storage engine is replaceable. The system depends on `FileStorageService`, not SeaweedFS-specific code.

---

## Implementation

- The system uses OpenAPI-first contracts. Generated API code is not edited directly.
- API changes are made by modifying `backend/openapi.yaml`. Business logic resides in delegates and services.
- SeaweedFS is configured via Docker Compose, and the backend connects using the service name.
- The system validates PDF signatures and uses a proper CSV parser (e.g., OpenCSV) for CSV files.
- Object keys are always generated server-side. Client-provided filenames or paths are ignored.
