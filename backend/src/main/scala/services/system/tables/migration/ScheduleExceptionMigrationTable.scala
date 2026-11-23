package services.system.tables.migration
import cats.effect.{IO,Resource}
import java.sql.Connection
object ScheduleExceptionMigrationTable:
  private val recordSql="insert into schema_migrations(version) values(5) on conflict do nothing"
  def record(c: Connection): IO[Unit] = Resource.fromAutoCloseable(IO.blocking(c.prepareStatement(recordSql))).use(s => IO.blocking(s.executeUpdate())).void
