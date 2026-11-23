package services.rewards.api

import cats.effect.IO
import cats.syntax.all.*
import services.rewards.objects.*
import services.rewards.objects.apiTypes.EditTaskRewardResponse
import services.rewards.tables.rewardmilestone.RewardMilestoneTable
import services.rewards.tables.rewardchoice.RewardChoiceTable
import services.rewards.utils.{RewardAchievement, RewardRules}
import services.system.HttpError
import services.system.api.APIMessage
import java.sql.Connection
import java.util.UUID

final case class EditTaskRewardAPIMessage(
  milestoneId: RewardMilestoneId,
  expectedVersion: Int,
  choices: List[RewardChoiceInput]
) extends APIMessage[EditTaskRewardResponse]:
  def plan(connection: Connection): IO[EditTaskRewardResponse] =
    for
      clean <- IO.fromEither(RewardRules.validateChoices(choices).left.map(HttpError.BadRequest.apply))
      _ <- IO.raiseUnless(expectedVersion > 0)(HttpError.BadRequest("Version must be positive."))
      locked <- RewardAchievement.lock(connection, milestoneId)
      _ <- IO.raiseUnless(locked.version == expectedVersion)(HttpError.Conflict("Reward version changed."))
      resolved <- RewardAchievement.resolve(connection, locked)
      _ <- IO.raiseWhen(resolved.completionEventId.nonEmpty || resolved.archivedAt.nonEmpty)(
        HttpError.Conflict("Achieved or archived reward choices cannot be edited."))
      changed <- RewardMilestoneTable.bumpVersion(connection, milestoneId, resolved.version)
      updated <- IO.fromOption(changed)(HttpError.Conflict("Reward state changed."))
      _ <- RewardChoiceTable.deleteForMilestone(connection, milestoneId)
      _ <- clean.zipWithIndex.traverse_ { case (choice, position) =>
        IO(UUID.randomUUID()).flatMap(id => RewardChoiceTable.insert(connection,
          RewardChoiceRecord(RewardChoiceId(id), milestoneId, choice.description, position)))
      }
      view <- RewardAchievement.view(connection, updated)
    yield EditTaskRewardResponse(view)
