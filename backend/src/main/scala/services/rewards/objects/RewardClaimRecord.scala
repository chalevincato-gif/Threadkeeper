package services.rewards.objects
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import services.commitments.objects.CommitmentCompletionId
import services.commitments.objects.TimeCodecs.given
import java.time.Instant
final case class RewardClaimRecord(
  milestoneId: RewardMilestoneId,
  choiceId: RewardChoiceId,
  completionEventId: CommitmentCompletionId,
  requestId: RewardClaimRequestId,
  claimedAt: Instant
)
object RewardClaimRecord:
  given Encoder[RewardClaimRecord] = deriveEncoder
  given Decoder[RewardClaimRecord] = deriveDecoder
