package services.schedule.objects
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.*
import java.time.Instant

final case class TimeInterval(start: Instant, end: Instant)
object TimeInterval:
  given Encoder[TimeInterval] = deriveEncoder
  given Decoder[TimeInterval] = deriveDecoder
