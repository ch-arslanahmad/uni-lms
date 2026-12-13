#!/bin/bash
# Timetable API Calls
# Usage: ./timetable.sh $BASE_URL $COOKIE_JAR

set -euo pipefail

BASE_URL=$1
COOKIE_JAR=$2

echo "Listing timetable slots..."
curl -sS -b "$COOKIE_JAR" "$BASE_URL/api/timetable"
