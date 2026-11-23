package services.commitments.objects
import io.circe.{Decoder,Encoder}
import io.circe.generic.semiauto.*
import services.commitments.objects.TimeCodecs.given
import java.time.LocalDate
final case class StudyTaskSnapshot(title: String,area: String,status: CommitmentStatus,estimatedMinutes: Option[Int],deadline: Option[LocalDate],nextActionDate: Option[LocalDate])
object StudyTaskSnapshot:
  given Encoder[StudyTaskSnapshot] = deriveEncoder
  given Decoder[StudyTaskSnapshot] = deriveDecoder
