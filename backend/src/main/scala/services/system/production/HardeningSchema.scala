package services.system.production
import cats.effect.{IO,Resource,IOApp}
import java.sql.Connection
import services.system.DatabaseSession
object HardeningSchema:
  def migrate(c: Connection,role: String): IO[Unit] =
    IO.raiseUnless(role.matches("[a-z][a-z0-9_]{2,62}"))(new IllegalArgumentException("Invalid runtime role")) *>
    Resource.fromAutoCloseable(IO.blocking(c.createStatement())).use(s => IO.blocking(s.execute(s"""
      create table if not exists tk_auth.rate_limits(bucket text primary key,window_start timestamptz not null,hits bigint not null check(hits>0));
      create index if not exists rate_limits_expiry_idx on tk_auth.rate_limits(window_start);
      grant select,insert,update,delete on tk_auth.rate_limits to $role;
      insert into public.schema_migrations(version) values(12) on conflict do nothing;
      """))).void
  def verify(c: Connection): IO[Unit]=Resource.fromAutoCloseable(IO.blocking(c.createStatement())).use(s=>
    Resource.fromAutoCloseable(IO.blocking(s.executeQuery("select version from public.schema_migrations where version=12"))).use(r=>
      IO.blocking(r.next()).flatMap(ok=>IO.raiseUnless(ok)(new IllegalStateException("Production schema 12 required")))))
object ApplyHardeningMigration extends IOApp.Simple:
  def run: IO[Unit]=services.system.auth.AuthConfig.load *>
    IO.raiseUnless(sys.env.get("APPLICATION_SCHEMA_ACTION").contains("upgrade"))(new IllegalArgumentException("Explicit upgrade required")) *>
    DatabaseSession.initialize.use(_=>DatabaseSession.withTransactionConnection(c=>
      services.system.ownership.OwnershipSchema.verifySchema(c) *> HardeningSchema.migrate(c,sys.env.getOrElse("APP_RUNTIME_ROLE",""))))
