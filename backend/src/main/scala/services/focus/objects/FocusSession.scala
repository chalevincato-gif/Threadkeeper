package services.focus.objects

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.*
import services.commitments.objects.CommitmentId
import services.focus.objects.TimeCodecs.given
import java.time.Instant
import java.util.UUID

final case class FocusSession(id: UUID, commitmentId: Option[CommitmentId], commitmentTitleSnapshot: String,
  status: FocusStatus, startedAt: Instant, endedAt: Option[Instant], actualSeconds: Double, measuredAt: Instant)
object FocusSession:
  given Encoder[FocusSession] = deriveEncoder
  given Decoder[FocusSession] = deriveDecoder
