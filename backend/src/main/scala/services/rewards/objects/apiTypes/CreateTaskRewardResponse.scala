package services.rewards.objects.apiTypes

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import services.rewards.objects.{RewardMilestoneView, RewardMilestoneId}

final case class CreateTaskRewardResponse(reward: RewardMilestoneView)

object CreateTaskRewardResponse:
  given Encoder[CreateTaskRewardResponse] = deriveEncoder
  given Decoder[CreateTaskRewardResponse] = deriveDecoder
