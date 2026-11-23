package services.commitments.tables.commitmentcompletion

import cats.effect.{IO, Resource}

import java.sql.Connection

/** Installed once by the versioned migration, never by normal application startup. */
object CommitmentCompletionTableInitializer:
  private val initializeSql: String =
    """
      |create table commitment_completion_events (
      |  id bigint generated always as identity primary key check (id > 0),
      |  commitment_id uuid references commitments(id) on delete set null,
      |  source_commitment_id uuid not null,
      |  commitment_title_snapshot varchar(200) not null,
      |  completed_at timestamptz not null,
      |  check (commitment_id is null or commitment_id = source_commitment_id),
      |  unique (id, source_commitment_id)
      |);
      |create index commitment_completion_source_idx
      |  on commitment_completion_events(source_commitment_id, id);
      |create index commitment_completion_live_source_idx
      |  on commitment_completion_events(commitment_id);
      |
      |create function record_commitment_completion() returns trigger language plpgsql as $$
      |begin
      |  insert into commitment_completion_events
      |    (commitment_id, source_commitment_id, commitment_title_snapshot, completed_at)
      |  values (NEW.id, NEW.id, NEW.title, clock_timestamp());
      |  return NEW;
      |end;
      |$$;
      |create trigger commitment_completion_transition
      |  after update of status on commitments
      |  for each row
      |  when (OLD.status is distinct from 'completed' and NEW.status = 'completed')
      |  execute function record_commitment_completion();
      |""".stripMargin

  def initialize(connection: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.createStatement())).use { statement =>
      IO.blocking(statement.execute(initializeSql)).void
    }
