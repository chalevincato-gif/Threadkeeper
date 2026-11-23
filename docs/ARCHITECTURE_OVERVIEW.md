# Architecture

Threadkeeper is a modular monolith: the original React/TypeScript/Vite application, a Scala 3/http4s backend using Cats Effect IO and one PostgreSQL database. Logical services share a runtime and are not microservices. No external AI API is required.

| Module | Responsibility |
| --- | --- |
| commitments | Tasks, dependencies, follow-ups and historical evidence |
| focus | Focus sessions, segments and What-If comparisons |
| insights | Reviews, friction and study intelligence |
| schedule | Recurrence, exceptions, availability and recovery blocks |
| academics | Semesters, courses, milestones and workload planning |
| rewards | Choices, milestones and claims |
| planning | Explainable next-action recommendations |
| system | Configuration, authentication, transactions, transport and export |

Main.scala composes infrastructure and routes. Each service owns typed API messages, routes, calculations and table operations. JDBC resources use Cats Effect Resource and IO.blocking; request plans run within system-owned transactions. Authoritative wire contracts live in API message codecs.

Server-side OIDC issues opaque PostgreSQL-backed sessions. Authenticated identity is installed transaction-locally; owner-filtered views, composite constraints and forced row-level security isolate accounts. Schema 12 adds persistent hardening data. Explicit owner migrations are separate from restricted-runtime startup, which only verifies.

React routes compose pages, shared components, feature hooks and typed API callers. Session boundaries scope server-data invalidation to the active account. English/Chinese and theme preferences live in shared providers. Cozy photos and notes use browser-local IndexedDB; they are not server backup data. Forecasts use deterministic heuristics; rescue writes require confirmation.

Caddy serves the original frontend and proxies same-origin authentication/API traffic to loopback. See DEPLOYMENT.md for outstanding runtime acceptance. The separate static demonstration is outside the product release.
