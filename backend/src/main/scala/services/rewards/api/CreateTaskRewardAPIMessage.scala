package services.rewards.api

import cats.effect.IO
import cats.syntax.all.*
import services.commitments.objects.CommitmentId
import services.commitments.tables.commitment.CommitmentTable
import services.commitments.tables.commitmentcompletion.CommitmentCompletionTable
import services.rewards.objects.*
import services.rewards.objects.apiTypes.CreateTaskRewardResponse
import services.rewards.tables.rewardmilestone.RewardMilestoneTable
import services.rewards.tables.rewardchoice.RewardChoiceTable
import services.rewards.utils.{RewardAchievement, RewardRules}
import services.system.HttpError
import services.system.api.APIMessage
import java.sql.Connection
import java.util.UUID

final case class CreateTaskRewardAPIMessage(
  milestoneId: RewardMilestoneId,
  commitmentId: CommitmentId,
  choices: List[RewardChoiceInput]
) extends APIMessage[CreateTaskRewardResponse]:
  def plan(connection: Connection): IO[CreateTaskRewardResponse] =
    for
      clean <- IO.fromEither(RewardRules.validateChoices(choices).left.map(HttpError.BadRequest.apply))
      canonical = RewardRules.canonicalRequest(commitmentId, clean)
      existing <- RewardMilestoneTable.findById(connection, milestoneId)
      record <- existing match
        case Some(value) => replay(value, canonical)
        case None =>
          for
            task <- CommitmentTable.findByIdForUpdate(connection, commitmentId)
            repeated <- RewardMilestoneTable.findById(connection, milestoneId)
            result <- repeated match
              case Some(value) => replay(value, canonical)
              case None =>
                for
                  source <- IO.fromOption(task)(HttpError.NotFound("Task not found."))
                  _ <- IO.raiseUnless(RewardRules.eligible(source.status))(HttpError.Conflict("Add a reward before completing this task."))
                  previous <- RewardMilestoneTable.findBySource(connection, commitmentId)
                  _ <- IO.raiseWhen(previous.nonEmpty)(HttpError.Conflict("This task already has a reward milestone."))
                  baseline <- CommitmentCompletionTable.latestEventIdForSource(connection, commitmentId)
                  now <- IO.realTimeInstant
                  inserted <- RewardMilestoneTable.insert(connection, RewardMilestoneRecord(
                    milestoneId, Some(commitmentId), commitmentId, source.title, baseline,
                    None, None, None, now, 1, canonical))
                  _ <- clean.zipWithIndex.traverse_ { case (choice, position) =>
                    IO(UUID.randomUUID()).flatMap(id => RewardChoiceTable.insert(connection,
                      RewardChoiceRecord(RewardChoiceId(id), milestoneId, choice.description, position)))
                  }
                yield inserted
          yield result
      view <- RewardAchievement.view(connection, record)
    yield CreateTaskRewardResponse(view)

  private def replay(record: RewardMilestoneRecord, canonical: io.circe.Json): IO[RewardMilestoneRecord] =
    if record.creationRequest == canonical then IO.pure(record)
    else IO.raiseError(HttpError.Conflict("Milestone ID was used for a different creation request."))
