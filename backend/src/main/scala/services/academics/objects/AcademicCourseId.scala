package services.academics.objects
import io.circe.{Decoder, Encoder}
import java.util.UUID
final case class AcademicCourseId(value: UUID)
object AcademicCourseId:
  given Encoder[AcademicCourseId] = Encoder.encodeUUID.contramap(_.value)
  given Decoder[AcademicCourseId] = Decoder.decodeUUID.map(AcademicCourseId.apply)
