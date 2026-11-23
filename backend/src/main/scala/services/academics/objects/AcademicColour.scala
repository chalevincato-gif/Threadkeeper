package services.academics.objects
import io.circe.{Decoder,Encoder}
enum AcademicColour:
  case Sage, Clay, Info, Honey
object AcademicColour:
  def toString(value: AcademicColour): String = value.productPrefix.toLowerCase
  def fromString(value: String): Either[String,AcademicColour] =
    AcademicColour.values.find(colour=>toString(colour)==value).toRight("Unknown course colour")
  given Encoder[AcademicColour] = Encoder.encodeString.contramap(toString)
  given Decoder[AcademicColour] = Decoder.decodeString.emap(fromString)
