#!/usr/bin/env bash
# End-to-end smoke test against a running UniConnect server (default http://localhost:8080).
# Needs: bash, curl, python3 (only to read JSON). Exit code is non-zero when any check fails.
set -u
BASE_URL="${BASE_URL:-http://localhost:8080}"
PASSWORD="${DEMO_PASSWORD:-Demo@1234}"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
FAILED=0

pass() { printf 'PASS  %s\n' "$1"; }
fail() { printf 'FAIL  %s  (%s)\n' "$1" "$2"; FAILED=$((FAILED + 1)); }

# call JAR METHOD PATH [JSON_BODY]  -> prints the body, writes the HTTP status to $WORK/status
call() {
  local jar="$1" method="$2" path="$3" body="${4:-}"
  if [ -n "$body" ]; then
    curl -s -o "$WORK/body" -w '%{http_code}' -X "$method" -b "$WORK/$jar" -c "$WORK/$jar" \
      -H 'Content-Type: application/json' -d "$body" "$BASE_URL$path" > "$WORK/status"
  else
    curl -s -o "$WORK/body" -w '%{http_code}' -X "$method" -b "$WORK/$jar" -c "$WORK/$jar" "$BASE_URL$path" > "$WORK/status"
  fi
  cat "$WORK/body"
}
status() { cat "$WORK/status"; }
# json 'python expression on d' reads $WORK/body
json() { python3 -c "import json,sys; d=json.load(open('$WORK/body')); print($1)"; }
expect_status() { [ "$(status)" = "$2" ] && pass "$1" || fail "$1" "expected HTTP $2, got $(status)"; }

login() { # jar email
  call "$1" POST /api/auth/login "{\"email\":\"$2\",\"password\":\"$PASSWORD\"}" > /dev/null
}

# 1. health
call anon GET /api/health > /dev/null
expect_status "health endpoint" 200

# 2. unauthenticated access is rejected
call anon GET /api/dashboard > /dev/null
expect_status "401 without a session" 401

# 3. student login
login stu student1@uniconnect.edu
expect_status "student login" 200
login stu2 student2@uniconnect.edu
login tea teacher1@uniconnect.edu
login adm admin@uniconnect.edu

# 4. faculty search
call stu GET "/api/teachers?name=&department=CSE" > /dev/null
expect_status "faculty search" 200
TEACHER_ID="$(call tea GET /api/auth/me > /dev/null; json "d['user']['id']")"

# 5. find an AVAILABLE slot of teacher1 that is not yet requested
call stu GET "/api/teachers/$TEACHER_ID" > /dev/null
expect_status "teacher profile with slots" 200
SLOT_ID="$(json "[s['id'] for s in d['slots'] if s['status']=='AVAILABLE'][-1]")"

# 6. booking
call stu POST /api/appointments "{\"slotId\":$SLOT_ID,\"purpose\":\"Smoke test: project supervision\"}" > /dev/null
expect_status "booking an available slot" 201
APPT_ID="$(json "d['id']")"

# 7. teacher approves, 8. second student can no longer book the same slot
call tea POST "/api/appointments/$APPT_ID/approve" > /dev/null
expect_status "teacher approval" 200
call stu2 POST /api/appointments "{\"slotId\":$SLOT_ID,\"purpose\":\"Second student, same slot\"}" > /dev/null
expect_status "double booking is rejected" 409

# 9. notification created for the student
call stu GET /api/notifications > /dev/null
[ "$(json "sum(1 for n in d['items'] if 'pproved' in n['title'] or 'pproved' in n['body'])")" -ge 1 ] \
  && pass "student notified about the approval" || fail "student notified about the approval" "no approval notification"

# 10. announcement visible to the student
call stu GET /api/announcements > /dev/null
[ "$(json "len(d)")" -ge 1 ] && pass "announcements visible to the student" || fail "announcements visible to the student" "empty list"

# 11. admin overview
call adm GET /api/admin/overview > /dev/null
expect_status "admin overview" 200

# 12. CSV export
call stu GET /api/appointments/export.csv > /dev/null
if head -n 1 "$WORK/body" | grep -q '^id,student,teacher'; then pass "CSV export has the header row"; else fail "CSV export" "bad header"; fi

# 13. role based authorization
call stu GET /api/admin/users > /dev/null
expect_status "student gets 403 on an admin endpoint" 403
call stu POST "/api/appointments/$APPT_ID/approve" > /dev/null
expect_status "student cannot approve (403)" 403

# 14. login failure message is generic
call anon POST /api/auth/login '{"email":"student1@uniconnect.edu","password":"wrong-password"}' > /dev/null
expect_status "wrong password gives 401" 401
call anon POST /api/auth/login '{"email":"nobody@uniconnect.edu","password":"wrong-password"}' > /dev/null
MSG_UNKNOWN="$(json "d['error']['message']")"
[ "$MSG_UNKNOWN" = "Incorrect email or password." ] && pass "generic login failure message" || fail "generic login failure message" "$MSG_UNKNOWN"

# 15. security headers
if curl -sI "$BASE_URL/" | grep -qi '^content-security-policy:'; then pass "CSP header on the index page"; else fail "CSP header" "missing"; fi

echo
if [ "$FAILED" -eq 0 ]; then echo "SMOKE TEST: ALL CHECKS PASSED"; else echo "SMOKE TEST: $FAILED CHECK(S) FAILED"; exit 1; fi
