#!/bin/bash
# Uni-LMS API Testing Script
# Usage: export BASE_URL=http://localhost:8080 && export USERNAME=... && export PASSWORD=... && ./scripts/curl.sh

set -euo pipefail  # Fail fast if any command fails or ENV vars are missing

# Required ENV vars
: "${BASE_URL:?BASE_URL must be set (e.g., http://localhost:8080)}"
: "${USERNAME:?USERNAME must be set}"
: "${PASSWORD:?PASSWORD must be set}"

# Temporary cookie jar
COOKIE_JAR=$(mktemp)
trap 'rm -f "$COOKIE_JAR"' EXIT  # Cleanup on exit

echo "--- Running Auth APIs ---"
./api/auth.sh "$BASE_URL" "$COOKIE_JAR" "$USERNAME" "$PASSWORD"

echo "--- Running File APIs ---"
./api/files.sh "$BASE_URL" "$COOKIE_JAR"

echo "--- Running User APIs ---"
./api/users.sh "$BASE_URL" "$COOKIE_JAR"

echo "--- Running CSV APIs ---"
./api/csv.sh "$BASE_URL" "$COOKIE_JAR"

echo "--- Running Department APIs ---"
./api/departments.sh "$BASE_URL" "$COOKIE_JAR"

echo "--- Running Program APIs ---"
./api/programs.sh "$BASE_URL" "$COOKIE_JAR"

echo "--- Running Subject APIs ---"
./api/subjects.sh "$BASE_URL" "$COOKIE_JAR"

echo "--- Running Section APIs ---"
./api/sections.sh "$BASE_URL" "$COOKIE_JAR"

echo "--- Running Assignment APIs ---"
./api/assignments.sh "$BASE_URL" "$COOKIE_JAR"

echo "--- Running Assessment APIs ---"
./api/assessments.sh "$BASE_URL" "$COOKIE_JAR"

echo "--- Running Enrollment APIs ---"
./api/enrollments.sh "$BASE_URL" "$COOKIE_JAR"

echo "--- Running Timetable APIs ---"
./api/timetable.sh "$BASE_URL" "$COOKIE_JAR"

echo "--- Running Report APIs ---"
./api/reports.sh "$BASE_URL" "$COOKIE_JAR"

echo "All API tests completed."
