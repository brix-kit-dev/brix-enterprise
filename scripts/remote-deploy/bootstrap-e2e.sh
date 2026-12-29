#!/bin/bash
set -euo pipefail

BASE="${BASE:-http://localhost:8081}"
MAILPIT_API="${MAILPIT_API:-http://localhost:8025}"
READINESS_TIMEOUT_SECONDS="${READINESS_TIMEOUT_SECONDS:-180}"
PHASE8_SETUP_NOTES="${PHASE8_SETUP_NOTES:-phase8-e2e}"
# The host opens a bootstrap session only for the pages of its own origin. That is its issuer as browsers write it: in lower
# case, and without a slash at the end or the scheme's own port.
ORIGIN="$(printf '%s' "${BRIX_IDENTITY_PROVIDER_ISSUER:-http://localhost:3001}" \
  | tr '[:upper:]' '[:lower:]' | sed -E -e 's#/$##' -e 's#^(https://.*):443$#\1#' -e 's#^(http://.*):80$#\1#')"

: "${BRIX_BOOTSTRAP_SUPER_ADMIN_SETUP_CODE:?Set BRIX_BOOTSTRAP_SUPER_ADMIN_SETUP_CODE before running this script}"
: "${PHASE8_FIRST_ADMIN_EMAIL:?Set PHASE8_FIRST_ADMIN_EMAIL before running this script}"
: "${PHASE8_FIRST_ADMIN_USERNAME:?Set PHASE8_FIRST_ADMIN_USERNAME before running this script}"

redact() {
  sed -E \
    -e 's/(Bearer )[A-Za-z0-9._~+\/=-]+/\1[REDACTED]/g' \
    -e 's/"(accessToken|identityToken|refreshToken|csrfToken|token|setupCode|setupToken|setupUrl|inviteUrl|password|secret|totpCode)"[[:space:]]*:[[:space:]]*"[^"]*"/"\1":"[REDACTED]"/Ig' \
    -e 's#https?://[^" <>]+#https://[REDACTED]#g' \
    -e 's/[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}/[EMAIL_REDACTED]/g'
}

json_get() {
  local json="$1"
  local field="$2"
  JSON_PAYLOAD="$json" JSON_FIELD="$field" python3 - <<'PY'
import json
import os

payload = os.environ.get("JSON_PAYLOAD", "")
field = os.environ.get("JSON_FIELD", "")
try:
    data = json.loads(payload)
except json.JSONDecodeError:
    print("")
    raise SystemExit(0)

value = data
for part in field.split("."):
    if isinstance(value, dict):
        value = value.get(part)
    else:
        value = None
        break
if value is None:
    print("")
elif isinstance(value, (dict, list)):
    print(json.dumps(value, separators=(",", ":")))
else:
    print(str(value))
PY
}

json_count_mailpit_messages() {
  local json="$1"
  JSON_PAYLOAD="$json" python3 - <<'PY'
import json
import os

try:
    data = json.loads(os.environ.get("JSON_PAYLOAD", ""))
except json.JSONDecodeError:
    print("0")
    raise SystemExit(0)
if isinstance(data, dict):
    if isinstance(data.get("total"), int):
        print(data["total"])
    elif isinstance(data.get("messages"), list):
        print(len(data["messages"]))
    elif isinstance(data.get("Messages"), list):
        print(len(data["Messages"]))
    else:
        print("0")
else:
    print("0")
PY
}

http_request() {
  local method="$1"
  local url="$2"
  local body="${3:-}"
  local token="${4:-}"
  local actor="${5:-}"
  local output
  output="$(mktemp)"
  local headers=(-H "Content-Type: application/json")
  if [ -n "$token" ]; then
    headers+=(-H "Authorization: Bearer $token")
  fi
  if [ -n "$actor" ]; then
    headers+=(-H "x-actor-id: $actor")
  fi
  local status
  if [ -n "$body" ]; then
    status="$(curl -sS -o "$output" -w '%{http_code}' -X "$method" "$url" "${headers[@]}" --data-raw "$body")"
  else
    status="$(curl -sS -o "$output" -w '%{http_code}' -X "$method" "$url" "${headers[@]}")"
  fi
  local response
  response="$(cat "$output")"
  rm -f "$output"
  printf '%s\n%s\n' "$status" "$response"
}

# POST in the bootstrap session: session_request <url> <body> [curl arguments].
COOKIES="$(mktemp)"
trap 'rm -f "$COOKIES"' EXIT

