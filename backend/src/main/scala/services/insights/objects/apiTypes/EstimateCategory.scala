package services.insights.objects.apiTypes
import io.circe.{Decoder,Encoder}
import io.circe.generic.semiauto.*
final case class EstimateCategory(category: String,courseId: Option[services.academics.objects.AcademicCourseId],sampleSize: Int,trustedSamples: Int,medianMinutes: Double,minimumMinutes: Double,maximumMinutes: Double,medianRatio: Option[Double],suggestedMinutes: Option[Int])
object EstimateCategory:
  given Encoder[EstimateCategory] = deriveEncoder
  given Decoder[EstimateCategory] = deriveDecoder
