package services.commitments.objects
import io.circe.{Decoder,Encoder}
import io.circe.generic.semiauto.*
import services.commitments.objects.TimeCodecs.given
import java.time.Instant
final case class CommitmentStudyEvent(eventKey: String,commitmentId: Option[CommitmentId],sourceCommitmentId: CommitmentId,before: StudyTaskSnapshot,after: StudyTaskSnapshot,recordedAt: Instant)
object CommitmentStudyEvent:
  given Encoder[CommitmentStudyEvent] = deriveEncoder
  given Decoder[CommitmentStudyEvent] = deriveDecoder
