package services.insights.objects
import io.circe.{Decoder,Encoder}
enum StudyPeriodName(val code: String):
  case Night extends StudyPeriodName("night")
  case Morning extends StudyPeriodName("morning")
  case Afternoon extends StudyPeriodName("afternoon")
  case Evening extends StudyPeriodName("evening")
object StudyPeriodName:
  def toString(value: StudyPeriodName): String = value.code
  def fromString(value: String): Either[String,StudyPeriodName] = values.find(_.code==value).toRight("Invalid StudyPeriodName")
  given Encoder[StudyPeriodName] = Encoder.encodeString.contramap(toString)
  given Decoder[StudyPeriodName] = Decoder.decodeString.emap(fromString)
