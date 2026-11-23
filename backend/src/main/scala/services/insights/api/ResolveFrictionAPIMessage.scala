package services.insights.api

import cats.effect.IO
import services.insights.objects.{FrictionObstacleId, FrictionObstacleRecord}
import services.insights.tables.frictionobstacle.FrictionObstacleTable
import services.system.HttpError
import services.system.api.APIMessage

import java.sql.Connection

final case class ResolveFrictionAPIMessage(
  id: FrictionObstacleId
) extends APIMessage[FrictionObstacleRecord]:

  override def plan(connection: Connection): IO[FrictionObstacleRecord] =
    FrictionObstacleTable.resolve(connection, id).flatMap {
      case Some(record) => IO.pure(record)
      case None => IO.raiseError(HttpError.NotFound("Friction obstacle not found."))
    }
