#!/bin/bash
# Auth API Calls
# Usage: ./auth.sh $BASE_URL $COOKIE_JAR $USERNAME $PASSWORD

set -euo pipefail

BASE_URL=$1
COOKIE_JAR=$2
USERNAME=$3
PASSWORD=$4

echo "Logging in..."
curl -sS -c "$COOKIE_JAR" \
  -H 'Content-Type: application/json' \
  -d "{\"login\":\"$USERNAME\",\"password\":\"$PASSWORD\"}" \
  "$BASE_URL/api/auth/login"

echo "Getting current user..."
curl -sS -b "$COOKIE_JAR" "$BASE_URL/api/auth/me"

echo "Logging out..."
curl -sS -b "$COOKIE_JAR" "$BASE_URL/api/auth/logout"
