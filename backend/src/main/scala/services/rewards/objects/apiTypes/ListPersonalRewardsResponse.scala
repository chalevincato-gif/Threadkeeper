package services.rewards.objects.apiTypes

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import services.rewards.objects.{RewardMilestoneView, RewardMilestoneId}

final case class ListPersonalRewardsResponse(rewards: List[RewardMilestoneView], nextCursor: Option[RewardMilestoneId])

object ListPersonalRewardsResponse:
  given Encoder[ListPersonalRewardsResponse] = deriveEncoder
  given Decoder[ListPersonalRewardsResponse] = deriveDecoder
