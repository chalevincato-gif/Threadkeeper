package services.academics.objects
import io.circe.{Decoder, Encoder, Json}
import io.circe.generic.semiauto.*
import services.commitments.objects.*
import services.commitments.objects.TimeCodecs.given
import java.time.LocalDate
final case class AcademicForecast(days: List[AcademicDay], allocations: List[AcademicAllocation], tasks: List[AcademicTaskForecast], weeks: List[AcademicWeek], unknownEstimates: Int, unknownDeadlines: Int)
object AcademicForecast:
  given Encoder[AcademicForecast] = deriveEncoder
  given Decoder[AcademicForecast] = deriveDecoder
