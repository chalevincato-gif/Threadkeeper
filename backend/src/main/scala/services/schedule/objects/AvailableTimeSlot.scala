package services.schedule.objects
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.*

final case class AvailableTimeSlot(interval: TimeInterval)
object AvailableTimeSlot:
  given Encoder[AvailableTimeSlot] = deriveEncoder
  given Decoder[AvailableTimeSlot] = deriveDecoder
