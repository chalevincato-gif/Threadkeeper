package services.commitments.objects.apiTypes

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import services.commitments.objects.RiskLevel

final case class RiskReport(
  level: RiskLevel,
  reasons: List[String],
  recommendedNextAction: String
)

object RiskReport:
  given Encoder[RiskReport] = deriveEncoder[RiskReport]
  given Decoder[RiskReport] = deriveDecoder[RiskReport]
