#!/bin/bash
# Assessment API Calls
# Usage: ./assessments.sh $BASE_URL $COOKIE_JAR

set -euo pipefail

BASE_URL=$1
COOKIE_JAR=$2

echo "Listing assessments for all sections..."
curl -sS -b "$COOKIE_JAR" "$BASE_URL/api/sections/1/assessments"
