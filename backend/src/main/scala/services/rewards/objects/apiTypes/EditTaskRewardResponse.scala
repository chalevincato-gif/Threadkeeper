package services.rewards.objects.apiTypes

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import services.rewards.objects.{RewardMilestoneView, RewardMilestoneId}

final case class EditTaskRewardResponse(reward: RewardMilestoneView)

object EditTaskRewardResponse:
  given Encoder[EditTaskRewardResponse] = deriveEncoder
  given Decoder[EditTaskRewardResponse] = deriveDecoder
