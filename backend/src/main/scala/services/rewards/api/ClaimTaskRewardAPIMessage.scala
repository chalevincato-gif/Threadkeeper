package services.rewards.api
import cats.effect.IO
import services.rewards.objects.*
import services.rewards.objects.apiTypes.ClaimTaskRewardResponse
import services.rewards.tables.rewardclaim.RewardClaimTable
import services.rewards.tables.rewardchoice.RewardChoiceTable
import services.rewards.utils.RewardAchievement
import services.system.HttpError
import services.system.api.APIMessage
import java.sql.Connection

final case class ClaimTaskRewardAPIMessage(
  milestoneId: RewardMilestoneId,
  choiceId: RewardChoiceId,
  requestId: RewardClaimRequestId
) extends APIMessage[ClaimTaskRewardResponse]:
  def plan(connection: Connection): IO[ClaimTaskRewardResponse] =
    for
      locked <- RewardAchievement.lock(connection, milestoneId)
      previousRequest <- RewardClaimTable.findByRequest(connection, requestId)
      _ <- IO.raiseWhen(previousRequest.exists(record => record.milestoneId != milestoneId || record.choiceId != choiceId))(
        HttpError.Conflict("Claim request ID was used for a different reward."))
      previousClaim <- RewardClaimTable.findByMilestone(connection, milestoneId)
      resolved <- previousClaim match
        case Some(claim) =>
          IO.raiseUnless(claim.choiceId == choiceId)(HttpError.Conflict("A different reward has already been claimed.")).as(locked)
        case None =>
          for
            achieved <- RewardAchievement.resolve(connection, locked)
            event <- IO.fromOption(achieved.completionEventId)(HttpError.Conflict("Complete the task before claiming this reward."))
            choices <- RewardChoiceTable.list(connection, milestoneId)
            _ <- IO.raiseUnless(choices.exists(_.choiceId == choiceId))(HttpError.Conflict("Choice does not belong to this reward."))
            now <- IO.realTimeInstant
            _ <- RewardClaimTable.insert(connection, RewardClaimRecord(milestoneId, choiceId, event, requestId, now))
          yield achieved
      view <- RewardAchievement.view(connection, resolved)
    yield ClaimTaskRewardResponse(view)
