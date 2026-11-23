package services.schedule.objects.apiTypes
import services.schedule.objects.*
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.*
final case class DeleteScheduleEventResponse(id: ScheduleEventId, deleted: Boolean)
object DeleteScheduleEventResponse:
  given Encoder[DeleteScheduleEventResponse] = deriveEncoder
  given Decoder[DeleteScheduleEventResponse] = deriveDecoder
