#!/bin/bash
# Department API Calls
# Usage: ./departments.sh $BASE_URL $COOKIE_JAR

set -euo pipefail

BASE_URL=$1
COOKIE_JAR=$2

echo "Listing departments..."
curl -sS -b "$COOKIE_JAR" "$BASE_URL/api/departments"
