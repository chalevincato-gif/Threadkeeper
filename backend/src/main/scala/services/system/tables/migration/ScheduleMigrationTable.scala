package services.system.tables.migration
import cats.effect.{IO, Resource}
import java.sql.Connection
object ScheduleMigrationTable:
  private val prepareSql = "create table if not exists schema_migrations (version integer primary key, applied_at timestamptz not null default now()); lock table schema_migrations in exclusive mode"
  def prepare(c: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(c.createStatement())).use(s => IO.blocking(s.execute(prepareSql))).void
  private val existsSql = "select version from schema_migrations where version=1"
  def applied(c: Connection): IO[Boolean] =
    Resource.fromAutoCloseable(IO.blocking(c.prepareStatement(existsSql))).use(s =>
      Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use(r => IO.blocking(r.next())))
  private val recordSql = "insert into schema_migrations(version) values (1)"
  def record(c: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(c.prepareStatement(recordSql))).use(s => IO.blocking(s.executeUpdate())).void
