#!/bin/bash
# Report API Calls
# Usage: ./reports.sh $BASE_URL $COOKIE_JAR

set -euo pipefail

BASE_URL=$1
COOKIE_JAR=$2

echo "Exporting gradebook for section 1..."
curl -sS -b "$COOKIE_JAR" "$BASE_URL/api/reports/sections/1/gradebook" > gradebook.csv

echo "Exporting student results for student 1..."
curl -sS -b "$COOKIE_JAR" "$BASE_URL/api/reports/students/1/results" > student_results.csv
