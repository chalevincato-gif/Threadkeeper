package services.rewards.objects.apiTypes

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import services.rewards.objects.{RewardMilestoneView, RewardMilestoneId}

final case class ReconcileTaskRewardsResponse(rewards: List[RewardMilestoneView], newlyAchievedMilestoneIds: List[RewardMilestoneId])

object ReconcileTaskRewardsResponse:
  given Encoder[ReconcileTaskRewardsResponse] = deriveEncoder
  given Decoder[ReconcileTaskRewardsResponse] = deriveDecoder
