#!/usr/bin/env bash
set -euo pipefail
umask 077
: "${OPERATIONS_TARGET:?Set OPERATIONS_TARGET=public-product}"
: "${PGDATABASE:?Explicit new public-product database required}"
: "${PGSERVICE:?Use a private libpq service with verified TLS and backup credentials}"
: "${BACKUP_DIR:?Private backup directory required}"
: "${AGE_RECIPIENT:?Offline-managed age public recipient required}"
[[ "$OPERATIONS_TARGET" == public-product && "$PGDATABASE" =~ ^threadkeeper_public_[a-z0-9_]+$ ]] || exit 2
mkdir -p -- "$BACKUP_DIR"
archive="$BACKUP_DIR/threadkeeper-$(date -u +%Y%m%dT%H%M%SZ).dump.age"
[[ ! -e "$archive" ]] || exit 2
pg_dump --dbname="$PGDATABASE" --format=custom --no-owner --no-acl \
  --exclude-table-data=tk_auth.sessions --exclude-table-data=tk_auth.login_attempts \
  --exclude-table-data=tk_auth.rate_limits --exclude-table-data=tk_auth.export_limits \
  | age -r "$AGE_RECIPIENT" -o "$archive"
sha256sum "$archive" > "$archive.sha256"
printf '%s\n' 'Encrypted backup completed; verify and copy off-host.'
