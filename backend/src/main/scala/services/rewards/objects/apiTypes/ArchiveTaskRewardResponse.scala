package services.rewards.objects.apiTypes

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import services.rewards.objects.{RewardMilestoneView, RewardMilestoneId}

final case class ArchiveTaskRewardResponse(reward: RewardMilestoneView)

object ArchiveTaskRewardResponse:
  given Encoder[ArchiveTaskRewardResponse] = deriveEncoder
  given Decoder[ArchiveTaskRewardResponse] = deriveDecoder
