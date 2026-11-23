package services.insights.objects.apiTypes
import io.circe.{Decoder,Encoder}
import io.circe.generic.semiauto.*
final case class FocusWeekInsight(startDate: String, minutes: Double, activeDays: Int)
object FocusWeekInsight:
  given Encoder[FocusWeekInsight] = deriveEncoder
  given Decoder[FocusWeekInsight] = deriveDecoder
