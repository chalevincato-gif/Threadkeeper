# D2 ownership and isolation

The original React pages and Scala message plans are retained. Schema 11 adds tenant isolation without assigning any existing Personal records to public accounts. Keep the service private pending the remaining D3 release hardening.

## Verified results

On PostgreSQL 18, all 61 registered operations passed valid owned requests and forged cross-user references in both directions, with foreign-row snapshots checked before rollback. Every message also rejected forged ownership fields, missing transaction identity and anonymous HTTP dispatch. Direct base-table relationship/owner attacks, detached history, export scope/field approval/recent authentication/rate limits/no-store, rollback and cancellation checks passed. A pool of one proved safe reuse of the same physical connection; a pool of two proved overlapping independent focus starts and reward claims with the same request ID. All 30 authentication regression checks passed. Complete schema 1–11 migration and idempotent rerun passed on a second empty database; a third database with a synthetic unowned row was refused without changing or assigning it. No existing PostgreSQL service, Personal data or production database was accessed. Real provider/browser and deployment verification remain D3 work.

## Owned data

All 17 application tables have non-null immutable `owner_id`, an owner foreign key to `tk_auth.users`, ownership indexes, and forced RLS:

`commitments`, `dependencies`, `waiting_items`, `friction_obstacles`, `whatif_comparisons`, `schedule_events`, `schedule_event_exceptions`, `focus_sessions`, `focus_session_segments`, `commitment_completion_events`, `commitment_study_events`, `reward_milestones`, `reward_choices`, `reward_claims`, `academic_semesters`, `academic_courses`, `academic_milestones`.

An eighteenth protected internal table, `commitment_owners`, retains the owner of a task identifier after deletion. Completion/study history and reward source references must match that registry. Detached focus/reward/history records retain their own owner; nullable live references do not control authorization.

All original application foreign keys are rebuilt with the owner's ID on both sides. SET NULL actions clear only the original nullable fields, never the owner. Business unique constraints/indexes are scoped to owner, including the active focus limit and claim request IDs. Primary resource IDs and generated history sequence IDs remain globally unique identifiers; they are not authorization capabilities. Schema metadata is global and read-only to runtime. Authentication users, sessions, login attempts and export quotas are server-only infrastructure, accessed by the authentication boundary, not public application APIs; they do not use the application RLS context.

## Two authorization boundaries

Base tables move to `tk_data`. Automatically updatable `public` security-barrier, security-invoker views retain the original columns and SQL contracts, apply `owner_id=tk_auth.current_user_id()`, and use CASCADED CHECK OPTION. Owner fields are absent from these views. These explicit SQL predicates/checks are the first boundary, including joins, aggregates, analytics and history. The two existing upserts target base tables with an explicit server-side owner expression and scoped conflicts, because PostgreSQL cannot perform their ON CONFLICT clauses through views.

The second boundary is ENABLE + FORCE ROW LEVEL SECURITY on every owned base table. Policies apply the same tenant match to USING and WITH CHECK. A missing setting resolves to NULL and returns no rows; inserts fail. No SECURITY DEFINER function bypasses application policies.

The dispatcher obtains `UserContext` exclusively from a validated session. It installs identity with transaction-local `set_config`, passes that context through the common registered-message execution boundary, verifies identity/context agreement, and rejects ownership fields in request JSON. Existing message plans receive the scoped connection, retaining internal composition and wire contracts. Runtime transactions clear both tenant identity and export permission at entry, set a controlled search path and row_security=on, and install the current user. Resource finalization rolls back on errors/cancellation before closing the pooled connection. Rescue application transactions start SERIALIZABLE before setting identity; other user transactions use REPEATABLE READ.

Runtime must be a separate LOGIN role with NOSUPERUSER, NOBYPASSRLS, NOCREATEDB, NOCREATEROLE and no table-owner membership. It must not own protected tables or have CREATE on application schemas. Startup verifies these requirements and schema/RLS flags. The migrator owns DDL; do not run the application with migration credentials. Direct SQL remains a trusted server privilege: clients never receive database credentials or a way to set tenant context.

## Explicit migration

Provision a new empty public-product database and a separate runtime role. Use the D1 auth bootstrap first under migration credentials. Then set `DATABASE_PURPOSE=new-public-product`, an explicit `threadkeeper_public_*` DB_NAME, OIDC configuration, `APPLICATION_SCHEMA_ACTION=upgrade`, and `APP_RUNTIME_ROLE` to the restricted role. Run `services.system.ApplyApplicationMigrations`. It initializes existing schema versions 1–10 and then 11 in one explicit transaction, refusing any unowned application rows. Re-running schema 11 verifies it and reapplies grants; normal application startup never migrates. Switch DB_USER/DB_PASSWORD to runtime credentials before starting Main. No production migration has been performed.

The isolated test harness targets only `127.0.0.1:55439/threadkeeper_public_d2_test` and requires `D2_DISPOSABLE_TEST=pg-d2-20261119`. It uses the separately initialized cluster under `backend/.verification`, never the default PostgreSQL service. Run `sbt -J-Xss8m "Test/runMain services.system.ownership.D2IsolationCheck"` with those dedicated runtime settings. Run once with DB_MAX_POOL_SIZE=1 to force connection reuse, and with 2 to exercise overlapping independent connections. The test includes every registered operation and fails if its fixture is missing. All data is synthetic.

For a new clone, create a separate test cluster using the installed PostgreSQL `initdb`, with database superuser `tk_d2_admin`, trust authentication **only for this local disposable test cluster**, and `pg_ctl` options `-h 127.0.0.1 -p 55439`. Refuse an occupied port or an existing unrecognized cluster directory. Create empty databases `threadkeeper_public_d2_test`, `threadkeeper_public_d2_migrationcheck` and `threadkeeper_public_d2_legacycheck`. Set DB_HOST=127.0.0.1, DB_PORT=55439, DB_NAME=threadkeeper_public_d2_test, DB_USER=tk_d2_runtime, DB_PASSWORD=synthetic-test-only and the disposable marker above. The harness provisions the synthetic restricted runtime role. Run `D2BootstrapCheck` first, `D2MigrationCheck` once on its empty databases, and `D2IsolationCheck`. Run the authentication check separately without credentials. Stop only this dedicated cluster after verification; no test requires or accepts the default PostgreSQL port.

## Export

The central dispatcher requires verified provider authentication within five minutes and an atomic PostgreSQL per-user quota of one export per 60 seconds. OIDC login requests `prompt=login` and `max_age=0`; the signed ID token must contain a recent, non-future `auth_time`, which is stored separately from session creation time. Pre-D2 sessions receive an epoch default and cannot export until a new login. A transaction-local export permit prevents direct registered-message execution from bypassing that boundary. Exports run read-only against owner-filtered views with a frozen explicit field approval list. Auth data, owner IDs and internal creation-request metadata are excluded; bigint evidence IDs remain strings. Responses and errors are no-store. MFA/stronger step-up policy remains a D3 decision.


Current hardening requires schema 12; see INSTALLATION.md and DEPLOYMENT.md. Existing database imports are outside this release.
