package services.academics.objects
import io.circe.{Decoder, Encoder, Json}
import io.circe.generic.semiauto.*
import services.commitments.objects.*
import services.commitments.objects.TimeCodecs.given
import java.time.LocalDate
final case class AcademicWeek(startDate: LocalDate, capacityMinutes: Int, allocatedMinutes: Int, dueMinutes: Int, deadlineCount: Int, overloaded: Boolean)
object AcademicWeek:
  given Encoder[AcademicWeek] = deriveEncoder
  given Decoder[AcademicWeek] = deriveDecoder
