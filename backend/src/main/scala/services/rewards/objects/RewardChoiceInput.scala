package services.rewards.objects

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}

final case class RewardChoiceInput(
  description: String
)

object RewardChoiceInput:
  given Encoder[RewardChoiceInput] = deriveEncoder
  given Decoder[RewardChoiceInput] = deriveDecoder
