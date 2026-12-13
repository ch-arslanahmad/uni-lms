# Uni-LMS API Testing Scripts

This directory contains scripts for testing the Uni-LMS backend API locally. The scripts are organized by API category and use environment variables for configuration.

---

## 📁 Structure
```
scripts/
├── curl.sh           # Main script (runs all API group scripts)
└── api/
    ├── auth.sh       # Auth-related APIs (login, logout, me)
    ├── files.sh      # File upload/download APIs
    ├── users.sh      # User management APIs
    ├── csv.sh        # CSV import/export APIs
    ├── departments.sh
    ├── programs.sh
    ├── subjects.sh
    ├── sections.sh
    ├── assignments.sh
    ├── assessments.sh
    ├── enrollments.sh
    ├── timetable.sh
    └── reports.sh
```

---

## 🚀 Usage

### Prerequisites
- The Uni-LMS backend must be running (e.g., `http://localhost:8080`).
- `curl` must be installed on your system.

### Required Environment Variables
| Variable   | Description                          | Example                     |
|------------|--------------------------------------|-----------------------------|
| `BASE_URL` | Base URL of the Uni-LMS backend      | `http://localhost:8080`     |
| `USERNAME` | Admin/teacher/student username       | `admin001`                  |
| `PASSWORD` | Password for the user                | `test123`                   |

### Run All APIs
```bash
# Set environment variables
-base_url http://localhost:8080
-export USERNAME=admin001
export PASSWORD=test123

# Run all API tests
cd backend/scripts
chmod +x curl.sh api/*.sh  # Make scripts executable
./curl.sh
```

### Run a Single API Group
```bash
# Example: Run only Auth APIs
cd backend/scripts
./api/auth.sh http://localhost:8080 /tmp/cookies admin001 test123

# Example: Run only File APIs (requires a cookie jar from auth.sh)
./api/files.sh http://localhost:8080 /tmp/cookies
```

---

## ⚙️ Customization

### Add a New API Group
1. Create a new file in `scripts/api/` (e.g., `grades.sh`).
2. Add API calls for the new group (see existing scripts for examples).
3. Update `curl.sh` to call the new script.

### Modify API Calls
- Edit the respective script in `scripts/api/` to add/remove/update API calls.
- Ensure all calls use `$BASE_URL` and `$COOKIE_JAR` for consistency.

---

## 🔒 Security Notes
- **Never commit credentials**: The scripts rely on environment variables. Ensure `.env` files or command history do not store passwords.
- **Cookie cleanup**: Temporary cookie files are automatically deleted after script execution.
- **HTTPS in production**: For production testing, use `https://` and ensure proper SSL/TLS configuration.

---

## 📌 Notes
- Some scripts (e.g., `files.sh`) may require test files (e.g., `test.pdf`) in the current directory. Create these files if needed.
- API responses are printed to the console. For CSV exports, responses are saved to files (e.g., `students.csv`).
- If an API call fails, the script will exit immediately (due to `set -euo pipefail`).
