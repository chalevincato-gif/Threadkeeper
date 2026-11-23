package services.schedule.objects
import io.circe.{Decoder,Encoder}
enum OccurrenceExceptionKind:
  case Cancelled, Modified
object OccurrenceExceptionKind:
  def toString(value: OccurrenceExceptionKind): String = value match
    case OccurrenceExceptionKind.Cancelled => "cancelled"
    case OccurrenceExceptionKind.Modified => "modified"
  def fromString(value: String): Either[String,OccurrenceExceptionKind] = value match
    case "cancelled" => Right(OccurrenceExceptionKind.Cancelled)
    case "modified" => Right(OccurrenceExceptionKind.Modified)
    case _ => Left("Invalid occurrence exception kind")
  given Encoder[OccurrenceExceptionKind] = Encoder.encodeString.contramap(toString)
  given Decoder[OccurrenceExceptionKind] = Decoder.decodeString.emap(fromString)
