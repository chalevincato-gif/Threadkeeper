package services.academics.objects
import io.circe.{Decoder, Encoder, Json}
import io.circe.generic.semiauto.*
import services.commitments.objects.*
import services.commitments.objects.TimeCodecs.given
import java.time.LocalDate
final case class AcademicTaskInput(title: String, priority: Priority, deadline: Option[LocalDate], estimatedMinutes: Option[Int])
object AcademicTaskInput:
  given Encoder[AcademicTaskInput] = deriveEncoder
  given Decoder[AcademicTaskInput] = deriveDecoder
