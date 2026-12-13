#!/bin/bash
# Section API Calls
# Usage: ./sections.sh $BASE_URL $COOKIE_JAR

set -euo pipefail

BASE_URL=$1
COOKIE_JAR=$2

echo "Listing sections..."
curl -sS -b "$COOKIE_JAR" "$BASE_URL/api/sections"
