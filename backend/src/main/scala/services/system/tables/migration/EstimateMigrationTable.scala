package services.system.tables.migration

import cats.effect.{IO, Resource}
import java.sql.Connection

object EstimateMigrationTable:
  private val upgradeSql = """
    alter table commitments add column if not exists estimated_minutes integer
      check (estimated_minutes between 1 and 10080);
    insert into schema_migrations(version) values (2) on conflict do nothing;
  """
  def upgrade(connection: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.createStatement())).use(s =>
      IO.blocking(s.execute(upgradeSql))).void
