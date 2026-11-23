package services.rewards.tables.rewardmilestone

import cats.effect.{IO, Resource}
import java.sql.Connection

object RewardMilestoneTableInitializer:
  private val initializeSql = """
    create table reward_milestones (
      id uuid primary key,
      commitment_id uuid references commitments(id) on delete set null,
      source_commitment_id uuid not null unique,
      task_title_snapshot varchar(200) not null,
      baseline_completion_event_id bigint not null check (baseline_completion_event_id >= 0),
      completion_event_id bigint,
      achieved_at timestamptz,
      archived_at timestamptz,
      created_at timestamptz not null,
      version integer not null default 1 check (version > 0),
      creation_request jsonb not null check (jsonb_typeof(creation_request) = 'object'),
      check (commitment_id is null or commitment_id = source_commitment_id),
      check ((completion_event_id is null) = (achieved_at is null)),
      check (completion_event_id is null or completion_event_id > baseline_completion_event_id),
      foreign key (completion_event_id, source_commitment_id)
        references commitment_completion_events(id, source_commitment_id) on delete restrict,
      unique (id, completion_event_id)
    );
    create index reward_milestone_live_source_idx on reward_milestones(commitment_id);
  """

  def initialize(connection: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.createStatement())).use(statement =>
      IO.blocking(statement.execute(initializeSql)).void)
