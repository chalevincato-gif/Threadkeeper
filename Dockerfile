FROM node:24-bookworm-slim AS frontend
WORKDIR /build
COPY frontend/ ./
RUN npm ci && npm run build

FROM eclipse-temurin:21-jdk-jammy AS backend
WORKDIR /build
COPY backend/ ./
RUN curl -fsSL https://github.com/sbt/sbt/releases/download/v1.10.11/sbt-1.10.11.tgz -o /tmp/sbt.tgz \
    && tar -xzf /tmp/sbt.tgz -C /tmp \
    && /tmp/sbt/bin/sbt -batch stageRuntime

FROM caddy:2-alpine AS proxy
FROM eclipse-temurin:21-jre-jammy
COPY --from=proxy /usr/bin/caddy /usr/local/bin/caddy
COPY --from=backend /build/target/runtime/lib/ /opt/threadkeeper/lib/
COPY --from=frontend /build/dist/ /opt/threadkeeper/current/frontend/
COPY deploy/Caddyfile /opt/threadkeeper/base.Caddyfile
COPY deploy/render-start.sh /opt/threadkeeper/render-start.sh
WORKDIR /opt/threadkeeper
USER 10001:10001
ENTRYPOINT ["/bin/bash", "/opt/threadkeeper/render-start.sh"]
