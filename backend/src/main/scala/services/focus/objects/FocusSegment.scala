package services.focus.objects
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.*
import services.focus.objects.TimeCodecs.given
import java.time.Instant
import java.util.UUID
final case class FocusSegment(sessionId: UUID, startedAt: Instant, endedAt: Option[Instant])
object FocusSegment:
  given Encoder[FocusSegment] = deriveEncoder
  given Decoder[FocusSegment] = deriveDecoder
