package services.commitments.objects.apiTypes

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import services.commitments.objects.{CommitmentId, RiskLevel, TimelineEntryKind}
import services.commitments.objects.TimeCodecs.given

import java.time.LocalDate

final case class TimelineEntry(
  date: LocalDate,
  kind: TimelineEntryKind,
  commitmentId: CommitmentId,
  commitmentTitle: String,
  detail: String,
  riskLevel: RiskLevel
)

object TimelineEntry:
  given Encoder[TimelineEntry] = deriveEncoder[TimelineEntry]
  given Decoder[TimelineEntry] = deriveDecoder[TimelineEntry]
