set -euo pipefail

export HTTP_PORT=8080
export TRUSTED_PROXY_ADDRESS=127.0.0.1
: "${PORT:?Render PORT is required}" "${APP_ORIGIN:?Set the canonical HTTPS origin}"
export APP_DOMAIN="${APP_ORIGIN#https://}"
export GOMEMLIMIT=48MiB

# Render terminates TLS. Keep the existing proxy policy and add a health route.
sed -e 's/^\s*admin 127.0.0.1:2019/\tadmin off/' \
    -e 's/^{$APP_DOMAIN} {/:{$PORT} {\n\thandle \/render-health {\n\t\trewrite * \/health\n\t\treverse_proxy 127.0.0.1:8080\n\t}/' \
    /opt/threadkeeper/base.Caddyfile > /tmp/threadkeeper.Caddyfile

trap 'kill -TERM "${backend:-}" "${proxy:-}" 2>/dev/null || true; wait || true' EXIT
trap 'exit 143' TERM INT
java -Xms64m -Xmx224m -XX:+UseSerialGC -XX:ActiveProcessorCount=2 \
    -XX:+ExitOnOutOfMemoryError -cp '/opt/threadkeeper/lib/*' Main &
backend=$!
caddy run --config /tmp/threadkeeper.Caddyfile --adapter caddyfile &
proxy=$!
wait -n "$backend" "$proxy"
