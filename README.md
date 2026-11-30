# Threadkeeper 线记

Threadkeeper is an independent productivity and planning app for work and study. It brings commitments, deadlines, dependencies, and focus sessions into one workspace so you can see what to work on next and what is waiting on someone else.

[Live demo](https://threadkeeper-iqf5.onrender.com/) · [User guide](docs/USER_GUIDE.md) · [Deployment guide](docs/RENDER-FREE.md)

After signing in, choose **Explore sample workspace** to try the full application with fictional university records. Switch back to Personal to see your own workspace.

## Features

- **Commitments and follow-ups** — capture commitments, link dependencies, and track items you are waiting on.
- **Planning views** — use Today, Schedule, and Timeline to see upcoming work, and Semester to organize courses and academic milestones.
- **Focus and review** — start, pause, and resume focus sessions tied to commitments, then review activity in the weekly review.
- **Interface preferences** — switch between English and Chinese and choose from the Sage Study, Cozy Dark, and Clear System themes.

## Screenshots

These views show the fictional university records in the Sample Workspace.

| Preview | View |
| --- | --- |
| [![Threadkeeper dashboard](docs/screenshots/dashboard.png)](docs/screenshots/dashboard.png) | **Dashboard** — see the suggested next task, today’s plan, and upcoming deadlines. |
| [![Threadkeeper weekly calendar](docs/screenshots/schedule.png)](docs/screenshots/schedule.png) | **Schedule** — see classes and other commitments on the weekly calendar. |
| [![Threadkeeper commitment list](docs/screenshots/commitments.png)](docs/screenshots/commitments.png) | **Commitments** — scan tasks by due date, priority, estimate, and status. |

## Technology stack

| Layer | Technologies |
| --- | --- |
| Frontend | React, TypeScript, Vite, React Router, Tailwind CSS |
| Backend | Scala 3, Cats Effect, http4s, Circe, sbt |
| Data | PostgreSQL, JDBC, HikariCP |
| Authentication and deployment | Auth0 (OpenID Connect), Caddy, Docker, Render, Supabase |

## Architecture

```mermaid
flowchart LR
    Browser["Browser"] -->|HTTPS| Render["Render HTTPS ingress"]
    subgraph Container["Render Docker service"]
        Caddy["Caddy"]
        SPA["React static assets"]
        API["Scala / http4s API"]
        Caddy -->|Static files| SPA
        Caddy -->|"/auth/* and /api/*"| API
    end
    Render --> Caddy
    Browser -->|Hosted sign-in| Auth0["Auth0"]
    API -->|OIDC code exchange| Auth0
    API -->|"JDBC over verified TLS"| DB["Supabase PostgreSQL"]
```

Caddy serves the Vite build and proxies authentication and API requests to the Scala process on loopback. Docker builds the frontend and stages the JVM runtime. Render terminates public HTTPS, and Supabase stores application data and sessions outside the container. [Architecture overview](docs/ARCHITECTURE_OVERVIEW.md) · [Render deployment](docs/RENDER-FREE.md)

### Authentication and data isolation

Auth0 handles sign-in through OIDC authorization code flow with PKCE. The backend issues an opaque session cookie with Secure, HttpOnly, and SameSite=Lax attributes, stores its hash in PostgreSQL, and checks the request origin and a session-bound CSRF token on application API calls.

The backend derives the account ID from the validated session and sets it in each application database transaction. PostgreSQL row-level security uses that context to scope protected records to their owner. The runtime database role is separate from the migration owner. [Authentication](docs/AUTHENTICATION.md) · [Data ownership](docs/OWNERSHIP.md) · [Security](SECURITY.md)

## Local development

Use JDK 21, sbt 1.10.11, Node.js 24 with npm, and PostgreSQL 18.

1. Create a fresh PostgreSQL database named `threadkeeper_public_dev` with separate migration-owner and restricted runtime roles. Use the [auth environment example](backend/.env.auth.example), [runtime environment example](deploy/backend.env.example), and [installation guide](docs/INSTALLATION.md) to set private environment variables in your shell. sbt does not load dotenv files automatically.
2. Set `APP_ENV=development` and configure a trusted local HTTPS origin, for example `https://threadkeeper.test` mapped to loopback. Register that origin with `/auth/callback` appended as an allowed Auth0 callback URL.
3. Initialize the empty development database using the migration owner. Run the auth, application, and hardening migrations in that order. Set `AUTH_SCHEMA_ACTION=initialize-new-public` for the auth migration, and `APPLICATION_SCHEMA_ACTION=upgrade` and `APP_RUNTIME_ROLE` for the application and hardening steps. Use the commands and role grants in the [installation guide](docs/INSTALLATION.md).
4. Switch to the restricted runtime credentials. From `backend/`, run `sbt run`. From `frontend/`, run `npm ci` and then `npm run dev -- --host 127.0.0.1 --port 5173`.
5. Configure the reverse proxy to route `/auth/*`, `/api/*`, and `/demo-api/*` to the backend and other requests to Vite, then open the local HTTPS origin. Use the proxy headers in [deploy/Caddyfile](deploy/Caddyfile) as a reference and set the same proxy shared secret on both sides.

## Known limitations

- The public demo runs on Render Free. The service can sleep after inactivity, so the first request after a pause can take longer while the container starts.
- The live workspace requires Auth0 sign-in. Local development also requires an OIDC client, a dedicated database, and a trusted HTTPS origin.
- Startup verifies the deployed database schema. Schema upgrades are explicit deployment steps. [Deployment guide](docs/DEPLOYMENT.md)

## Licensing and attribution

No project license has been granted. Third-party components retain their own terms. See [publication notes](docs/PUBLICATION.md), [licensing review](docs/LICENSING_REVIEW.md), and [third-party notices](THIRD_PARTY_NOTICES.md).
