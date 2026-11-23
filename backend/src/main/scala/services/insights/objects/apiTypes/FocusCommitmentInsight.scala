package services.insights.objects.apiTypes
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.*
final case class FocusCommitmentInsight(title: String, estimatedMinutes: Option[Int], actualMinutes: Double, differenceMinutes: Option[Double], variancePercent: Option[Double], completed: Boolean)
object FocusCommitmentInsight:
  given Encoder[FocusCommitmentInsight] = deriveEncoder
  given Decoder[FocusCommitmentInsight] = deriveDecoder
