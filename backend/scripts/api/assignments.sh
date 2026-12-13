#!/bin/bash
# Assignment API Calls
# Usage: ./assignments.sh $BASE_URL $COOKIE_JAR

set -euo pipefail

BASE_URL=$1
COOKIE_JAR=$2

echo "Listing assignments for all sections..."
curl -sS -b "$COOKIE_JAR" "$BASE_URL/api/sections/1/assignments"
