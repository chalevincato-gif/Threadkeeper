package services.academics.objects
import io.circe.{Decoder, Encoder, Json}
import io.circe.generic.semiauto.*
import services.commitments.objects.*
import services.commitments.objects.TimeCodecs.given
import java.time.LocalDate
final case class AcademicCourseRecord(courseId: AcademicCourseId, semesterId: SemesterId, name: String, code: String, lecturer: String, colour: AcademicColour, archived: Boolean, version: Int)
object AcademicCourseRecord:
  given Encoder[AcademicCourseRecord] = deriveEncoder
  given Decoder[AcademicCourseRecord] = deriveDecoder
