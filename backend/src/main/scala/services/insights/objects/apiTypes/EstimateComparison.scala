package services.insights.objects.apiTypes
import io.circe.{Decoder,Encoder}
import io.circe.generic.semiauto.*
final case class EstimateComparison(commitmentId: services.commitments.objects.CommitmentId,title: String,category: String,courseId: Option[services.academics.objects.AcademicCourseId],courseName: Option[String],estimatedMinutes: Option[Int],actualMinutes: Double,ratio: Option[Double],frozenEstimate: Boolean,recompleted: Boolean,completedAt: String)
object EstimateComparison:
  given Encoder[EstimateComparison] = deriveEncoder
  given Decoder[EstimateComparison] = deriveDecoder
