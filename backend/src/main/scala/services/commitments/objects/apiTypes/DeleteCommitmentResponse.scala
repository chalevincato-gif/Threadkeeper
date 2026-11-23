package services.commitments.objects.apiTypes

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}

final case class DeleteCommitmentResponse(deleted: Boolean)

object DeleteCommitmentResponse:
  given Encoder[DeleteCommitmentResponse] = deriveEncoder[DeleteCommitmentResponse]
  given Decoder[DeleteCommitmentResponse] = deriveDecoder[DeleteCommitmentResponse]
