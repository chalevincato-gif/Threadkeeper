package services.rewards.objects

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import services.commitments.objects.{CommitmentId, CommitmentCompletionId}
import services.commitments.objects.TimeCodecs.given
import java.time.Instant

final case class RewardMilestoneView(
  milestoneId: RewardMilestoneId,
  commitmentId: Option[CommitmentId],
  taskTitle: String,
  progress: RewardProgress,
  version: Int,
  createdAt: Instant,
  achievedAt: Option[Instant],
  archivedAt: Option[Instant],
  sourceDeleted: Boolean,
  completionEventId: Option[CommitmentCompletionId],
  choices: List[RewardChoiceRecord],
  criterion: String = "task_completed",
  claim: Option[RewardClaimRecord] = None
)

object RewardMilestoneView:
  given Encoder[RewardMilestoneView] = deriveEncoder
  given Decoder[RewardMilestoneView] = deriveDecoder
