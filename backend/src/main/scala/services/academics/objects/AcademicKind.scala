package services.academics.objects
import io.circe.{Decoder, Encoder}
enum AcademicKind:
  case Assignment, Exam, Presentation, Project, Checkpoint, Subtask
object AcademicKind:
  def toString(value: AcademicKind): String = value.productPrefix.toLowerCase
  def fromString(value: String): Either[String, AcademicKind] =
    AcademicKind.values.find(kind => toString(kind) == value).toRight("Unknown academic milestone kind")
  given Encoder[AcademicKind] = Encoder.encodeString.contramap(toString)
  given Decoder[AcademicKind] = Decoder.decodeString.emap(fromString)
