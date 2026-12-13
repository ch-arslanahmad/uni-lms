#!/bin/bash
# CSV API Calls
# Usage: ./csv.sh $BASE_URL $COOKIE_JAR

set -euo pipefail

BASE_URL=$1
COOKIE_JAR=$2

echo "Exporting students..."
curl -sS -b "$COOKIE_JAR" "$BASE_URL/api/transfer/export/students" > students.csv

echo "Exporting enrollments..."
curl -sS -b "$COOKIE_JAR" "$BASE_URL/api/transfer/export/enrollments" > enrollments.csv
