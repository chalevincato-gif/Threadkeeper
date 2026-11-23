#!/usr/bin/env bash
set -euo pipefail
umask 077
: "${OPERATIONS_TARGET:?Set OPERATIONS_TARGET=public-product}"
: "${PGDATABASE:?Explicit NEW empty restore database required}"
: "${PGSERVICE:?Private restore service configuration required}"
: "${AGE_IDENTITY:?Private age identity path required}"
: "${RESTORE_ARCHIVE:?Encrypted archive path required}"
[[ "$OPERATIONS_TARGET" == public-product && "$PGDATABASE" =~ ^threadkeeper_public_[a-z0-9_]+$ ]] || exit 2
[[ "$(psql --dbname="$PGDATABASE" -XAt -v ON_ERROR_STOP=1 -c "select count(*) from pg_tables where schemaname not in ('pg_catalog','information_schema')")" == 0 ]] || { echo 'Restore target is not empty' >&2; exit 2; }
age -d -i "$AGE_IDENTITY" "$RESTORE_ARCHIVE" | pg_restore --dbname="$PGDATABASE" --no-owner --no-acl --exit-on-error --single-transaction
printf '%s\n' 'Restore complete. Keep traffic OFF. Reapply runtime grants, deletion ledger, schema/role checks, and isolation verification before startup.'