session_request() {
  local url="$1" body="$2" output status
  shift 2
  output="$(mktemp)"
  status="$(curl -sS -o "$output" -w '%{http_code}' -X POST "$url" -b "$COOKIES" -c "$COOKIES" \
    -H "Content-Type: application/json" "$@" --data-raw "$body")"
  printf '%s\n%s\n' "$status" "$(cat "$output")"
  rm -f "$output"
}

require_http_success() {
  local label="$1"
  local status="$2"
  local response="$3"
  if [ "$status" -lt 200 ] || [ "$status" -ge 300 ]; then
    echo "ERROR: $label failed with HTTP_$status" >&2
    printf '%s' "$response" | redact >&2
    echo >&2
    exit 1
  fi
}

# The endpoints of the plugins are there once the host is ready. Its actuator answers on another port, which is not published.
wait_for_readiness() {
  local deadline=$((SECONDS + READINESS_TIMEOUT_SECONDS))
  while [ "$SECONDS" -le "$deadline" ]; do
    if [ "$(curl -s -o /dev/null -w '%{http_code}' "$BASE/api/platform/bootstrap/status")" = "200" ]; then
      echo "hostReady=true"
      return 0
    fi
    sleep 3
  done
  echo "ERROR: the host did not become ready within ${READINESS_TIMEOUT_SECONDS}s" >&2
  exit 1
}

mailpit_count() {
  local messages
  messages="$(curl -sS "$MAILPIT_API/api/v1/messages" || true)"
  json_count_mailpit_messages "$messages"
}

# Whether the newest mail leads to the hosted setup page, with the token in the fragment, which no server sees.
mailpit_latest_setup_link_is_hosted() {
  local list message_id message
  list="$(curl -sS "$MAILPIT_API/api/v1/messages")"
  message_id="$(JSON_PAYLOAD="$list" python3 - <<'PY'
import json
import os

data = json.loads(os.environ["JSON_PAYLOAD"])
items = data.get("messages") or data.get("Messages") or []
if not items:
    print("")
else:
    print(items[0].get("ID") or items[0].get("Id") or items[0].get("id") or "")
PY
)"
  if [ -z "$message_id" ]; then
    return 1
  fi
  message="$(curl -sS "$MAILPIT_API/api/v1/message/$message_id")"
  JSON_PAYLOAD="$message" python3 - <<'PY'
import json
import os
import re

text = str(json.loads(os.environ["JSON_PAYLOAD"]).get("Text", ""))
raise SystemExit(0 if re.search(r'https?://[^/\s]+/auth/platform/setup#token=[\w-]+', text) else 1)
PY
}

json_string() {
  local value="$1"
  VALUE="$value" python3 - <<'PY'
import json
import os
print(json.dumps(os.environ["VALUE"]))
PY
}

echo "=== Phase 8 E2E: readiness ==="
wait_for_readiness

echo "=== Phase 8 E2E: bootstrap status ==="
bootstrap_status_result="$(http_request GET "$BASE/api/platform/bootstrap/status")"
bootstrap_status_code="$(printf '%s' "$bootstrap_status_result" | sed -n '1p')"
bootstrap_status_body="$(printf '%s' "$bootstrap_status_result" | sed '1d')"
require_http_success "bootstrap status" "$bootstrap_status_code" "$bootstrap_status_body"
echo "bootstrapStatus=$(json_get "$bootstrap_status_body" status)"

initial_mail_count="$(mailpit_count)"

echo "=== Phase 8 E2E: bootstrap session ==="
setup_code_json="$(json_string "$BRIX_BOOTSTRAP_SUPER_ADMIN_SETUP_CODE")"
# The BFF keeps the session's token: this script gets a cookie and a CSRF token. The cookie is Secure: over http, curl
# keeps such a cookie only of this machine.
session_result="$(session_request "$BASE/bff/bootstrap/session" "{\"setupCode\":$setup_code_json}" -H "Origin: $ORIGIN")"
session_code="$(printf '%s' "$session_result" | sed -n '1p')"
session_body="$(printf '%s' "$session_result" | sed '1d')"
require_http_success "bootstrap session" "$session_code" "$session_body"
csrf_token="$(json_get "$session_body" csrfToken)"
if [ -z "$csrf_token" ] || ! grep -q "__Host-brix-bootstrap-session" "$COOKIES"; then
  echo "ERROR: bootstrap session did not return a cookie and a CSRF token" >&2
  exit 1
fi
if [ -n "$(json_get "$session_body" accessToken)" ]; then
  echo "ERROR: bootstrap session returned its token" >&2
  exit 1
fi
echo "bootstrapSession=opened tokenInAnswer=false"

