# Installation

## Requirements

JDK 21 (set JAVA_HOME and PATH), sbt 1.10.11, Node.js 24/npm and PostgreSQL 18. The runtime requires a fresh dedicated database, OIDC configuration, a restricted database role and a same-origin HTTPS reverse proxy. Java 8 is unsupported.

## Database and authentication

Create a NEW empty database named threadkeeper_public_<environment>. Use separate migration-owner and restricted runtime roles. Configure private environment variables using backend/.env.auth.example and deploy/backend.env.example; examples contain placeholders, not working credentials. sbt does not automatically load dotenv files: export the variables in your shell before invoking commands.

1. With migration credentials and DATABASE_PURPOSE=new-public-product, run `sbt 'runMain services.system.auth.ApplyAuthMigration'` from backend/.
2. Set APPLICATION_SCHEMA_ACTION=upgrade and APP_RUNTIME_ROLE to the restricted runtime role; run `sbt 'runMain services.system.ApplyApplicationMigrations'`. Follow [ownership](OWNERSHIP.md) for grants and role requirements.
3. With migration credentials and APPLICATION_SCHEMA_ACTION=upgrade, run `sbt 'runMain services.system.production.ApplyHardeningMigration'` to apply schema 12: production startup verifies the schema and does not perform migrations. See [deployment](DEPLOYMENT.md); this guide does not authorize production migration.
4. Switch DB_USER/DB_PASSWORD to runtime credentials. Configure the exact HTTPS APP_ORIGIN and OIDC callback APP_ORIGIN/auth/callback. Never use migration credentials for Main.

From frontend/: `npm ci`, then `npm run dev -- --host 127.0.0.1 --port 5173`. From backend/: `sbt run`. Put both behind the local HTTPS origin; proxy /auth/* and /api/* to backend loopback and the remaining paths to Vite. Secure session cookies are never relaxed. See [authentication](AUTHENTICATION.md).

For a production artifact use `npm run build` from frontend/ and `sbt stageRuntime` from backend/. Stage frontend/dist and backend/target/runtime using the deployment layout. Do not use the separate static demo. Linux service and browser validation remain mandatory before enabling traffic.

## Verification

Use the existing CI commands for development changes. IOApp checks require explicit runMain execution. Never run disposable integration harnesses against existing databases. The release preparation did not repeat already-passed tests. [Publication status](PUBLICATION.md) lists remaining gates.
