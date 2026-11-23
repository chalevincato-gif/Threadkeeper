package services.rewards.tables.rewardclaim
import cats.effect.{IO, Resource}
import java.sql.Connection
object RewardClaimTableInitializer:
  private val initializeSql = """
    create table reward_claims (
      milestone_id uuid primary key,
      choice_id uuid not null,
      completion_event_id bigint not null,
      request_id uuid not null unique,
      claimed_at timestamptz not null,
      foreign key (choice_id, milestone_id) references reward_choices(id, milestone_id) on delete restrict,
      foreign key (milestone_id, completion_event_id) references reward_milestones(id, completion_event_id) on delete restrict
    );
  """
  def initialize(connection: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.createStatement())).use(statement =>
      IO.blocking(statement.execute(initializeSql)).void)
