package services.planning.objects.apiTypes
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.*
import services.planning.objects.PlanningCandidate
import services.schedule.objects.AvailableTimeSlot
final case class PlanningResponse(recommended: Option[PlanningCandidate], alternatives: List[PlanningCandidate], slot: Option[AvailableTimeSlot], availableMinutes: Long, messages: List[String], longerSlot: Option[AvailableTimeSlot] = None)
object PlanningResponse:
  given Encoder[PlanningResponse] = deriveEncoder
  given Decoder[PlanningResponse] = deriveDecoder
