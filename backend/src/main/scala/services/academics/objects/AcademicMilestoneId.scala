package services.academics.objects
import io.circe.{Decoder, Encoder}
import java.util.UUID
final case class AcademicMilestoneId(value: UUID)
object AcademicMilestoneId:
  given Encoder[AcademicMilestoneId] = Encoder.encodeUUID.contramap(_.value)
  given Decoder[AcademicMilestoneId] = Decoder.decodeUUID.map(AcademicMilestoneId.apply)
