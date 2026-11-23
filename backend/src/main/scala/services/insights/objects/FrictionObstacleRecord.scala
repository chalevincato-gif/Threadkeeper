package services.insights.objects

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import services.commitments.objects.CommitmentId
import services.insights.objects.TimeCodecs.given

import java.time.Instant

final case class FrictionObstacleRecord(
  id: FrictionObstacleId,
  commitmentId: Option[CommitmentId],
  category: FrictionCategory,
  description: String,
  impact: FrictionImpact,
  resolved: Boolean,
  createdAt: Instant
)

object FrictionObstacleRecord:
  given Encoder[FrictionObstacleRecord] = deriveEncoder[FrictionObstacleRecord]
  given Decoder[FrictionObstacleRecord] = deriveDecoder[FrictionObstacleRecord]
