#!/bin/bash
# File API Calls
# Usage: ./files.sh $BASE_URL $COOKIE_JAR

set -euo pipefail

BASE_URL=$1
COOKIE_JAR=$2

echo "Listing files..."
curl -sS -b "$COOKIE_JAR" "$BASE_URL/api/files"

echo "Uploading a test file (requires test.pdf in current directory)..."
if [ -f "test.pdf" ]; then
  curl -sS -b "$COOKIE_JAR" -F "file=@test.pdf" "$BASE_URL/api/files"
else
  echo "Skipping upload: test.pdf not found."
fi
