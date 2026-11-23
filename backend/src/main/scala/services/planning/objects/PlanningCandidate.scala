package services.planning.objects
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.*
import services.commitments.objects.CommitmentRecord
import services.commitments.objects.RiskLevel
final case class PlanningCandidate(commitment: CommitmentRecord, risk: RiskLevel, remainingMinutes: Option[Double], suggestedMinutes: Int, reasons: List[String])
object PlanningCandidate:
  given Encoder[PlanningCandidate] = deriveEncoder
  given Decoder[PlanningCandidate] = deriveDecoder
