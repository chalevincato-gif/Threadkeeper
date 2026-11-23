package services.focus.objects.apiTypes
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.*
final case class CommitmentTimeSummary(estimatedMinutes: Option[Int], actualMinutes: Double, completedSessions: Int, pausedSessions: Int, remainingMinutes: Option[Double])
object CommitmentTimeSummary:
  given Encoder[CommitmentTimeSummary] = deriveEncoder
  given Decoder[CommitmentTimeSummary] = deriveDecoder
