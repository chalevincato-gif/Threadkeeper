package services.rewards.objects

import io.circe.{Decoder, Encoder}
import java.util.UUID

final case class RewardChoiceId(value: UUID)

object RewardChoiceId:
  given Encoder[RewardChoiceId] = Encoder.encodeUUID.contramap(_.value)
  given Decoder[RewardChoiceId] = Decoder.decodeUUID.map(RewardChoiceId.apply)
