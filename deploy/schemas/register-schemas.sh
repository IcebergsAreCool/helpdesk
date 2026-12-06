#!/usr/bin/env bash
# Registers every event schema in the company's schema registry (Chapter 16),
# one subject per schema file, such as helpdesk.ticket-created-v1. The
# registry checks each new version against the previous one and rejects it
# if it is not compatible; then this script fails, and so does the release.
#
#   SCHEMA_REGISTRY_URL=https://schemas.example.com SCHEMA_REGISTRY_TOKEN=... register-schemas.sh
set -euo pipefail

: "${SCHEMA_REGISTRY_URL:?Set SCHEMA_REGISTRY_URL}"
: "${SCHEMA_REGISTRY_TOKEN:?Set SCHEMA_REGISTRY_TOKEN}"

cd "$(git rev-parse --show-toplevel)/code/backend"

find . -path '*/src/main/resources/events/*.schema.json' -not -path '*/target/*' | sort | while read -r file; do
  subject="helpdesk.$(basename "${file}" .schema.json)"
  echo "Registering ${subject}"
  jq -n --rawfile schema "${file}" '{schemaType: "JSON", schema: $schema}' |
    curl --fail-with-body --silent --show-error \
      -H "Authorization: Bearer ${SCHEMA_REGISTRY_TOKEN}" \
      -H "Content-Type: application/vnd.schemaregistry.v1+json" \
      --data @- \
      "${SCHEMA_REGISTRY_URL}/subjects/${subject}/versions"
  echo
done
