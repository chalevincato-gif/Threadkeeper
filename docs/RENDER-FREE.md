# Render Free public beta

## Supabase Free

1. Create a new Free project dedicated to Threadkeeper. In **Connect**, select **Session pooler** for IPv4 and copy the host, port (5432), and project reference. Download the server CA from the dashboard. Use verified TLS on every connection. Keep the database and the pooler in the same Supabase project.
2. Connect with the project database administrator. Create the dedicated database with `CREATE DATABASE threadkeeper_public_production;` as a standalone statement. Reconnect to that database and confirm `SELECT current_database();`. Confirm the session pooler accepts this database and a custom login before proceeding.
3. In the dedicated database create the runtime role with `CREATE ROLE threadkeeper_app LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE NOINHERIT NOREPLICATION;`. Set its password privately using psql's `\password threadkeeper_app`. Grant CONNECT to the runtime role and ensure it has no owner membership or schema CREATE privileges. Keep application schemas out of the Supabase Data API and disable the Data API for the dedicated project if unused.
4. When ready to initialize manually, use the migration credentials and the new database settings in the table below. For the session pooler the JDBC username is the role name followed by a dot and the project reference. Set `APP_RUNTIME_ROLE=threadkeeper_app` (the SQL role name), `AUTH_SCHEMA_ACTION=initialize-new-public` and `APPLICATION_SCHEMA_ACTION=upgrade`. From `backend`, run these commands in order and stop on any failure.

```text
sbt "runMain services.system.auth.ApplyAuthMigration"
sbt "runMain services.system.ApplyApplicationMigrations"
sbt "runMain services.system.production.ApplyHardeningMigration"
```

The migration login owns the schema and the existing migrations grant runtime access. See [ownership](OWNERSHIP.md). If Supabase rejects custom database routing, role access, or verified TLS, resolve the provider compatibility before proceeding.

## Auth0 Free and Render Free

1. In Auth0 create a **Regular Web Application** in a Free tenant. Enable its database connection with public signups and use Universal Login. Set Allowed Callback URLs to `https://<service>.onrender.com/auth/callback` and Allowed Logout URLs to `https://<service>.onrender.com/`. Use the assigned hostname once Render confirms it.
2. In a free Render workspace choose **New → Web Service**, select the existing public GitHub repository and branch containing the prepared files, choose **Docker** and **Free**, and keep the repository root and default Dockerfile. Disable automatic deploys while validating the configuration. Supply the variables below and add the Supabase CA as a Render secret file named `postgres-ca.pem`. Set the health check path to `/render-health`. Use the assigned HTTPS hostname in both Render and Auth0.
3. When going live manually, verify signup, login, logout, secure HttpOnly session cookies, and data persistence across a restart. Use two accounts to confirm their records are isolated. Check logs for healthy startup and the memory graph during cold start and concurrent use.

| Render variable | Value |
| --- | --- |
| APP_ENV | production |
| APP_ORIGIN | `https://<service>.onrender.com` without a trailing slash |
| DATABASE_PURPOSE | new-public-product |
| PROXY_SHARED_SECRET, RATE_LIMIT_HASH_KEY | Two independently generated random values, each at least 32 characters |
| DB_HOST, DB_PORT | Supabase session pooler host and 5432 |
| DB_NAME | threadkeeper_public_production |
| DB_USER | `threadkeeper_app.<project-ref>` |
| DB_PASSWORD | Runtime role password |
| DB_SSL_MODE | verify-full |
| DB_SSL_ROOT_CERT | /etc/secrets/postgres-ca.pem (local CA file path when migrating) |
| DB_MAX_POOL_SIZE | 3 |
| DB_CONNECTION_TIMEOUT_MS | 5000 |
| OIDC_ISSUER | `https://<tenant-domain>/` |
| OIDC_CLIENT_ID, OIDC_CLIENT_SECRET | Regular Web Application settings |

Render provides `PORT`. The entrypoint sets `HTTP_PORT=8080` and `TRUSTED_PROXY_ADDRESS=127.0.0.1`. Set `SESSION_IDLE_SECONDS=28800` (8 hours) and `SESSION_ABSOLUTE_SECONDS=604800` (7 days), or remove both overrides to use these defaults. New sign-ins issue a cookie with the same maximum lifetime as the database session. Previously issued cookies keep their original expiration.

## Limits and launch checks

After signing in, select **Explore sample workspace** to load the fictional university records. The first open seeds data in one transaction under a separate owner scope linked to the signed-in account. Subsequent opens preserve edits. Caddy sends `/demo-api/*` to the same authenticated Scala service as `/api/*`. This uses the existing PostgreSQL schema and runtime grants, with no separate database, account credentials, or migration.

Keep each workspace on its free plan and omit a Render payment method. Render sleeps after 15 idle minutes, has a cold start, uses ephemeral disk, and applies shared monthly instance-hour, build, and bandwidth quotas. Supabase Free has a 500 MB database and may pause after a week of inactivity. Auth0 Free applies monthly active-user and authentication rate limits. Review the current limits in [Render](https://render.com/docs/free), [Supabase](https://supabase.com/pricing), and [Auth0](https://auth0.com/pricing).

A 224 MiB Java heap, Serial GC, two JVM-visible CPUs, a three-connection pool, and a soft 48 MiB Caddy Go memory target make 512 MB plausible for light traffic. Measure combined container memory at startup and under representative concurrent requests. JVM native memory and Caddy memory outside the Go target also count. The Docker daemon was unavailable during preparation. The build and memory envelope remain unverified. The reused Caddy configuration passes its immediate peer address for IP limits. Render ingress may share these limits across visitors, so verify behavior from two client networks before opening the beta.

## Export and recovery

Use a PostgreSQL client at least as new as the server. Connect with migration credentials over verified TLS to the dedicated database and export the complete application database to a private location outside Git. Supply credentials via a password prompt or protected password file.

```sh
pg_dump --format=custom --file=threadkeeper.dump
pg_restore --list threadkeeper.dump
```

Set `PGHOST`, `PGPORT`, `PGDATABASE`, `PGUSER`, `PGSSLMODE=verify-full` and `PGSSLROOTCERT` to the verified connection settings first. Preserve role names and Auth0 tenant configuration separately. Database dumps contain user records and session data. Encrypt them and keep them private.

To recover a paused project, resume it from Supabase and check service health. For a lost database, provision an empty dedicated database, recreate the runtime role with the same SQL name and a new password, and restore using the migration login with `pg_restore --exit-on-error --single-transaction --dbname=threadkeeper_public_production threadkeeper.dump`. Keep the original ownership and ACLs. Verify role restrictions, forced RLS and tenant isolation before accepting traffic. Clear restored sessions and pending login attempts before reopening the beta to require fresh authentication. Keep the original Auth0 tenant and connection so existing user identifiers still match the restored data.
