#!/usr/bin/env bash
# Runs the migrations of the last release on an empty database, loads the
# release's sample data, and then runs the migrations of this commit on top
# (Chapters 20 and 22). This is what happens in production during the next
# deployment. Flyway fails if a new migration does not apply, also to a table
# with rows, and if a migration that was already released has been changed.
# Finally, the sample data of this commit must fit its own schema, because the
# check of the next release will load it.
#
# Starts its own PostgreSQL with Docker Compose, prepared like production:
# one schema and one user per module (deploy/compose/postgres, next to the
# backend).
set -euo pipefail

# Works from the backend's folder, wherever the repository keeps it.
backend="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
root="$(git -C "${backend}" rev-parse --show-toplevel)"
in_repo="$(git -C "${backend}" rev-parse --show-prefix)"
in_repo="${in_repo%/}"
compose=(docker compose --project-name helpdesk-migrations -f "${backend}/../deploy/compose/compose.yaml")
flyway_image="flyway/flyway:${FLYWAY_VERSION:-11}"
work="$(mktemp -d)"

cleanup() {
  "${compose[@]}" down --volumes >/dev/null 2>&1 || true
  rm -rf "${work}"
}
trap cleanup EXIT

"${compose[@]}" up --detach --wait postgres
network="helpdesk-migrations_default"

# module, schema, and user; the migrations are in .../resources/db/<module>
modules=("tickets tickets helpdesk_tickets"
         "customers customers helpdesk_customers"
         "teams teams helpdesk_teams"
         "service-levels service_levels helpdesk_service_levels")

migrate() {
  local base="$1"
  for entry in "${modules[@]}"; do
    read -r module schema user <<<"${entry}"
    local location="${base}/${module}/adapters/src/main/resources/db/${module}"
    [[ -d "${location}" ]] || continue
    echo "Migrating ${module} with ${location#"${work}"/}"
    docker run --rm --network "${network}" -v "${location}:/flyway/sql:ro" "${flyway_image}" \
      -url="jdbc:postgresql://postgres:5432/helpdesk" -user="${user}" -password=local \
      -schemas="${schema}" -locations=filesystem:/flyway/sql -validateMigrationNaming=true \
      -outputType=json migrate >/dev/null
  done
}

# Invented rows in every table, from scripts/sample-data
load_sample_data() {
  local base="$1"
  for entry in "${modules[@]}"; do
    read -r module _ user <<<"${entry}"
    local file="${base}/scripts/sample-data/${module}.sql"
    [[ -f "${file}" ]] || continue
    echo "Loading the sample data of ${module}"
    "${compose[@]}" exec -T -e PGPASSWORD=local postgres \
      psql --quiet -v ON_ERROR_STOP=1 -U "${user}" -d helpdesk >/dev/null <"${file}"
  done
}

release="$(git -C "${root}" describe --tags --abbrev=0 --match 'v*' 2>/dev/null || true)"
if [[ -n "${release}" ]] && ! git -C "${root}" cat-file -e "${release}:${in_repo}" 2>/dev/null; then
  echo "Release ${release} keeps the backend elsewhere: only this commit's migrations are checked."
elif [[ -n "${release}" ]]; then
  echo "The schema and sample data of release ${release}"
  mkdir -p "${work}/release"
  git -C "${root}" archive "${release}:${in_repo}" | tar -x -C "${work}/release"
  migrate "${work}/release"
  load_sample_data "${work}/release"

  echo "The migrations of this commit"
  migrate "${backend}"

  echo "The sample data of this commit, on a new database"
  "${compose[@]}" down --volumes >/dev/null 2>&1
  "${compose[@]}" up --detach --wait postgres
fi

migrate "${backend}"
load_sample_data "${backend}"
echo "All migrations applied."
