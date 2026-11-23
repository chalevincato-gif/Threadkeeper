package services.insights.objects.apiTypes

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import services.insights.objects.FrictionObstacleRecord

final case class FrictionObstacleListResponse(obstacles: List[FrictionObstacleRecord])

object FrictionObstacleListResponse:
  given Encoder[FrictionObstacleListResponse] = deriveEncoder[FrictionObstacleListResponse]
  given Decoder[FrictionObstacleListResponse] = deriveDecoder[FrictionObstacleListResponse]
