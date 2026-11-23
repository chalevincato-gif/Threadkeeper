package services.commitments.objects.apiTypes

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import services.commitments.objects.WaitingItemRecord

final case class DashboardResponse(
  activeCount: Int,
  atRiskCount: Int,
  atRisk: List[CommitmentWithRisk],
  overdueFollowUps: List[WaitingItemRecord],
  upcoming: List[CommitmentWithRisk]
)

object DashboardResponse:
  given Encoder[DashboardResponse] = deriveEncoder[DashboardResponse]
  given Decoder[DashboardResponse] = deriveDecoder[DashboardResponse]
