package services.commitments.objects

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import services.commitments.objects.TimeCodecs.given

import java.time.{Instant, LocalDate}

final case class WaitingItemRecord(
  id: WaitingItemId,
  commitmentId: CommitmentId,
  personOrOrganization: String,
  expectedDescription: String,
  requestDate: LocalDate,
  followUpDate: LocalDate,
  lastFollowUpDate: Option[LocalDate],
  status: WaitingStatus,
  createdAt: Instant,
  updatedAt: Instant
)

object WaitingItemRecord:
  given Encoder[WaitingItemRecord] = deriveEncoder[WaitingItemRecord]
  given Decoder[WaitingItemRecord] = deriveDecoder[WaitingItemRecord]
