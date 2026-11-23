package services.focus.tables.whatifcomparison

import cats.effect.{IO, Resource}
import cats.syntax.all.*

import java.sql.Connection

object WhatIfComparisonTableInitializer:

  private val initTableSql: String =
    """
      |create table if not exists whatif_comparisons (
      |  id uuid primary key,
      |  commitment_id uuid references commitments(id) on delete cascade,
      |  option_a varchar(200) not null,
      |  option_b varchar(200) not null,
      |  effort_a smallint not null check (effort_a between 1 and 5),
      |  effort_b smallint not null check (effort_b between 1 and 5),
      |  impact_a smallint not null check (impact_a between 1 and 5),
      |  impact_b smallint not null check (impact_b between 1 and 5),
      |  created_at timestamptz not null
      |);
      |
      |create index if not exists whatif_comparisons_commitment_idx on whatif_comparisons(commitment_id);
      |""".stripMargin

  def initialize(connection: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.createStatement())).use { statement =>
      IO.blocking(statement.execute(initTableSql)).void
    }
