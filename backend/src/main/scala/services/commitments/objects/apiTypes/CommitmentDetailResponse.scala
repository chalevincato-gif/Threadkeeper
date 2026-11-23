package services.commitments.objects.apiTypes

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import services.commitments.objects.{CommitmentRecord, WaitingItemRecord}

final case class CommitmentDetailResponse(
  commitment: CommitmentRecord,
  risk: RiskReport,
  blockedBy: List[CommitmentRecord],
  blocking: List[CommitmentRecord],
  waitingItems: List[WaitingItemRecord]
)

object CommitmentDetailResponse:
  given Encoder[CommitmentDetailResponse] = deriveEncoder[CommitmentDetailResponse]
  given Decoder[CommitmentDetailResponse] = deriveDecoder[CommitmentDetailResponse]
