package services.academics.objects
import io.circe.{Decoder,Encoder}
import io.circe.generic.semiauto.*
import services.commitments.objects.CommitmentId
import services.schedule.objects.TimeInterval
final case class RescueBlock(commitmentId: CommitmentId, interval: TimeInterval, title: String)
object RescueBlock:
  given Encoder[RescueBlock] = deriveEncoder
  given Decoder[RescueBlock] = deriveDecoder
