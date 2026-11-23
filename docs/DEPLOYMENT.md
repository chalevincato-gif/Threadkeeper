# Deployment preparation

No production deployment is certified. Product artifacts are frontend/dist and backend/target/runtime. Stage the frontend under /opt/threadkeeper/current/frontend, runtime jars under /opt/threadkeeper/current/backend/lib and deploy/scripts under /opt/threadkeeper/current/ops. Caddy and systemd templates are in deploy/. Do not release the separate static demo.

Backend must listen only on 127.0.0.1:8080 behind same-origin Caddy HTTPS. Keep /health, /ready and /metrics private. Configure placeholders privately: exact OIDC origin, distinct random server keys, PostgreSQL verify-full TLS and restricted runtime credentials. Startup verifies schema 12 and never migrates. See INSTALLATION.md for explicit migration steps; no production migration is authorized.

Actual production scripts backup.sh/restore.sh use explicit public-product database names, libpq services and age encryption. Restore only into a NEW empty database. Reapply runtime grants and deletion records before traffic. Initial backup retention is 30 days with restricted off-host storage. Artifact rollback does not reverse schema migrations.

## Outstanding verification

Prior backend compilation, authentication, ownership, PostgreSQL integration, hardening, restart quota and Windows equivalent encrypted restore checks passed. They were not repeated during publication preparation.

Required before public traffic: original-frontend mocked-OIDC browser login, restoration, logout, expiry, two-user/cache isolation, English/Chinese and themes; native Caddy and successful systemd validation; isolated Linux loopback, HTTPS/forwarded/security headers, service startup and graceful shutdown; actual production bash backup/restore with synthetic Linux data. Existing Ubuntu lacks Caddy/JDK/PostgreSQL tools/age, and earlier systemd verification failed on missing executables. Static inspection and bash syntax are not runtime certification.

Run bash deploy/scripts/validate-d3.sh and follow D3_OPERATOR_CHECKLIST.md on separately provisioned isolated staging. The validator intentionally reports incomplete manual gates. Configure an actual operator privacy notice and private security reporting channel before public service operation. Publication rights gates are in PUBLICATION.md.
