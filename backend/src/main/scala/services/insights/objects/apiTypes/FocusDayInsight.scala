package services.insights.objects.apiTypes
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.*
final case class FocusDayInsight(date: String, focusMinutes: Double, occupiedMinutes: Long, availableMinutes: Long, fixedActivities: Int, completedCommitmentIds: List[services.commitments.objects.CommitmentId] = Nil)
object FocusDayInsight:
  given Encoder[FocusDayInsight] = deriveEncoder
  given Decoder[FocusDayInsight] = deriveDecoder
