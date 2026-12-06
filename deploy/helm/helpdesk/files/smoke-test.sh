#!/bin/sh
# The smoke test after every sync (Chapter 23). It proves that the gateway,
# the token check, the application, and the database work together in this
# environment, and in the test environment also the way through Kafka.
#
#   HELPDESK_URL                the helpdesk's address at the API gateway
#   TOKEN_URL                   Keycloak's token endpoint
#   CLIENT_ID, CLIENT_SECRET    the smoke test's own partner client, from the secret store
#   KNOWN_TICKET                a ticket of the test organization, read in every environment
#   OPEN_TICKET                 "true" where the smoke test may open tickets
set -eu

fail() {
  echo "Smoke test failed: $*" >&2
  exit 1
}

echo "Every module is ready"
curl -fsS -o /dev/null http://helpdesk:8080/q/health/ready ||
  fail "the application is not ready"

echo "The smoke test's client logs in at Keycloak"
token="$(curl -fsS -u "${CLIENT_ID}:${CLIENT_SECRET}" -d grant_type=client_credentials "${TOKEN_URL}" |
  sed -n 's/.*"access_token":"\([^"]*\)".*/\1/p')"
[ -n "${token}" ] || fail "Keycloak gave no access token"

echo "The partner API returns ${KNOWN_TICKET} through the gateway"
curl -fsS -o /dev/null -H "Authorization: Bearer ${token}" \
    "${HELPDESK_URL}/partner/v1/tickets/${KNOWN_TICKET}" ||
  fail "the partner API did not return ${KNOWN_TICKET}"

if [ "${OPEN_TICKET:-false}" = true ]; then
  echo "A new ticket is assigned by the Teams module, through Kafka"
  number="$(curl -fsS -H "Authorization: Bearer ${token}" \
      -H "Content-Type: application/json" \
      -H "Idempotency-Key: smoke-test-$(date +%s)-$$" \
      -d '{"title":"Smoke test","description":"Opened by the smoke test after a deployment.","category":"OTHER","priority":"LOW"}' \
      "${HELPDESK_URL}/partner/v1/tickets" |
    sed -n 's/.*"number":"\([^"]*\)".*/\1/p')"
  [ -n "${number}" ] || fail "no ticket was opened"
  attempts=0
  until curl -fsS -H "Authorization: Bearer ${token}" "${HELPDESK_URL}/partner/v1/tickets/${number}" |
      grep -q '"status":"ASSIGNED"'; do
    attempts=$((attempts + 1))
    [ "${attempts}" -lt 30 ] || fail "${number} was not assigned within a minute"
    sleep 2
  done
fi

echo "Smoke test passed"
