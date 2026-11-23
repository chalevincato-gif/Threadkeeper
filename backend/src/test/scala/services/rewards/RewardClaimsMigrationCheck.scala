package services.rewards
import cats.effect.{IO, IOApp, Resource}
import services.system.DatabaseSession
import services.system.tables.migration.{RewardClaimsMigrationTable, RewardMilestonesMigrationTable, ScheduleMigrationTable}
import java.sql.Connection
object RewardClaimsMigrationCheck extends IOApp.Simple:
  private val absentSql = "select to_regclass('public.reward_claims') is null"
  private def absent(connection: Connection): IO[Boolean] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(absentSql))).use(statement =>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use(rows => IO.blocking { rows.next(); rows.getBoolean(1) }))
  def run: IO[Unit] = RewardTestSupport.isolated {
    RewardTestSupport.rollbackCheck { connection =>
      for
        old <- RewardMilestonesMigrationTable.applied(connection)
        done <- RewardClaimsMigrationTable.applied(connection)
        missing <- absent(connection)
        _ <- IO.raiseUnless(old && !done && missing)(new IllegalStateException("Requires isolated version 7 before upgrade"))
        _ <- ScheduleMigrationTable.prepare(connection)
        _ <- RewardClaimsMigrationTable.upgrade(connection)
        _ <- RewardClaimsMigrationTable.upgrade(connection)
        installed <- RewardClaimsMigrationTable.applied(connection)
        _ <- RewardTestSupport.check(installed, "migration 8 installation and rerun")
      yield ()
    } *> DatabaseSession.withTransactionConnection { connection =>
      for
        done <- RewardClaimsMigrationTable.applied(connection)
        missing <- absent(connection)
        old <- RewardMilestonesMigrationTable.applied(connection)
        _ <- RewardTestSupport.check(!done && missing && old, "migration rollback removes only new table/ledger, preserves version 7")
      yield ()
    }
  }