echo "=== Phase 8 E2E: create first platform admin ==="
admin_email_json="$(json_string "$PHASE8_FIRST_ADMIN_EMAIL")"
admin_username_json="$(json_string "$PHASE8_FIRST_ADMIN_USERNAME")"
notes_json="$(json_string "$PHASE8_SETUP_NOTES")"
first_admin_result="$(session_request "$BASE/api/platform/bootstrap/create-first-admin" \
  "{\"username\":$admin_username_json,\"email\":$admin_email_json,\"notes\":$notes_json}" \
  -H "X-Brix-CSRF: $csrf_token" -H "Idempotency-Key: phase8-$(date +%s)-$$")"
first_admin_code="$(printf '%s' "$first_admin_result" | sed -n '1p')"
first_admin_body="$(printf '%s' "$first_admin_result" | sed '1d')"
require_http_success "create first admin" "$first_admin_code" "$first_admin_body"
echo "firstAdminCreated=true setupLinkSent=$(json_get "$first_admin_body" setupLinkSent)"

echo "=== Phase 8 E2E: Mailpit platform setup mail ==="
for _ in $(seq 1 20); do
  current_mail_count="$(mailpit_count)"
  if [ "$current_mail_count" -gt "$initial_mail_count" ]; then
    echo "mailpitSetupMailArrived=true countDelta=$((current_mail_count - initial_mail_count))"
    break
  fi
  sleep 2
done
if [ "${current_mail_count:-0}" -le "$initial_mail_count" ]; then
  echo "ERROR: setup email did not arrive in Mailpit" >&2
  exit 1
fi

if ! mailpit_latest_setup_link_is_hosted; then
  echo "ERROR: the setup email does not lead to /auth/platform/setup; its link was not printed" >&2
  exit 1
fi
# The rest takes a passkey: open the link of the mail in a browser. e2e-tests/super-admin does so on a new installation.
echo "setupLinkLeadsToHostedPage=true"

if [ -n "${PHASE8_PLATFORM_ACCESS_TOKEN:-}" ] && [ -n "${PHASE8_PLATFORM_ACTOR_ID:-}" ]; then
  echo "=== Phase 8 E2E: platform tenant and FIRST_OWNER invitation ==="
  tenant_code="phase8-$(date +%s)"
  tenant_code_json="$(json_string "$tenant_code")"
  tenant_name_json="$(json_string "Phase 8 Tenant")"
  tenant_result="$(http_request POST "$BASE/api/platform/tenants" "{\"code\":$tenant_code_json,\"name\":$tenant_name_json}" "$PHASE8_PLATFORM_ACCESS_TOKEN" "$PHASE8_PLATFORM_ACTOR_ID")"
  tenant_http_code="$(printf '%s' "$tenant_result" | sed -n '1p')"
  tenant_body="$(printf '%s' "$tenant_result" | sed '1d')"
  require_http_success "create pending tenant" "$tenant_http_code" "$tenant_body"
  tenant_id="$(json_get "$tenant_body" id)"
  echo "pendingTenantCreated=true status=$(json_get "$tenant_body" status)"

  before_invite_mail_count="$(mailpit_count)"
  invitee_json="$(json_string "${PHASE8_FIRST_OWNER_EMAIL:-$PHASE8_FIRST_ADMIN_EMAIL}")"
  invite_result="$(http_request POST "$BASE/api/platform/tenants/$tenant_id/first-owner-invitations" "{\"inviteeEmail\":$invitee_json,\"locale\":\"en-US\"}" "$PHASE8_PLATFORM_ACCESS_TOKEN" "$PHASE8_PLATFORM_ACTOR_ID")"
  invite_http_code="$(printf '%s' "$invite_result" | sed -n '1p')"
  invite_body="$(printf '%s' "$invite_result" | sed '1d')"
  require_http_success "create FIRST_OWNER invitation" "$invite_http_code" "$invite_body"
  echo "firstOwnerInvitationCreated=true status=$(json_get "$invite_body" status)"

  for _ in $(seq 1 20); do
    after_invite_mail_count="$(mailpit_count)"
    if [ "$after_invite_mail_count" -gt "$before_invite_mail_count" ]; then
      echo "mailpitFirstOwnerMailArrived=true countDelta=$((after_invite_mail_count - before_invite_mail_count))"
      break
    fi
    sleep 2
  done
  if [ "${after_invite_mail_count:-0}" -le "$before_invite_mail_count" ]; then
    echo "ERROR: FIRST_OWNER email did not arrive in Mailpit" >&2
    exit 1
  fi
else
  echo "tenantFirstOwnerFlow=skipped reason=PHASE8_PLATFORM_ACCESS_TOKEN_or_PHASE8_PLATFORM_ACTOR_ID_missing"
fi

echo "phase8E2E=completed"
