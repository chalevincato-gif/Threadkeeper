package services.commitments.objects.apiTypes

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}

final case class CommitmentListResponse(commitments: List[CommitmentWithRisk])

object CommitmentListResponse:
  given Encoder[CommitmentListResponse] = deriveEncoder[CommitmentListResponse]
  given Decoder[CommitmentListResponse] = deriveDecoder[CommitmentListResponse]
