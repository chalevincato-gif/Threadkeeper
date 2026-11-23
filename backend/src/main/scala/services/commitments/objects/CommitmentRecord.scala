package services.commitments.objects

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import services.commitments.objects.TimeCodecs.given

import java.time.{Instant, LocalDate}

final case class CommitmentRecord(
  id: CommitmentId,
  title: String,
  description: String,
  area: String,
  status: CommitmentStatus,
  priority: Priority,
  deadline: Option[LocalDate],
  consequenceOfDelay: String,
  nextAction: String,
  nextActionDate: Option[LocalDate],
  planB: String,
  createdAt: Instant,
  updatedAt: Instant,
  estimatedMinutes: Option[Int] = None
)

object CommitmentRecord:
  given Encoder[CommitmentRecord] = deriveEncoder[CommitmentRecord]
  given Decoder[CommitmentRecord] = deriveDecoder[CommitmentRecord]
