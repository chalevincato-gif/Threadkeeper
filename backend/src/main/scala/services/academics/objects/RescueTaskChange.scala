package services.academics.objects
import io.circe.generic.semiauto.*
import io.circe.{Decoder,Encoder}
import services.commitments.objects.CommitmentId
import services.commitments.objects.TimeCodecs.given
import java.time.LocalDate
final case class RescueTaskChange(commitmentId: CommitmentId, availableFrom: Option[LocalDate], extraMinutes: Int)
object RescueTaskChange:
  given Encoder[RescueTaskChange] = deriveEncoder
  given Decoder[RescueTaskChange] = deriveDecoder
