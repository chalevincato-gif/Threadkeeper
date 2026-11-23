package services.rewards
import cats.effect.{Deferred, IO, IOApp, Resource}
import cats.syntax.all.*
import services.commitments.api.{CompleteCommitmentAPIMessage, DeleteCommitmentAPIMessage}
import services.commitments.tables.commitment.CommitmentTable
import services.rewards.api.*
import services.rewards.objects.*
import services.rewards.tables.rewardclaim.RewardClaimTable
import services.system.{DatabaseSession, HttpError}
import services.system.api.ExportPersonalDataAPIMessage
import java.sql.Connection
import java.util.UUID
import scala.concurrent.duration.*

object RewardClaimsConcurrencyCheck extends IOApp.Simple:
  private val pidSql = "select pg_backend_pid()"
  private def pid(connection: Connection): IO[Int] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(pidSql))).use(statement =>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use(rows => IO.blocking { rows.next(); rows.getInt(1) }))
  private val cleanupSql = """delete from reward_claims where milestone_id = ?;
    delete from reward_choices where milestone_id = ?; delete from reward_milestones where id = ?;
    delete from commitment_completion_events where source_commitment_id = ?;"""
  private def scenario(sameRequest: Boolean): IO[Unit] =
    Resource.make(DatabaseSession.withTransactionConnection { connection =>
      for
        task <- RewardTestSupport.createTask(connection, "ISOLATED concurrent claims")
        id <- IO(UUID.randomUUID()).map(RewardMilestoneId.apply)
        created <- CreateTaskRewardAPIMessage(id, task.id, List(RewardChoiceInput("Movie"), RewardChoiceInput("Meal"))).plan(connection)
        _ <- CompleteCommitmentAPIMessage(task.id).plan(connection)
        _ <- ReconcileTaskRewardsAPIMessage(List(id)).plan(connection)
      yield (task, created.reward)
    }) { case (task, reward) => DatabaseSession.withTransactionConnection { connection =>
      Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(cleanupSql))).use(statement => IO.blocking {
        statement.setObject(1, reward.milestoneId.value); statement.setObject(2, reward.milestoneId.value)
        statement.setObject(3, reward.milestoneId.value); statement.setObject(4, task.id.value)
        statement.execute()
      }.void) *> CommitmentTable.delete(connection, task.id).void
    }}.use { case (task, reward) =>
      for
        gate <- Deferred[IO, Unit]
        readyA <- Deferred[IO, Int]
        readyB <- Deferred[IO, Int]
        keyA <- IO(UUID.randomUUID()).map(RewardClaimRequestId.apply)
        keyB <- if sameRequest then IO.pure(keyA) else IO(UUID.randomUUID()).map(RewardClaimRequestId.apply)
        a = ClaimTaskRewardAPIMessage(reward.milestoneId, reward.choices.head.choiceId, keyA)
        b = ClaimTaskRewardAPIMessage(reward.milestoneId, if sameRequest then reward.choices.head.choiceId else reward.choices.last.choiceId, keyB)
        operation = (message: ClaimTaskRewardAPIMessage, ready: Deferred[IO, Int]) =>
          DatabaseSession.withTransactionConnection { connection =>
            for
              backend <- pid(connection)
              _ <- ready.complete(backend)
              _ <- gate.get
              response <- message.plan(connection)
            yield response
          }.attempt
        _ <- Resource.make(operation(a, readyA).start)(_.cancel).use { first =>
          Resource.make(operation(b, readyB).start)(_.cancel).use { second =>
            (for
              pids <- (readyA.get, readyB.get).tupled
              _ <- RewardTestSupport.check(pids._1 != pids._2, "claims use independent database connections")
              _ <- gate.complete(())
              results <- (first.joinWithNever, second.joinWithNever).tupled
              successes = List(results._1, results._2).flatMap(_.toOption)
              _ <- RewardTestSupport.check(if sameRequest then successes.size == 2 && successes.head == successes.last
                else successes.size == 1 && List(results._1, results._2).exists(_.left.exists(_.isInstanceOf[HttpError.Conflict])),
                s"simultaneous claims are safe, sameRequest=$sameRequest")
            yield ()).guarantee(gate.complete(()).void)
          }
        }.timeout(20.seconds)
        _ <- DatabaseSession.withTransactionConnection { connection =>
          for
            claim <- RewardClaimTable.findByMilestone(connection, reward.milestoneId)
            _ <- DeleteCommitmentAPIMessage(task.id).plan(connection)
            retained <- GetTaskRewardAPIMessage(task.id).plan(connection)
            _ <- RewardTestSupport.check(claim.nonEmpty && retained.reward.exists(r => r.progress == RewardProgress.Claimed && r.sourceDeleted),
              "winning claim survives committed source deletion")
          yield ()
        }
        _ <- DatabaseSession.withTransactionConnection { connection => ExportPersonalDataAPIMessage().plan(connection).flatMap(data =>
          RewardTestSupport.check(data.hcursor.downField("rewardClaims").focus.flatMap(_.asArray).exists(_.exists(row =>
            row.hcursor.get[String]("milestone_id").contains(reward.milestoneId.value.toString))), "export retains actual orphaned claim history")) }
      yield ()
    }
  def run: IO[Unit] = RewardTestSupport.isolated(scenario(sameRequest = false) *> scenario(sameRequest = true))
