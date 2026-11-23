package services.rewards.objects

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import io.circe.Json
import services.commitments.objects.{CommitmentId, CommitmentCompletionId}
import services.commitments.objects.TimeCodecs.given
import java.time.Instant

final case class RewardMilestoneRecord(
  milestoneId: RewardMilestoneId,
  commitmentId: Option[CommitmentId],
  sourceCommitmentId: CommitmentId,
  taskTitleSnapshot: String,
  baselineCompletionEventId: Option[CommitmentCompletionId],
  completionEventId: Option[CommitmentCompletionId],
  achievedAt: Option[Instant],
  archivedAt: Option[Instant],
  createdAt: Instant,
  version: Int,
  creationRequest: Json
)

object RewardMilestoneRecord:
  given Encoder[RewardMilestoneRecord] = deriveEncoder
  given Decoder[RewardMilestoneRecord] = deriveDecoder
