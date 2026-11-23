package services.academics.objects
import io.circe.{Decoder, Encoder, Json}
import io.circe.generic.semiauto.*
import services.commitments.objects.*
import services.commitments.objects.TimeCodecs.given
import java.time.LocalDate
final case class AcademicMilestoneRecord(milestoneId: AcademicMilestoneId, courseId: AcademicCourseId, commitmentId: CommitmentId, kind: AcademicKind, parentId: Option[AcademicMilestoneId], version: Int, creationRequest: Json)
object AcademicMilestoneRecord:
  given Encoder[AcademicMilestoneRecord] = deriveEncoder
  given Decoder[AcademicMilestoneRecord] = deriveDecoder
