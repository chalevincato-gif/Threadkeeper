package services.academics.objects
import io.circe.{Decoder, Encoder, Json}
import io.circe.generic.semiauto.*
import services.commitments.objects.*
import services.commitments.objects.TimeCodecs.given
import java.time.LocalDate
final case class AcademicTaskForecast(commitmentId: CommitmentId, remainingMinutes: Option[Int], suggestedStart: Option[LocalDate], latestStart: Option[LocalDate], unallocatedMinutes: Int, issues: List[ForecastIssue])
object AcademicTaskForecast:
  given Encoder[AcademicTaskForecast] = deriveEncoder
  given Decoder[AcademicTaskForecast] = deriveDecoder
