package services.rewards

import cats.effect.{IO, IOApp, Resource}
import services.system.DatabaseSession
import services.system.tables.migration.{RewardMilestonesMigrationTable, ScheduleMigrationTable, CommitmentCompletionMigrationTable}
import services.rewards.api.CreateTaskRewardAPIMessage
import services.rewards.objects.{RewardMilestoneId, RewardChoiceInput}
import java.sql.Connection
import java.util.UUID

/** Requires the existing version-6 isolated cluster; all new DDL and fixtures roll back. */
object RewardMilestoneMigrationCheck extends IOApp.Simple:
  private val absentSql = "select to_regclass('public.reward_milestones') is null and to_regclass('public.reward_choices') is null"
  private def absent(connection: Connection): IO[Boolean] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(absentSql))).use(statement =>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use(rows => IO.blocking { rows.next(); rows.getBoolean(1) }))

  def run: IO[Unit] = RewardTestSupport.isolated {
    RewardTestSupport.rollbackCheck { connection =>
      for
        old <- CommitmentCompletionMigrationTable.applied(connection)
        applied <- RewardMilestonesMigrationTable.applied(connection)
        missing <- absent(connection)
        _ <- IO.raiseUnless(old && !applied && missing)(new IllegalStateException("Requires isolated version 6 before upgrade"))
        _ <- ScheduleMigrationTable.prepare(connection)
        _ <- RewardMilestonesMigrationTable.upgrade(connection)
        task <- RewardTestSupport.createTask(connection, "ROLLBACK reward migration")
        id <- IO(UUID.randomUUID()).map(RewardMilestoneId.apply)
        _ <- CreateTaskRewardAPIMessage(id, task.id, List(RewardChoiceInput("Movie"))).plan(connection)
        before <- RewardTestSupport.snapshot(connection)
        _ <- RewardMilestonesMigrationTable.upgrade(connection)
        after <- RewardTestSupport.snapshot(connection)
        _ <- RewardTestSupport.check(before == after, "migration 7 rerun preserves existing milestone and choices")
        recorded <- RewardMilestonesMigrationTable.applied(connection)
        _ <- RewardTestSupport.check(recorded, "migration 7 ledger recorded after owned initializers")
      yield ()
    } *> DatabaseSession.withTransactionConnection { connection =>
      for
        old <- CommitmentCompletionMigrationTable.applied(connection)
        applied <- RewardMilestonesMigrationTable.applied(connection)
        missing <- absent(connection)
        _ <- RewardTestSupport.check(old && !applied && missing,
          "migration error rolls back reward DDL and ledger; existing migration 6 retained")
      yield ()
    }
  }
