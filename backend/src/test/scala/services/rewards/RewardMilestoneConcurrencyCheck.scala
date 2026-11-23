package services.rewards

import cats.effect.{Deferred, IO, IOApp, Resource}
import io.circe.Json
import io.circe.syntax.*
import org.http4s.{Method, Request, Uri}
import org.http4s.circe.CirceEntityCodec.*
import services.commitments.api.CompleteCommitmentAPIMessage
import services.commitments.objects.CommitmentRecord
import services.commitments.tables.commitment.CommitmentTable
import services.rewards.api.{CreateTaskRewardAPIMessage, GetTaskRewardAPIMessage, ReconcileTaskRewardsAPIMessage}
import services.rewards.objects.{RewardChoiceInput, RewardMilestoneId, RewardProgress}
import services.system.{DatabaseSession, HttpError}
import services.system.routes.ApiRouter
import java.sql.Connection
import java.util.UUID
import scala.concurrent.duration.*

/** Committed, exact-ID fixtures on the guarded test target; independent pooled connections. */
object RewardMilestoneConcurrencyCheck extends IOApp.Simple:
  private def call(name: String, payload: Json): IO[(Int, Json)] =
    ApiRouter.httpApp.run(Request[IO](Method.POST, Uri.unsafeFromString(s"/api/$name")).withEntity(payload))
      .flatMap(response => response.as[Json].map(body => (response.status.code, body)))

  private def fixture: Resource[IO, (CommitmentRecord, RewardMilestoneId)] =
    Resource.make(
      for
        task <- DatabaseSession.withTransactionConnection(c => RewardTestSupport.createTask(c, "ISOLATED reward locking race"))
        id <- IO(UUID.randomUUID()).map(RewardMilestoneId.apply)
      yield (task, id)
    ) { case (task, id) => cleanup(task, id) }

  private def httpContract: IO[Unit] = fixture.use { case (task, id) =>
    val choices = List(RewardChoiceInput("Movie"))
    for
      created <- call("createtaskrewardapi", Json.obj("milestoneId" -> id.asJson, "commitmentId" -> task.id.asJson, "choices" -> choices.asJson))
      _ <- RewardTestSupport.check(created._1 == 200 && created._2.hcursor.downField("reward").get[String]("progress").contains("awaiting_completion"),
        "HTTP create dispatch commits a real milestone")
      edited <- call("edittaskrewardapi", Json.obj("milestoneId" -> id.asJson, "expectedVersion" -> Json.fromInt(1),
        "choices" -> List(RewardChoiceInput("Walk")).asJson))
      listed <- call("listpersonalrewardsapi", Json.obj())
      read <- call("gettaskrewardapi", Json.obj("commitmentId" -> task.id.asJson))
      _ <- RewardTestSupport.check(edited._1 == 200 && listed._1 == 200 && read._1 == 200 &&
        read._2.hcursor.downField("reward").get[Int]("version").contains(2), "HTTP edit/list/get routes preserve typed state")
      completed <- call("completecommitmentapi", Json.obj("id" -> task.id.asJson))
      _ <- RewardTestSupport.check(completed._1 == 200 && completed._2.hcursor.get[String]("status").contains("completed") &&
        completed._2.hcursor.get[String]("id").contains(task.id.value.toString), "existing HTTP completion response contract unchanged")
      reconciled <- call("reconciletaskrewardsapi", Json.obj("milestoneIds" -> List(id).asJson))
      _ <- RewardTestSupport.check(reconciled._1 == 200 && reconciled._2.hcursor.downField("rewards").downArray.get[String]("progress").contains("unlocked"),
        "HTTP reconcile uses committed completion evidence")
      stale <- call("edittaskrewardapi", Json.obj("milestoneId" -> id.asJson, "expectedVersion" -> Json.fromInt(2), "choices" -> choices.asJson))
      invalid <- call("createtaskrewardapi", Json.obj("milestoneId" -> id.asJson, "commitmentId" -> task.id.asJson, "choices" -> Json.arr()))
      archived <- call("archivetaskrewardapi", Json.obj("milestoneId" -> id.asJson, "expectedVersion" -> Json.fromInt(3)))
      _ <- RewardTestSupport.check(stale._1 == 409 && stale._2.hcursor.get[String]("code").contains("CONFLICT") &&
        invalid._1 == 400 && invalid._2.hcursor.get[String]("code").contains("VALIDATION_ERROR") && archived._1 == 200,
        "HTTP conflict/validation mapping and archive route")
      missing <- IO(UUID.randomUUID()).map(RewardMilestoneId.apply)
      notFound <- call("reconciletaskrewardsapi", Json.obj("milestoneIds" -> List(missing).asJson))
      noClaim <- call("claimtaskrewardapi", Json.obj())
      _ <- RewardTestSupport.check(notFound._1 == 404 && noClaim._1 == 400, "HTTP missing records report 404; claim API rejects malformed payload")
    yield ()
  }
  private val backendPidSql = "select pg_backend_pid()"
  private def backendPid(connection: Connection): IO[Int] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(backendPidSql))).use(statement =>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use(rows => IO.blocking { rows.next(); rows.getInt(1) }))

  private val timeoutSql = "set local lock_timeout = '5s'"
  private def setTimeout(connection: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.createStatement())).use(statement => IO.blocking(statement.execute(timeoutSql)).void)

  private val blockedSql = "select ? = any(pg_blocking_pids(?))"
  private def waitUntilBlocked(blocker: Int, waiting: Int): IO[Unit] =
    def observe: IO[Unit] = DatabaseSession.withTransactionConnection { connection =>
      Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(blockedSql))).use { statement =>
        IO.blocking { statement.setInt(1, blocker); statement.setInt(2, waiting) } *>
          Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use(rows => IO.blocking { rows.next(); rows.getBoolean(1) })
      }
    }.flatMap(blocked => if blocked then IO.unit else IO.sleep(10.millis) *> observe)
    observe.timeout(4.seconds)

  // Only exact UUIDs created by this test are removed, never prefix/global cleanup.
  private val cleanupSql = """
    delete from reward_choices where milestone_id = ?;
    delete from reward_milestones where id = ?;
    delete from commitment_completion_events where source_commitment_id = ?;
  """
  private def cleanup(task: CommitmentRecord, id: RewardMilestoneId): IO[Unit] =
    DatabaseSession.withTransactionConnection { connection =>
      Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(cleanupSql))).use { statement =>
        IO.blocking {
          statement.setObject(1, id.value)
          statement.setObject(2, id.value)
          statement.setObject(3, task.id.value)
          statement.execute()
        }.void
      } *> CommitmentTable.delete(connection, task.id).void
    }

  private def scenario(completionFirst: Boolean): IO[Unit] =
    fixture.use { case (task, id) =>
      for
        firstReady <- Deferred[IO, Int]
        secondReady <- Deferred[IO, Int]
        release <- Deferred[IO, Unit]
        create = CreateTaskRewardAPIMessage(id, task.id, List(RewardChoiceInput("Free evening")))
        firstOperation = DatabaseSession.withTransactionConnection { connection =>
          for
            _ <- setTimeout(connection)
            _ <- CommitmentTable.findByIdForUpdate(connection, task.id)
            _ <- if completionFirst then CompleteCommitmentAPIMessage(task.id).plan(connection).void else IO.unit
            pid <- backendPid(connection)
            _ <- firstReady.complete(pid)
            _ <- release.get
            _ <- if completionFirst then IO.unit else create.plan(connection).void
          yield ()
        }
        secondOperation = DatabaseSession.withTransactionConnection { connection =>
          for
            _ <- setTimeout(connection)
            pid <- backendPid(connection)
            _ <- secondReady.complete(pid)
            _ <- if completionFirst then create.plan(connection).void else CompleteCommitmentAPIMessage(task.id).plan(connection).void
          yield ()
        }.attempt
        _ <- Resource.make(firstOperation.start)(_.cancel).use { first =>
          (for
            blocker <- firstReady.get
            _ <- Resource.make(secondOperation.start)(_.cancel).use { second =>
              (for
                waiting <- secondReady.get
                _ <- RewardTestSupport.check(blocker != waiting, s"independent connections completionFirst=$completionFirst")
                _ <- waitUntilBlocked(blocker, waiting)
                _ <- RewardTestSupport.check(true, "PostgreSQL confirms second operation is blocked by the task row lock")
                _ <- release.complete(())
                _ <- first.joinWithNever
                result <- second.joinWithNever
                _ <- RewardTestSupport.check(
                  if completionFirst then result.left.exists(_.isInstanceOf[HttpError.Conflict]) else result.isRight,
                  s"ordered activation/completion result completionFirst=$completionFirst")
              yield ()).guarantee(release.complete(()).void)
            }
          yield ()).guarantee(release.complete(()).void)
        }.timeout(20.seconds)
        _ <- DatabaseSession.withTransactionConnection { connection =>
          if completionFirst then GetTaskRewardAPIMessage(task.id).plan(connection).flatMap(response =>
            RewardTestSupport.check(response.reward.isEmpty, "completion-first activation is rejected without partial reward records"))
          else ReconcileTaskRewardsAPIMessage(List(id)).plan(connection).flatMap(response =>
            RewardTestSupport.check(response.rewards.head.progress == RewardProgress.Unlocked,
              "activation-first completion creates eligible evidence and unlocks"))
        }
      yield ()
    }

  def run: IO[Unit] = RewardTestSupport.isolated {
    for
      before <- DatabaseSession.withTransactionConnection(RewardTestSupport.snapshot)
      _ <- httpContract
      _ <- scenario(completionFirst = false)
      _ <- scenario(completionFirst = true)
      after <- DatabaseSession.withTransactionConnection(RewardTestSupport.snapshot)
      _ <- RewardTestSupport.check(before == after, "independent-connection test fixtures cleaned without changing existing rewards")
    yield ()
  }
