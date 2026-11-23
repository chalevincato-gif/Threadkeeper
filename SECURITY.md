# Security

v0.1.0-beta is unreleased; no support period has started. Server-side OIDC, opaque PostgreSQL sessions, CSRF checks and per-account database isolation are implemented. Backend must remain on loopback behind the configured HTTPS proxy. Remaining browser and Linux runtime acceptance is documented in docs/DEPLOYMENT.md.

Do not disclose credentials, personal records or exploit details in public issues. No private reporting channel is configured yet: the maintainer must enable and test GitHub private vulnerability reporting or provide a private contact before publication. No reporting address is invented here.

Rotate exposed credentials; deleting a file does not revoke them. Use synthetic data for reproduction and do not attach database dumps or session cookies to reports.
