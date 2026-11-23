package services.insights.tables.frictionobstacle

import cats.effect.{IO, Resource}
import cats.syntax.all.*

import java.sql.Connection

object FrictionObstacleTableInitializer:

  private val initTableSql: String =
    """
      |create table if not exists friction_obstacles (
      |  id uuid primary key,
      |  commitment_id uuid references commitments(id) on delete cascade,
      |  category varchar(20) not null check (category in ('time', 'energy', 'knowledge', 'people', 'motivation', 'environment')),
      |  description text not null,
      |  impact varchar(10) not null check (impact in ('low', 'medium', 'high')),
      |  resolved boolean not null default false,
      |  created_at timestamptz not null
      |);
      |
      |create index if not exists friction_obstacles_commitment_idx on friction_obstacles(commitment_id);
      |create index if not exists friction_obstacles_resolved_idx on friction_obstacles(resolved);
      |""".stripMargin

  def initialize(connection: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.createStatement())).use { statement =>
      IO.blocking(statement.execute(initTableSql)).void
    }
