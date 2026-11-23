package services.rewards
import cats.effect.{IO, IOApp, Resource}
import io.circe.syntax.*
import services.commitments.api.{CompleteCommitmentAPIMessage, DeleteCommitmentAPIMessage, ReopenCommitmentAPIMessage}
import services.commitments.objects.CommitmentCompletionId
import services.rewards.api.*
import services.rewards.objects.*
import services.rewards.tables.rewardclaim.RewardClaimTable
import services.rewards.tables.rewardchoice.RewardChoiceTable
import services.rewards.tables.rewardmilestone.RewardMilestoneTable
import services.commitments.tables.commitmentcompletion.CommitmentCompletionTable
import services.system.{DatabaseSession, HttpError}
import services.system.api.ExportPersonalDataAPIMessage
import java.sql.{Connection, SQLException}
import java.util.UUID

object RewardClaimsDatabaseCheck extends IOApp.Simple:
  private def key: IO[RewardClaimRequestId] = IO(UUID.randomUUID()).map(RewardClaimRequestId.apply)
  private def bad(connection: Connection, action: IO[?], label: String): IO[Unit] =
    RewardTestSupport.reject(connection, action, label)(_.isInstanceOf[HttpError.Conflict])
  private def scenario(connection: Connection): IO[Unit] =
    for
      task <- RewardTestSupport.createTask(connection, "ROLLBACK claim lifecycle")
      id <- IO(UUID.randomUUID()).map(RewardMilestoneId.apply)
      initial <- CreateTaskRewardAPIMessage(id, task.id, List(RewardChoiceInput("Movie"), RewardChoiceInput("Meal"))).plan(connection)
      choice = initial.reward.choices.head.choiceId
      otherChoice = initial.reward.choices.last.choiceId
      requestId <- key
      _ <- bad(connection, ClaimTaskRewardAPIMessage(id, choice, requestId).plan(connection), "claim without evidence rejected")
      _ <- CompleteCommitmentAPIMessage(task.id).plan(connection)
      alien <- IO(UUID.randomUUID()).map(RewardChoiceId.apply)
      _ <- bad(connection, ClaimTaskRewardAPIMessage(id, alien, requestId).plan(connection), "foreign choice rejected")
      archive <- ArchiveTaskRewardAPIMessage(id, 1).plan(connection)
      first <- ClaimTaskRewardAPIMessage(id, choice, requestId).plan(connection)
      replay <- ClaimTaskRewardAPIMessage(id, choice, requestId).plan(connection)
      replacementKey <- key
      sameChoice <- ClaimTaskRewardAPIMessage(id, choice, replacementKey).plan(connection)
      _ <- RewardTestSupport.check(first == replay && first == sameChoice && first.reward.progress == RewardProgress.Claimed &&
        first.reward.claim.exists(_.requestId == requestId) && archive.reward.achievedAt == first.reward.achievedAt,
        "archived unlock claim, exact retry and new-key same-choice replay retain original time/key")
      _ <- bad(connection, ClaimTaskRewardAPIMessage(id, otherChoice, requestId).plan(connection), "same key different choice rejected")
      _ <- bad(connection, ClaimTaskRewardAPIMessage(id, otherChoice, replacementKey).plan(connection), "second choice cannot be claimed")
      _ <- ReopenCommitmentAPIMessage(task.id).plan(connection)
      _ <- DeleteCommitmentAPIMessage(task.id).plan(connection)
      orphan <- GetTaskRewardAPIMessage(task.id).plan(connection)
      _ <- RewardTestSupport.check(orphan.reward.exists(reward => reward.sourceDeleted && reward.claim == first.reward.claim && reward.progress == RewardProgress.Claimed),
        "claim/history survive source reopening and deletion")
      secondTask <- RewardTestSupport.createTask(connection, "ROLLBACK other claim")
      secondId <- IO(UUID.randomUUID()).map(RewardMilestoneId.apply)
      second <- CreateTaskRewardAPIMessage(secondId, secondTask.id, List(RewardChoiceInput("Walk"))).plan(connection)
      _ <- CompleteCommitmentAPIMessage(secondTask.id).plan(connection)
      _ <- bad(connection, ClaimTaskRewardAPIMessage(secondId, second.reward.choices.head.choiceId, requestId).plan(connection), "key cannot be reused on another milestone")
      secondKey <- key
      _ <- RewardTestSupport.reject(connection, ClaimTaskRewardAPIMessage(secondId, second.reward.choices.head.choiceId, secondKey).plan(connection) *>
        IO.raiseError[Unit](HttpError.Conflict("Injected rollback")), "claim and auto-reconciliation roll back together")(_.isInstanceOf[HttpError.Conflict])
      absent <- RewardClaimTable.findByMilestone(connection, secondId)
      restored <- RewardMilestoneTable.findById(connection, secondId)
      _ <- RewardTestSupport.check(absent.isEmpty && restored.exists(_.completionEventId.isEmpty), "failed claim leaves no partial achievement or claim")
      _ <- exportChecks(connection)
    yield ()

  // A high-ID fixture is inserted only in this rollback transaction; the identity sequence is not reset.
  private val largeEventSql = """insert into commitment_completion_events
    (id, source_commitment_id, commitment_title_snapshot, completed_at) overriding system value
    values (9223372036854775806, ?, 'ROLLBACK large ID', clock_timestamp())"""
  private def exportChecks(connection: Connection): IO[Unit] =
    for
      source <- IO(UUID.randomUUID())
      _ <- Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(largeEventSql))).use(statement =>
        IO.blocking { statement.setObject(1, source); statement.executeUpdate() }.void)
      evidence <- CommitmentCompletionTable.exportJson(connection)
      milestones <- RewardMilestoneTable.exportJson(connection)
      choices <- RewardChoiceTable.exportJson(connection)
      claims <- RewardClaimTable.exportJson(connection)
      _ <- RewardTestSupport.check(evidence.asArray.toList.flatten.exists(_.hcursor.get[String]("id").contains("9223372036854775806")) &&
        milestones.asArray.toList.flatten.forall(_.hcursor.get[String]("baseline_completion_event_id").isRight) &&
        claims.asArray.toList.flatten.forall(_.hcursor.get[String]("completion_event_id").isRight) && choices.isArray,
        "table exports retain large evidence IDs as decimal strings")
    yield ()

  def run: IO[Unit] = RewardTestSupport.isolated {
    RewardTestSupport.rollbackCheck(scenario) *> DatabaseSession.withTransactionConnection { connection =>
      ExportPersonalDataAPIMessage().plan(connection).flatMap(exported => RewardTestSupport.check(
        exported.hcursor.get[Int]("schemaVersion").contains(2) && List("commitments", "dependencies", "waitingRequests",
          "scheduleEvents", "scheduleExceptions", "focusSessions", "focusSegments", "whatIfComparisons", "frictionObstacles",
          "commitmentCompletionEvents", "rewardMilestones", "rewardChoices", "rewardClaims").forall(name =>
          exported.hcursor.downField(name).focus.exists(_.isArray)), "repeatable read-only export v2 preserves all old and new arrays"))
    }
  }
