package services.commitments.objects

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import services.commitments.objects.TimeCodecs.given

import java.time.Instant

final case class CommitmentCompletionEvent(
  id: CommitmentCompletionId,
  commitmentId: Option[CommitmentId],
  sourceCommitmentId: CommitmentId,
  commitmentTitleSnapshot: String,
  completedAt: Instant
)

object CommitmentCompletionEvent:
  given Encoder[CommitmentCompletionEvent] = deriveEncoder
  given Decoder[CommitmentCompletionEvent] = deriveDecoder
