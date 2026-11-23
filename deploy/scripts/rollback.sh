#!/usr/bin/env bash
set -euo pipefail
: "${TARGET_RELEASE:?Explicit immutable release directory required}"
: "${PGSERVICE:?Private schema-check service required}"
: "${PGDATABASE:?Explicit public-product database required}"
[[ "$PGDATABASE" =~ ^threadkeeper_public_[a-z0-9_]+$ ]] || exit 2
release="$(readlink -f -- "$TARGET_RELEASE")"
[[ "$release" == /opt/threadkeeper/releases/* && -d "$release/backend/lib" && -f "$release/frontend/index.html" ]] || exit 2
[[ "$(cat "$release/SCHEMA_COMPATIBILITY")" == 12 ]] || { echo 'Artifact is incompatible with schema 12' >&2; exit 2; }
[[ "$(psql --dbname="$PGDATABASE" -XAt -v ON_ERROR_STOP=1 -c 'select max(version) from public.schema_migrations')" == 12 ]] || exit 2
[[ ! -e /opt/threadkeeper/.next ]] || exit 2
systemctl stop threadkeeper
ln -s -- "$release" /opt/threadkeeper/.next
mv -T /opt/threadkeeper/.next /opt/threadkeeper/current
systemctl start threadkeeper
curl --fail --silent --show-error --max-time 3 http://127.0.0.1:8080/ready
