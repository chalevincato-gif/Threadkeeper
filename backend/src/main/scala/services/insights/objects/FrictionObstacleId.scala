package services.insights.objects

import io.circe.{Decoder, Encoder}

import java.util.UUID

final case class FrictionObstacleId(value: UUID)

object FrictionObstacleId:
  given Encoder[FrictionObstacleId] = Encoder.encodeUUID.contramap(_.value)
  given Decoder[FrictionObstacleId] = Decoder.decodeUUID.map(FrictionObstacleId.apply)
