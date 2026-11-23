package services.commitments.tables.waitingitem

import cats.effect.{IO, Resource}
import cats.syntax.all.*

import java.sql.Connection

object WaitingItemTableInitializer:

  private val initTableSql: String =
    """
      |create table if not exists waiting_items (
      |  id uuid primary key,
      |  commitment_id uuid not null references commitments(id) on delete cascade,
      |  person_or_organization varchar(160) not null,
      |  expected_description text not null,
      |  request_date date not null,
      |  follow_up_date date not null,
      |  last_follow_up_date date,
      |  status varchar(20) not null default 'pending' check (status in ('pending', 'received')),
      |  created_at timestamptz not null,
      |  updated_at timestamptz not null
      |);
      |
      |create index if not exists waiting_items_commitment_idx on waiting_items(commitment_id);
      |create index if not exists waiting_items_status_idx on waiting_items(status);
      |""".stripMargin

  def initialize(connection: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.createStatement())).use { statement =>
      IO.blocking(statement.execute(initTableSql)).void
    }
