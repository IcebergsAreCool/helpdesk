#!/usr/bin/env bash
# Replaces all rules of the helpdesk in the log monitoring with the given file.
# The token comes from the pipeline's secrets, never from the repository.
set -euo pipefail

rules_file="$1"
: "${LOG_MONITORING_URL:?LOG_MONITORING_URL is not set}"
: "${LOG_MONITORING_TOKEN:?LOG_MONITORING_TOKEN is not set}"

curl --fail --silent --show-error \
  --request PUT \
  --header "Authorization: Bearer ${LOG_MONITORING_TOKEN}" \
  --header "Content-Type: application/yaml" \
  --data-binary "@${rules_file}" \
  "${LOG_MONITORING_URL}/api/v1/rule-sets/helpdesk"

echo "Uploaded the helpdesk's log rules from ${rules_file}"
