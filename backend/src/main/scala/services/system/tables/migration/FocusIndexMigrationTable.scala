package services.system.tables.migration
import cats.effect.{IO,Resource}
import java.sql.Connection
object FocusIndexMigrationTable:
  private val recordSql="insert into schema_migrations(version) values(4) on conflict do nothing"
  def record(connection: Connection): IO[Unit] = Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(recordSql))).use(s => IO.blocking(s.executeUpdate())).void
