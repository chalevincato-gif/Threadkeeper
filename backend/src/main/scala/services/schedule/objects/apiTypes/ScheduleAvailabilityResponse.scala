package services.schedule.objects.apiTypes
import services.schedule.objects.*
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.*
final case class ScheduleAvailabilityResponse(events: List[ScheduleEvent], occurrences: List[ScheduleOccurrence], occupied: List[TimeInterval], freeSlots: List[AvailableTimeSlot], current: Option[AvailableTimeSlot], next: Option[AvailableTimeSlot], availableMinutes: Long)
object ScheduleAvailabilityResponse:
  given Encoder[ScheduleAvailabilityResponse] = deriveEncoder
  given Decoder[ScheduleAvailabilityResponse] = deriveDecoder
