package services.insights.objects.apiTypes
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.*
final case class FocusReviewResponse(totalMinutes: Double, sessionCount: Int, averageSessionMinutes: Double, completedEstimatedCommitments: Int, unestimatedWithActual: Int, commitments: List[FocusCommitmentInsight], days: List[FocusDayInsight], observations: List[String], weeks: List[FocusWeekInsight] = Nil, unfinishedHighPriority: List[String] = Nil)
object FocusReviewResponse:
  given Encoder[FocusReviewResponse] = deriveEncoder
  given Decoder[FocusReviewResponse] = deriveDecoder
