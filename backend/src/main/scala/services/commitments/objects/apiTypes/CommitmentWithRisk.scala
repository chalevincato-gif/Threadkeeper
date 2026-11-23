package services.commitments.objects.apiTypes

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import services.commitments.objects.CommitmentRecord

final case class CommitmentWithRisk(
  commitment: CommitmentRecord,
  risk: RiskReport,
  blockerTitles: List[String]
)

object CommitmentWithRisk:
  given Encoder[CommitmentWithRisk] = deriveEncoder[CommitmentWithRisk]
  given Decoder[CommitmentWithRisk] = deriveDecoder[CommitmentWithRisk]
