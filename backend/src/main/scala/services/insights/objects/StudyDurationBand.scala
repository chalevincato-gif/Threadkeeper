package services.insights.objects
import io.circe.{Decoder,Encoder}
enum StudyDurationBand(val code: String):
  case Short extends StudyDurationBand("short")
  case Quarter extends StudyDurationBand("quarter")
  case Half extends StudyDurationBand("half")
  case Long extends StudyDurationBand("long")
object StudyDurationBand:
  def toString(value: StudyDurationBand): String = value.code
  def fromString(value: String): Either[String,StudyDurationBand] = values.find(_.code==value).toRight("Invalid StudyDurationBand")
  given Encoder[StudyDurationBand] = Encoder.encodeString.contramap(toString)
  given Decoder[StudyDurationBand] = Decoder.decodeString.emap(fromString)
