package services.commitments.tables.commitment

import cats.effect.{IO, Resource}
import cats.syntax.all.*

import java.sql.Connection

object CommitmentTableInitializer:

  private val initTableSql: String =
    """
      |create table if not exists commitments (
      |  id uuid primary key,
      |  title varchar(200) not null,
      |  description text not null default '',
      |  area varchar(80) not null default '',
      |  status varchar(20) not null default 'active' check (status in ('active', 'waiting', 'blocked', 'completed', 'cancelled')),
      |  priority varchar(10) not null default 'medium' check (priority in ('low', 'medium', 'high')),
      |  deadline date,
      |  consequence_of_delay text not null default '',
      |  next_action text not null default '',
      |  next_action_date date,
      |  estimated_minutes integer check (estimated_minutes between 1 and 10080),
      |  plan_b text not null default '',
      |  created_at timestamptz not null,
      |  updated_at timestamptz not null
      |);
      |
      |create index if not exists commitments_status_idx on commitments(status);
      |create index if not exists commitments_deadline_idx on commitments(deadline);
      |
      |alter table commitments add column if not exists plan_b text not null default '';
      |""".stripMargin

  def initialize(connection: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.createStatement())).use { statement =>
      IO.blocking(statement.execute(initTableSql)).void
    }
