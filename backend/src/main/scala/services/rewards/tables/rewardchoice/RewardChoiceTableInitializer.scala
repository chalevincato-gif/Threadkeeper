package services.rewards.tables.rewardchoice

import cats.effect.{IO, Resource}
import java.sql.Connection

object RewardChoiceTableInitializer:
  private val initializeSql = """
    create table reward_choices (
      id uuid primary key,
      milestone_id uuid not null references reward_milestones(id) on delete restrict,
      position smallint not null check (position between 0 and 2),
      description varchar(300) not null check (length(btrim(description)) > 0),
      unique (milestone_id, position),
      unique (id, milestone_id)
    );
  """

  def initialize(connection: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.createStatement())).use(statement =>
      IO.blocking(statement.execute(initializeSql)).void)
