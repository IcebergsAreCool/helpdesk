#!/usr/bin/env bash
# Compares the committed API description with the one of the last release,
# and fails if an operation of the partner API changed in a breaking way
# (Chapters 20 and 24). Breaking changes to the frontend API are allowed,
# because the React app is released together with the backend.
set -euo pipefail

# Works from the folder of the API description, wherever the repository keeps it.
cd "$(dirname "${BASH_SOURCE[0]}")"

previous_tag="$(git describe --tags --abbrev=0 --match 'v*' 2>/dev/null || true)"
if [[ -z "${previous_tag}" ]]; then
  echo "No release yet: nothing to compare with."
  exit 0
fi

previous="$(mktemp)"
trap 'rm -f "${previous}"' EXIT
if ! git show "${previous_tag}:./helpdesk-api.yaml" > "${previous}" 2>/dev/null; then
  echo "Release ${previous_tag} has no API description: nothing to compare with."
  exit 0
fi

echo "Comparing helpdesk-api.yaml with release ${previous_tag}"
oasdiff breaking "${previous}" helpdesk-api.yaml --match-path '^/partner/' --fail-on ERR
