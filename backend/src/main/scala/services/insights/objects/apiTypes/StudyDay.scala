package services.insights.objects.apiTypes
import io.circe.{Decoder,Encoder}
import io.circe.generic.semiauto.*
final case class StudyDay(date: String,minutes: Double,availableMinutes: Double)
object StudyDay:
  given Encoder[StudyDay] = deriveEncoder
  given Decoder[StudyDay] = deriveDecoder
