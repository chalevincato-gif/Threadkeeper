package services.rewards.objects.apiTypes

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import services.rewards.objects.{RewardMilestoneView, RewardMilestoneId}

final case class GetTaskRewardResponse(reward: Option[RewardMilestoneView])

object GetTaskRewardResponse:
  given Encoder[GetTaskRewardResponse] = deriveEncoder
  given Decoder[GetTaskRewardResponse] = deriveDecoder
