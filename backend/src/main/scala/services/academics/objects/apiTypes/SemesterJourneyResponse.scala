package services.academics.objects.apiTypes
import services.academics.objects.*
import io.circe.{Decoder, Encoder, Json}
import io.circe.generic.semiauto.*
import services.commitments.objects.*
import services.commitments.objects.TimeCodecs.given
import java.time.LocalDate
final case class SemesterJourneyResponse(semesters: List[SemesterRecord], courses: List[AcademicCourseRecord], milestones: List[AcademicMilestoneRecord], commitments: List[CommitmentRecord], forecast: AcademicForecast, today: LocalDate)
object SemesterJourneyResponse:
  given Encoder[SemesterJourneyResponse] = deriveEncoder
  given Decoder[SemesterJourneyResponse] = deriveDecoder
