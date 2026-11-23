package services.rewards.objects

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}

final case class RewardChoiceRecord(
  choiceId: RewardChoiceId,
  milestoneId: RewardMilestoneId,
  description: String,
  position: Int
)

object RewardChoiceRecord:
  given Encoder[RewardChoiceRecord] = deriveEncoder
  given Decoder[RewardChoiceRecord] = deriveDecoder
