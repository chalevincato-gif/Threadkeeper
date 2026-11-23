package services.rewards.objects

import io.circe.{Decoder, Encoder}
import java.util.UUID

final case class RewardMilestoneId(value: UUID)

object RewardMilestoneId:
  given Encoder[RewardMilestoneId] = Encoder.encodeUUID.contramap(_.value)
  given Decoder[RewardMilestoneId] = Decoder.decodeUUID.map(RewardMilestoneId.apply)
