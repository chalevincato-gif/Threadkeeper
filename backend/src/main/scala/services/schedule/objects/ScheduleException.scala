package services.schedule.objects
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.*
import java.time.LocalDate
import services.schedule.objects.ScheduleTimeCodecs.given

/** None cancels; Some replaces the interval, preserving the weekly rule. */
final case class ScheduleException(eventId: ScheduleEventId, originalDate: LocalDate, replacement: Option[TimeInterval])
object ScheduleException:
  given Encoder[ScheduleException] = deriveEncoder
  given Decoder[ScheduleException] = deriveDecoder
