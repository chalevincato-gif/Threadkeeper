package services.insights.objects.apiTypes

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import services.insights.objects.TimeCodecs.given

import java.time.LocalDate

final case class WeeklyReviewResponse(
  weekStart: LocalDate,
  weekEnd: LocalDate,
  commitmentsCreated: Int,
  commitmentsCompleted: Int,
  atRiskNow: Int,
  overdueFollowUps: Int,
  obstaclesRecorded: Int,
  planBFilled: Int,
  whatIfComparisons: Int,
  reviewPrompts: List[String]
)

object WeeklyReviewResponse:
  given Encoder[WeeklyReviewResponse] = deriveEncoder[WeeklyReviewResponse]
  given Decoder[WeeklyReviewResponse] = deriveDecoder[WeeklyReviewResponse]
