package services.insights.objects.apiTypes
import io.circe.{Decoder,Encoder}
import io.circe.generic.semiauto.*
final case class StudyRecommendation(kind: services.insights.objects.StudyRecommendationKind,subject: Option[String],commitmentId: Option[services.commitments.objects.CommitmentId],sampleSize: Int,value: Double,comparison: Option[Double])
object StudyRecommendation:
  given Encoder[StudyRecommendation] = deriveEncoder
  given Decoder[StudyRecommendation] = deriveDecoder
