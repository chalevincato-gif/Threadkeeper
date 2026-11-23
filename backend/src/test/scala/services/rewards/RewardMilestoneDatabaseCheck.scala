package services.rewards

import cats.effect.{IO, IOApp}
import cats.syntax.all.*
import io.circe.Json
import io.circe.syntax.*
import services.commitments.api.*
import services.commitments.objects.CommitmentStatus
import services.commitments.tables.commitmentcompletion.CommitmentCompletionTable
import services.rewards.api.*
import services.rewards.objects.*
import services.rewards.routes.RewardsRoutes
import services.rewards.tables.rewardmilestone.RewardMilestoneTable
import services.rewards.tables.rewardchoice.RewardChoiceTable
import services.system.{DatabaseSession, HttpError}
import java.sql.{Connection, SQLException}
import java.util.UUID

object RewardMilestoneDatabaseCheck extends IOApp.Simple:
  private val options = List(RewardChoiceInput("Movie"), RewardChoiceInput("Relaxed evening"))
  private def newId: IO[RewardMilestoneId] = IO(UUID.randomUUID()).map(RewardMilestoneId.apply)
  private def bad(connection: Connection, action: IO[?], label: String): IO[Unit] =
    RewardTestSupport.reject(connection, action, label)(_.isInstanceOf[HttpError])

  private def lifecycle(connection: Connection): IO[Unit] =
    for
      task <- RewardTestSupport.createTask(connection, "ROLLBACK personal reward · 奖励")
      id <- newId
      create = CreateTaskRewardAPIMessage(id, task.id, options)
      first <- create.plan(connection).map(_.reward)
      duplicate <- create.plan(connection).map(_.reward)
      _ <- RewardTestSupport.check(first == duplicate && first.choices.size == 2 &&
        first.progress == RewardProgress.AwaitingCompletion && first.version == 1, "idempotent creation and one-to-three ordered choices")
      otherId <- newId
      _ <- bad(connection, CreateTaskRewardAPIMessage(otherId, task.id, options).plan(connection), "one milestone per source")
      _ <- bad(connection, CreateTaskRewardAPIMessage(id, task.id, List(RewardChoiceInput("Different"))).plan(connection), "create ID canonical mismatch conflicts")
      _ <- List(Nil, List(RewardChoiceInput(" ")), List(RewardChoiceInput("x" * 301)),
        List.fill(4)(RewardChoiceInput("duplicate")), List(RewardChoiceInput(" A "), RewardChoiceInput("a"))).traverse_(choices =>
        bad(connection, EditTaskRewardAPIMessage(id, 1, choices).plan(connection), "invalid choices rejected without changes"))
      edited <- EditTaskRewardAPIMessage(id, 1, List(RewardChoiceInput(" Walk "))).plan(connection).map(_.reward)
      _ <- RewardTestSupport.check(edited.version == 2 && edited.choices.map(_.description) == List("Walk"), "atomic choice replacement and version increment")
      replay <- create.plan(connection).map(_.reward)
      _ <- RewardTestSupport.check(replay == edited, "creation replay uses immutable original request after editing")
      _ <- bad(connection, EditTaskRewardAPIMessage(id, 1, options).plan(connection), "stale edit version conflicts")
      _ <- bad(connection, ArchiveTaskRewardAPIMessage(id, 1).plan(connection), "stale archive version conflicts")
      snapshot <- RewardTestSupport.snapshot(connection)
      _ <- bad(connection, EditTaskRewardAPIMessage(id, 2, options :+ RewardChoiceInput("Walk")).plan(connection)
        .flatMap(result => RewardTestSupport.check(result.reward.choices.size == 3, "three reward choices are accepted")) *>
        IO.raiseError[Unit](HttpError.Conflict("Injected failure before commit")), "failed transaction rolls back complete choice replacement")
      restored <- RewardTestSupport.snapshot(connection)
      _ <- RewardTestSupport.check(snapshot == restored, "rollback restores milestone version and all old choice IDs")
      _ <- CompleteCommitmentAPIMessage(task.id).plan(connection)
      beforeRead <- GetTaskRewardAPIMessage(task.id).plan(connection)
      _ <- RewardTestSupport.check(beforeRead.reward.exists(_.progress == RewardProgress.AwaitingCompletion), "read does not secretly reconcile")
      _ <- bad(connection, EditTaskRewardAPIMessage(id, 2, options).plan(connection), "pending genuine completion freezes choices before reconciliation")
      unlocked <- ReconcileTaskRewardsAPIMessage(List(id)).plan(connection)
      repeated <- ReconcileTaskRewardsAPIMessage(List(id)).plan(connection)
      earned = unlocked.rewards.head
      _ <- RewardTestSupport.check(earned.progress == RewardProgress.Unlocked && earned.version == 3 &&
        unlocked.newlyAchievedMilestoneIds == List(id) && repeated.rewards == unlocked.rewards &&
        repeated.newlyAchievedMilestoneIds.isEmpty, "genuine evidence unlocks exactly once; reconciliation is idempotent")
      _ <- ReopenCommitmentAPIMessage(task.id).plan(connection)
      _ <- CompleteCommitmentAPIMessage(task.id).plan(connection)
      recompleted <- ReconcileTaskRewardsAPIMessage(List(id)).plan(connection)
      _ <- RewardTestSupport.check(recompleted.rewards == unlocked.rewards, "reopen and recomplete retain original achievement")
      archived <- ArchiveTaskRewardAPIMessage(id, 3).plan(connection).map(_.reward)
      archivedAgain <- ArchiveTaskRewardAPIMessage(id, 3).plan(connection).map(_.reward)
      _ <- RewardTestSupport.check(archived.achievedAt == earned.achievedAt && archived.archivedAt.nonEmpty &&
        archived == archivedAgain, "archive after achievement retains unlock and retry is idempotent")
      _ <- DeleteCommitmentAPIMessage(task.id).plan(connection)
      orphan <- GetTaskRewardAPIMessage(task.id).plan(connection)
      _ <- RewardTestSupport.check(orphan.reward.exists(view => view.sourceDeleted && view.commitmentId.isEmpty &&
        view.progress == RewardProgress.Unlocked && view.taskTitle == task.title), "deleted source retains reward ownership, snapshot and achievement")
      replayDeleted <- create.plan(connection).map(_.reward)
      _ <- RewardTestSupport.check(replayDeleted.sourceDeleted, "creation retry works after source deletion")
      _ <- bad(connection, ReconcileTaskRewardsAPIMessage(List(id, id)).plan(connection), "duplicate reconciliation IDs rejected")
      _ <- List(CommitmentStatus.Completed, CommitmentStatus.Cancelled).traverse_ { status =>
        for
          closed <- RewardTestSupport.createTask(connection, "ROLLBACK closed source")
          _ <- ChangeCommitmentStatusAPIMessage(closed.id, status).plan(connection)
          newMilestone <- newId
          _ <- bad(connection, CreateTaskRewardAPIMessage(newMilestone, closed.id, options).plan(connection), "completed/cancelled source rejected")
        yield ()
      }
      old <- RewardTestSupport.createTask(connection, "ROLLBACK previous completion")
      _ <- CompleteCommitmentAPIMessage(old.id).plan(connection)
      _ <- ReopenCommitmentAPIMessage(old.id).plan(connection)
      oldId <- newId
      _ <- CreateTaskRewardAPIMessage(oldId, old.id, options).plan(connection)
      ignored <- ReconcileTaskRewardsAPIMessage(List(oldId)).plan(connection)
      _ <- RewardTestSupport.check(ignored.rewards.head.progress == RewardProgress.AwaitingCompletion, "pre-activation evidence excluded by baseline")
      _ <- CompleteCommitmentAPIMessage(old.id).plan(connection)
      _ <- ReopenCommitmentAPIMessage(old.id).plan(connection)
      _ <- DeleteCommitmentAPIMessage(old.id).plan(connection)
      delayed <- ReconcileTaskRewardsAPIMessage(List(oldId)).plan(connection)
      _ <- RewardTestSupport.check(delayed.rewards.head.sourceDeleted && delayed.rewards.head.progress == RewardProgress.Unlocked,
        "completion before deletion/reopening still unlocks after delayed reconciliation")
      _ <- archiveCases(connection)
      pendingTask <- RewardTestSupport.createTask(connection, "ROLLBACK deleted before completion")
      pendingId <- newId
      _ <- CreateTaskRewardAPIMessage(pendingId, pendingTask.id, options).plan(connection)
      _ <- DeleteCommitmentAPIMessage(pendingTask.id).plan(connection)
      pending <- ReconcileTaskRewardsAPIMessage(List(pendingId)).plan(connection)
      _ <- RewardTestSupport.check(pending.rewards.head.sourceDeleted && pending.rewards.head.progress == RewardProgress.AwaitingCompletion,
        "deletion without qualifying evidence never invents an achievement")
      _ <- boundaryCases(connection, id)
    yield ()

  private def archiveCases(connection: Connection): IO[Unit] =
    List(false, true).traverse_ { completeFirst =>
      for
        task <- RewardTestSupport.createTask(connection, "ROLLBACK archive ordering")
        id <- newId
        _ <- CreateTaskRewardAPIMessage(id, task.id, options).plan(connection)
        _ <- if completeFirst then CompleteCommitmentAPIMessage(task.id).plan(connection).void else IO.unit
        archived <- ArchiveTaskRewardAPIMessage(id, 1).plan(connection).map(_.reward)
        _ <- if completeFirst then IO.unit else CompleteCommitmentAPIMessage(task.id).plan(connection).void
        after <- ReconcileTaskRewardsAPIMessage(List(id)).plan(connection)
        _ <- RewardTestSupport.check(after.rewards.head.progress == (if completeFirst then RewardProgress.Unlocked else RewardProgress.AwaitingCompletion) &&
          archived.archivedAt.nonEmpty, s"archive ordering completeFirst=$completeFirst")
        _ <- ReopenCommitmentAPIMessage(task.id).plan(connection)
        other <- newId
        _ <- bad(connection, CreateTaskRewardAPIMessage(other, task.id, options).plan(connection), "archived history still prevents another milestone")
      yield ()
    }

  private def boundaryCases(connection: Connection, existing: RewardMilestoneId): IO[Unit] =
    for
      firstPage <- ListPersonalRewardsAPIMessage(None, 1).plan(connection)
      nextPage <- ListPersonalRewardsAPIMessage(firstPage.nextCursor, 1).plan(connection)
      _ <- RewardTestSupport.check(firstPage.nextCursor.nonEmpty && firstPage.rewards.head.milestoneId != nextPage.rewards.head.milestoneId,
        "bounded UUID cursor pagination excludes previous page")
      batchTask <- RewardTestSupport.createTask(connection, "ROLLBACK atomic reconciliation batch")
      batchId = RewardMilestoneId(UUID.fromString("00000000-0000-4000-8000-000000000001"))
      unknown = RewardMilestoneId(UUID.fromString("ffffffff-ffff-4fff-bfff-ffffffffffff"))
      _ <- CreateTaskRewardAPIMessage(batchId, batchTask.id, options).plan(connection)
      _ <- CompleteCommitmentAPIMessage(batchTask.id).plan(connection)
      before <- RewardTestSupport.snapshot(connection)
      _ <- bad(connection, ReconcileTaskRewardsAPIMessage(List(batchId, unknown)).plan(connection), "missing ID rejects and rolls back reconciliation batch")
      after <- RewardTestSupport.snapshot(connection)
      _ <- RewardTestSupport.check(before == after, "failed batch leaves milestone/choice data unchanged")
      listRoute <- IO.fromOption(RewardsRoutes.apiMessages.find(_.apiName == "listpersonalrewardsapi"))(new AssertionError("Route missing"))
      json <- listRoute.planJson(Json.obj(), connection)
      _ <- RewardTestSupport.check(json.hcursor.downField("rewards").focus.exists(_.isArray), "registered JSON list route accepts omitted defaults")
      task <- RewardTestSupport.createTask(connection, "ROLLBACK forged client completion")
      id <- newId
      createRoute <- IO.fromOption(RewardsRoutes.apiMessages.find(_.apiName == "createtaskrewardapi"))(new AssertionError("Route missing"))
      forged <- createRoute.planJson(Json.obj("milestoneId" -> id.asJson, "commitmentId" -> task.id.asJson,
        "choices" -> options.asJson, "progress" -> Json.fromString("unlocked"), "completionEventId" -> Json.fromString("999")), connection)
      _ <- RewardTestSupport.check(forged.hcursor.downField("reward").get[String]("progress").contains("awaiting_completion"),
        "frontend-supplied achievement fields cannot unlock a reward")
      eventTask <- RewardTestSupport.createTask(connection, "ROLLBACK other evidence")
      _ <- CompleteCommitmentAPIMessage(eventTask.id).plan(connection)
      event <- CommitmentCompletionTable.latestEventIdForSource(connection, eventTask.id)
      eventId <- IO.fromOption(event)(new AssertionError("Expected evidence"))
      at <- IO.realTimeInstant
      _ <- RewardTestSupport.reject(connection, RewardMilestoneTable.attachAchievement(connection, id, eventId, at),
        "database rejects another task's completion evidence") {
          case error: SQLException => error.getSQLState == "23503"
          case _ => false
        }
      choiceId <- IO(UUID.randomUUID()).map(RewardChoiceId.apply)
      _ <- RewardTestSupport.reject(connection, RewardChoiceTable.insert(connection, RewardChoiceRecord(choiceId, id, "Invalid", 3)),
        "database rejects an out-of-range choice position") {
          case error: SQLException => error.getSQLState == "23514"
          case _ => false
        }
    yield ()

  def run: IO[Unit] = RewardTestSupport.isolated {
    for
      before <- DatabaseSession.withTransactionConnection(RewardTestSupport.snapshot)
      _ <- RewardTestSupport.rollbackCheck(lifecycle)
      after <- DatabaseSession.withTransactionConnection(RewardTestSupport.snapshot)
      _ <- RewardTestSupport.check(before == after, "full DatabaseSession rollback preserves pre-existing reward records")
    yield ()
  }
