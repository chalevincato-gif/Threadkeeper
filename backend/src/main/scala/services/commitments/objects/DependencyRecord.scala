package services.commitments.objects

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import services.commitments.objects.TimeCodecs.given

import java.time.Instant

final case class DependencyRecord(
  commitmentId: CommitmentId,
  blockingCommitmentId: CommitmentId,
  createdAt: Instant
)

object DependencyRecord:
  given Encoder[DependencyRecord] = deriveEncoder[DependencyRecord]
  given Decoder[DependencyRecord] = deriveDecoder[DependencyRecord]
