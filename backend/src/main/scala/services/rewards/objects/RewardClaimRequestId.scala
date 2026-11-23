package services.rewards.objects
import io.circe.{Decoder, Encoder}
import java.util.UUID
final case class RewardClaimRequestId(value: UUID)
object RewardClaimRequestId:
  given Encoder[RewardClaimRequestId] = Encoder.encodeUUID.contramap(_.value)
  given Decoder[RewardClaimRequestId] = Decoder.decodeUUID.map(RewardClaimRequestId.apply)
