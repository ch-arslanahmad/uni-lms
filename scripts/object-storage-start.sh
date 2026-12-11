#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"
BUCKET="${APP_STORAGE_BUCKET:-uni-files}"
export DB_PORT="${DB_PORT:-5433}"
WORK_DIR="$(mktemp -d)"
trap 'rm -rf "$WORK_DIR"' EXIT

status() {
  local expected="$1" actual="$2" label="$3"
  if [[ "$actual" != "$expected" ]]; then
    printf 'FAIL %-28s expected %s, got %s\n' "$label" "$expected" "$actual"
    exit 1
  fi
  printf 'PASS %-28s %s\n' "$label" "$actual"
}

printf 'Starting storage dependencies and backend...\n'
docker compose up -d seaweedfs >/dev/null
docker compose rm -sf seaweedfs-init >/dev/null 2>&1 || true
docker compose run --rm seaweedfs-init >/dev/null
docker compose up -d --build backend >/dev/null

for attempt in $(seq 1 60); do
  if curl -fsS "$BASE_URL/" >/dev/null 2>&1; then break; fi
  sleep 2
done

printf 'Logging in as admin...\n'
login_status=$(curl -sS -o "$WORK_DIR/login.json" -w '%{http_code}' \
  -c "$WORK_DIR/cookies.txt" -H 'Content-Type: application/json' \
  -d '{"login":"admin001","password":"Pass@123"}' \
  "$BASE_URL/api/auth/login")
status 200 "$login_status" 'admin login'

printf 'Uploading valid text file...\n'
printf 'object storage smoke test\n' >"$WORK_DIR/valid.txt"
upload_status=$(curl -sS -o "$WORK_DIR/upload.json" -w '%{http_code}' \
  -b "$WORK_DIR/cookies.txt" -c "$WORK_DIR/cookies.txt" \
  -F 'file=@'"$WORK_DIR/valid.txt"';type=text/plain' \
  -F 'parentType=assessment' -F 'parentId=1' \
  "$BASE_URL/api/files")
status 201 "$upload_status" 'valid upload'

file_id=$(sed -n 's/.*"fileRecordId"[[:space:]]*:[[:space:]]*\([0-9][0-9]*\).*/\1/p' "$WORK_DIR/upload.json" | head -1)
[[ -n "$file_id" ]] || { echo 'FAIL upload response has no fileRecordId'; exit 1; }

download_status=$(curl -sS -o "$WORK_DIR/downloaded.txt" -w '%{http_code}' \
  -D "$WORK_DIR/headers.txt" -b "$WORK_DIR/cookies.txt" \
  "$BASE_URL/api/files/$file_id")
status 200 "$download_status" 'download'
cmp "$WORK_DIR/valid.txt" "$WORK_DIR/downloaded.txt"
grep -qi '^content-type: text/plain' "$WORK_DIR/headers.txt"
grep -qi '^content-disposition:.*valid.txt' "$WORK_DIR/headers.txt"
printf 'PASS %-28s bytes and headers\n' 'download verification'

delete_status=$(curl -sS -o /dev/null -w '%{http_code}' \
  -X DELETE -b "$WORK_DIR/cookies.txt" "$BASE_URL/api/files/$file_id")
status 204 "$delete_status" 'delete'

printf 'Testing invalid type...\n'
printf 'not a PDF\n' >"$WORK_DIR/bad.exe"
invalid_type_status=$(curl -sS -o /dev/null -w '%{http_code}' \
  -b "$WORK_DIR/cookies.txt" -F 'file=@'"$WORK_DIR/bad.exe" \
  -F 'parentType=assessment' -F 'parentId=1' "$BASE_URL/api/files")
status 400 "$invalid_type_status" 'unsupported type'

printf 'Testing size limit...\n'
dd if=/dev/zero of="$WORK_DIR/too-large.txt" bs=1M count=3 status=none
large_status=$(curl -sS -o /dev/null -w '%{http_code}' \
  -b "$WORK_DIR/cookies.txt" -F 'file=@'"$WORK_DIR/too-large.txt"';type=text/plain' \
  -F 'parentType=assessment' -F 'parentId=1' "$BASE_URL/api/files")
status 400 "$large_status" 'over 2 MiB'

missing_status=$(curl -sS -o /dev/null -w '%{http_code}' \
  -b "$WORK_DIR/cookies.txt" "$BASE_URL/api/files/999999999")
status 404 "$missing_status" 'missing record'

student_login_status=$(curl -sS -o /dev/null -w '%{http_code}' \
  -c "$WORK_DIR/student-cookies.txt" -H 'Content-Type: application/json' \
  -d '{"login":"student001","password":"Pass@123"}' \
  "$BASE_URL/api/auth/login")
status 200 "$student_login_status" 'student login'
unauthorized_status=$(curl -sS -o /dev/null -w '%{http_code}' \
  -b "$WORK_DIR/student-cookies.txt" \
  -F 'file=@'"$WORK_DIR/valid.txt"';type=text/plain' \
  -F 'parentType=assessment' -F 'parentId=1' "$BASE_URL/api/files")
status 403 "$unauthorized_status" 'unauthorized parent'

printf '\nObject-storage smoke test passed. Bucket: %s\n' "$BUCKET"
