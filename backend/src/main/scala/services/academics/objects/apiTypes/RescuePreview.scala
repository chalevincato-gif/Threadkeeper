package services.academics.objects.apiTypes
import io.circe.{Decoder,Encoder}
import io.circe.generic.semiauto.*
import services.academics.objects.*
import services.commitments.objects.{CommitmentRecord,DependencyRecord}
import services.schedule.objects.AvailableTimeSlot
import services.commitments.objects.TimeCodecs.given
import java.time.Instant
final case class RescuePreview(snapshot: String, generatedAt: Instant, commitments: List[CommitmentRecord], courses: List[AcademicCourseRecord],
  milestones: List[AcademicMilestoneRecord], dependencies: List[DependencyRecord], original: AcademicForecast,
  strategies: List[RescuePlan], freeSlots: List[AvailableTimeSlot])
object RescuePreview:
  given Encoder[RescuePreview] = deriveEncoder
  given Decoder[RescuePreview] = deriveDecoder
