package services.schedule.objects
import io.circe.{Decoder, Encoder}
enum EventKind:
  case Class, Work, Appointment, Personal
object EventKind:
  def toString(value: EventKind): String = value match
    case EventKind.Class => "class"
    case EventKind.Work => "work"
    case EventKind.Appointment => "appointment"
    case EventKind.Personal => "personal"
  def fromString(value: String): Either[String, EventKind] =
    EventKind.values.find(kind => toString(kind) == value).toRight("Invalid event kind")
  given Encoder[EventKind] = Encoder.encodeString.contramap(toString)
  given Decoder[EventKind] = Decoder.decodeString.emap(fromString)
