#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "$0")/../.."
missing=0
for tool in caddy systemd-analyze curl ss java psql pg_dump pg_restore age; do
  if command -v "$tool" >/dev/null; then printf 'FOUND %s\n' "$tool"; else printf 'MISSING %s\n' "$tool"; missing=1; fi
done
for file in deploy/scripts/*.sh; do bash -n "$file"; done
printf 'PASS: production bash syntax\n'
export APP_DOMAIN=d3-validation.invalid PROXY_SHARED_SECRET=synthetic-validation-only-0000000000000000
if command -v caddy >/dev/null; then caddy validate --adapter caddyfile --config deploy/Caddyfile; else echo 'BLOCKED: native Caddy validation'; fi
if command -v systemd-analyze >/dev/null; then systemd-analyze verify deploy/systemd/*.service deploy/systemd/*.timer; else echo 'BLOCKED: native systemd validation'; fi
if [[ ${D3_ISOLATED_STAGING:-} != yes ]]; then
  echo 'BLOCKED: runtime checks require separately provisioned synthetic staging; see docs/D3_OPERATOR_CHECKLIST.md'
  exit 2
fi
: "${D3_STAGING_ORIGIN:?Set isolated staging HTTPS origin}"
[[ $D3_STAGING_ORIGIN == https://* ]] || exit 2
systemctl is-active --quiet threadkeeper caddy
listeners=$(ss -H -ltn 'sport = :8080')
[[ -n $listeners ]] && ! grep -Eq '0\.0\.0\.0:8080|\*:8080|\[::\]:8080' <<< "$listeners"
grep -q '127.0.0.1:8080' <<< "$listeners"
headers=$(curl --fail --silent --show-error --head "$D3_STAGING_ORIGIN/")
for header in strict-transport-security content-security-policy x-content-type-options referrer-policy x-frame-options; do
  grep -qi "^$header:" <<< "$headers"
done
for endpoint in health ready metrics; do
  [[ $(curl --silent --show-error -o /dev/null -w '%{http_code}' "$D3_STAGING_ORIGIN/$endpoint") == 404 ]]
done
echo 'PASS: staging service active, loopback listener, verified HTTPS and security headers/private endpoints'
echo 'PENDING: forwarded-header spoofing and graceful shutdown evidence; follow operator checklist'
exit 2