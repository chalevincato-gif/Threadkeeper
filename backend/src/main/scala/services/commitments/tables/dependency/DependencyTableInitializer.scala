package services.commitments.tables.dependency

import cats.effect.{IO, Resource}
import cats.syntax.all.*

import java.sql.Connection

object DependencyTableInitializer:

  private val initTableSql: String =
    """
      |create table if not exists dependencies (
      |  commitment_id uuid not null references commitments(id) on delete cascade,
      |  blocking_commitment_id uuid not null references commitments(id) on delete cascade,
      |  created_at timestamptz not null,
      |  primary key (commitment_id, blocking_commitment_id),
      |  check (commitment_id <> blocking_commitment_id)
      |);
      |
      |create index if not exists dependencies_blocker_idx on dependencies(blocking_commitment_id);
      |""".stripMargin

  def initialize(connection: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.createStatement())).use { statement =>
      IO.blocking(statement.execute(initTableSql)).void
    }
