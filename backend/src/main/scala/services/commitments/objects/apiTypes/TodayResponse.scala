package services.commitments.objects.apiTypes

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import services.commitments.objects.TimeCodecs.given
import services.commitments.objects.WaitingItemRecord

import java.time.LocalDate

final case class TodayResponse(
  today: LocalDate,
  overdueCommitments: List[CommitmentWithRisk],
  dueTodayActions: List[CommitmentWithRisk],
  deadlinesToday: List[CommitmentWithRisk],
  overdueFollowUps: List[WaitingItemRecord]
)

object TodayResponse:
  given Encoder[TodayResponse] = deriveEncoder[TodayResponse]
  given Decoder[TodayResponse] = deriveDecoder[TodayResponse]
