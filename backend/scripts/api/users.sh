#!/bin/bash
# User API Calls
# Usage: ./users.sh $BASE_URL $COOKIE_JAR

set -euo pipefail

BASE_URL=$1
COOKIE_JAR=$2

echo "Listing users..."
curl -sS -b "$COOKIE_JAR" "$BASE_URL/api/users"
