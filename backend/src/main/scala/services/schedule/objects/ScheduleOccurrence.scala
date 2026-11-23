package services.schedule.objects
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.*
import services.schedule.objects.ScheduleTimeCodecs.given

final case class ScheduleOccurrence(eventId: ScheduleEventId, interval: TimeInterval, clipped: TimeInterval, originalDate: Option[java.time.LocalDate] = None, exception: Option[OccurrenceExceptionKind] = None)
object ScheduleOccurrence:
  given Encoder[ScheduleOccurrence] = deriveEncoder
  given Decoder[ScheduleOccurrence] = deriveDecoder
