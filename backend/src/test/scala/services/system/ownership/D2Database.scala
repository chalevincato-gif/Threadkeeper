package services.system.ownership

import cats.effect.{IO,Resource,IOApp}
import java.sql.{Connection,DriverManager,ResultSet}
import services.system.{ApplyApplicationMigrations,DatabaseSession}
import services.system.auth.AuthSchema

object D2Database:
  // Intentionally fixed: this harness cannot target Personal or the default PostgreSQL port.
  val url="jdbc:postgresql://127.0.0.1:55439/threadkeeper_public_d2_test"
  val runtimeRole="tk_d2_runtime"
  def admin: Resource[IO,Connection] = adminFor("threadkeeper_public_d2_test")
  def adminFor(database: String): Resource[IO,Connection] = Resource.fromAutoCloseable(IO.blocking {
    require(sys.env.get("D2_DISPOSABLE_TEST").contains("pg-d2-20261119"),"Explicit disposable-cluster marker required")
    Class.forName("org.postgresql.Driver")
    require(Set("threadkeeper_public_d2_test","threadkeeper_public_d2_migrationcheck","threadkeeper_public_d2_legacycheck")(database))
    DriverManager.getConnection("jdbc:postgresql://127.0.0.1:55439/"+database,"tk_d2_admin","")
  })
  def exec(c: Connection,sql: String): IO[Unit] = Resource.fromAutoCloseable(IO.blocking(c.createStatement())).use(s => IO.blocking(s.execute(sql))).void
  def rows[A](c: Connection,sql: String)(read: ResultSet=>A): IO[List[A]] =
    Resource.fromAutoCloseable(IO.blocking(c.createStatement())).use(s => Resource.fromAutoCloseable(IO.blocking(s.executeQuery(sql))).use { r =>
      def loop: IO[List[A]] = IO.blocking(r.next()).flatMap(ok => if !ok then IO.pure(Nil) else IO.blocking(read(r)).flatMap(v => loop.map(v::_)))
      loop
    })
  def bootstrap: IO[Unit] = admin.use { c =>
    IO.blocking(c.setAutoCommit(false)) *>
      (for
        auth <- rows(c,"select to_regclass('tk_auth.users') is not null")(_.getBoolean(1))
        _ <- if auth.head then AuthSchema.verify(c) else AuthSchema.migrate(c)
        _ <- ApplyApplicationMigrations.upgrade(c)
        _ <- exec(c,"""do $$begin if not exists(select 1 from pg_roles where rolname='tk_d2_runtime') then
          create role tk_d2_runtime login nosuperuser nobypassrls nocreatedb nocreaterole noinherit;end if;end$$""")
        _ <- OwnershipSchema.grantRuntime(c,runtimeRole)
        _ <- services.system.production.HardeningSchema.migrate(c,runtimeRole)
        _ <- IO.blocking(c.commit())
      yield ()).onError(_ => IO.blocking(c.rollback()))
  }

object D2BootstrapCheck extends IOApp.Simple:
  def run: IO[Unit] = D2Database.bootstrap *> DatabaseSession.initialize.use { _ =>
    DatabaseSession.withTransactionConnection(OwnershipSchema.verifyRuntime) *> IO.println("PASS: schema 11 installed and restricted runtime verified on the disposable cluster")
  }
