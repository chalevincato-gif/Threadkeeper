package services.schedule.objects
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.*
import java.time.ZoneId
import services.schedule.objects.ScheduleTimeCodecs.given

final case class ScheduleEvent(id: ScheduleEventId, title: String, kind: EventKind, zoneId: ZoneId, recurrence: Recurrence)
object ScheduleEvent:
  given Encoder[ScheduleEvent] = deriveEncoder
  given Decoder[ScheduleEvent] = deriveDecoder
