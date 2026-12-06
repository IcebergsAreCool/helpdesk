#!/usr/bin/env bash
# Uploads the frontend build to the bucket for static content (Chapter 22).
# The order matters: the hashed files first, index.html last. Old files are
# never deleted here; a lifecycle rule of the bucket removes them after 30 days.
#
#   STATIC_BUCKET=helpdesk-static S3_ENDPOINT=https://s3.storage.example.com scripts/upload.sh
#   scripts/upload.sh --index-only   # after Argo CD reports the new backend healthy
set -euo pipefail

: "${STATIC_BUCKET:?Set STATIC_BUCKET, such as helpdesk-static}"
: "${S3_ENDPOINT:?Set S3_ENDPOINT, the address of the storage}"

cd "$(dirname "$0")/.."
test -f dist/index.html || { echo "No build in dist/: run npm run build first" >&2; exit 1; }

bucket="s3://${STATIC_BUCKET}"

if [[ "${1:-}" != "--index-only" ]]; then
  # Files with a hash in their name never change: browsers may keep them for a year.
  aws s3 cp dist/assets "${bucket}/assets" --recursive \
      --endpoint-url "${S3_ENDPOINT}" \
      --cache-control "public, max-age=31536000, immutable"
fi

if [[ "${1:-}" != "--assets-only" ]]; then
  # index.html names the current files: browsers must check it on every visit.
  aws s3 cp dist/index.html "${bucket}/index.html" \
      --endpoint-url "${S3_ENDPOINT}" \
      --cache-control "no-cache"
fi
