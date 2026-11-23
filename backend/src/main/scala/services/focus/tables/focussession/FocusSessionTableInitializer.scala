package services.focus.tables.focussession

import cats.effect.{IO, Resource}
import java.sql.Connection

object FocusSessionTableInitializer:
  private val initializeSql = """
    create table if not exists focus_sessions (
      id uuid primary key,
      commitment_id uuid references commitments(id) on delete set null,
      commitment_title_snapshot text not null,
      status text not null check (status in ('running','paused','completed')),
      started_at timestamptz not null,
      ended_at timestamptz,
      created_at timestamptz not null,
      updated_at timestamptz not null,
      check ((status = 'completed') = (ended_at is not null)),
      check (ended_at is null or ended_at >= started_at)
    );
    create unique index if not exists focus_one_running on focus_sessions ((true)) where status = 'running';
    create index if not exists focus_commitment_idx on focus_sessions(commitment_id);
  """
  def initialize(connection: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.createStatement())).use(s =>
      IO.blocking(s.execute(initializeSql))).void
