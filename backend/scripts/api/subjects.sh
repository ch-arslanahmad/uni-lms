#!/bin/bash
# Subject API Calls
# Usage: ./subjects.sh $BASE_URL $COOKIE_JAR

set -euo pipefail

BASE_URL=$1
COOKIE_JAR=$2

echo "Listing subjects..."
curl -sS -b "$COOKIE_JAR" "$BASE_URL/api/subjects"
