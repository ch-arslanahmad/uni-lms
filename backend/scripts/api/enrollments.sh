#!/bin/bash
# Enrollment API Calls
# Usage: ./enrollments.sh $BASE_URL $COOKIE_JAR

set -euo pipefail

BASE_URL=$1
COOKIE_JAR=$2

echo "Listing enrollments..."
curl -sS -b "$COOKIE_JAR" "$BASE_URL/api/enrollments"
