package services.insights.api

import cats.effect.IO
import services.commitments.objects.CommitmentId
import services.insights.objects.apiTypes.FrictionObstacleListResponse
import services.insights.tables.frictionobstacle.FrictionObstacleTable
import services.system.api.APIMessage

import java.sql.Connection

final case class ListFrictionAPIMessage(
  commitmentId: Option[CommitmentId]
) extends APIMessage[FrictionObstacleListResponse]:

  override def plan(connection: Connection): IO[FrictionObstacleListResponse] =
    val obstacles = commitmentId match
      case Some(id) => FrictionObstacleTable.listByCommitment(connection, id)
      case None => FrictionObstacleTable.listAll(connection)
    obstacles.map(items => FrictionObstacleListResponse(items))
