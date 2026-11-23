package services.commitments.tables.commitmentstudyevent
import cats.effect.{IO,Resource}
import java.sql.Connection
object CommitmentStudyEventTableInitializer:
  private val initializeSql = """
    create table commitment_study_events(
      id bigint generated always as identity primary key,
      commitment_id uuid references commitments(id) on delete set null,
      source_commitment_id uuid not null,
      before_data jsonb not null,
      after_data jsonb not null,
      recorded_at timestamptz not null default clock_timestamp(),
      check(commitment_id is null or commitment_id=source_commitment_id)
    );
    create index commitment_study_events_source_idx on commitment_study_events(source_commitment_id,recorded_at,id);
    create function record_commitment_study_change() returns trigger language plpgsql as $$
    begin
      insert into commitment_study_events(commitment_id,source_commitment_id,before_data,after_data)
      values(NEW.id,NEW.id,
        jsonb_build_object('title',OLD.title,'area',OLD.area,'status',OLD.status,'estimatedMinutes',OLD.estimated_minutes,'deadline',OLD.deadline,'nextActionDate',OLD.next_action_date),
        jsonb_build_object('title',NEW.title,'area',NEW.area,'status',NEW.status,'estimatedMinutes',NEW.estimated_minutes,'deadline',NEW.deadline,'nextActionDate',NEW.next_action_date));
      return NEW;
    end;
    $$;
    create trigger commitment_study_change after update on commitments for each row
    when (OLD.next_action_date is distinct from NEW.next_action_date or OLD.deadline is distinct from NEW.deadline
      or OLD.estimated_minutes is distinct from NEW.estimated_minutes or OLD.status is distinct from NEW.status)
    execute function record_commitment_study_change();
  """
  def initialize(connection: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.createStatement())).use(s=>IO.blocking(s.execute(initializeSql)).void)
