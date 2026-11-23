package services.schedule.objects.apiTypes
import services.schedule.objects.*
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.*
final case class ScheduleListResponse(events: List[ScheduleEvent], occurrences: List[ScheduleOccurrence])
object ScheduleListResponse:
  given Encoder[ScheduleListResponse] = deriveEncoder
  given Decoder[ScheduleListResponse] = deriveDecoder
