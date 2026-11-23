package services.insights.objects.apiTypes
import io.circe.{Decoder,Encoder}
import io.circe.generic.semiauto.*
final case class StudyObstacle(commitmentId: services.commitments.objects.CommitmentId,title: String,postponements: Int,firstFocusDate: Option[String],deadline: Option[String],lateStart: Boolean,blocked: Boolean,overEstimate: Boolean,blockers: List[String])
object StudyObstacle:
  given Encoder[StudyObstacle] = deriveEncoder
  given Decoder[StudyObstacle] = deriveDecoder
