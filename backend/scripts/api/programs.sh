#!/bin/bash
# Program API Calls
# Usage: ./programs.sh $BASE_URL $COOKIE_JAR

set -euo pipefail

BASE_URL=$1
COOKIE_JAR=$2

echo "Listing programs..."
curl -sS -b "$COOKIE_JAR" "$BASE_URL/api/programs"
