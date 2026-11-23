package services.insights.api

import cats.effect.IO
import services.commitments.objects.CommitmentId
import services.commitments.tables.commitment.CommitmentTable
import services.insights.objects.{FrictionCategory, FrictionImpact, FrictionObstacleRecord}
import services.insights.tables.frictionobstacle.FrictionObstacleTable
import services.system.HttpError
import services.system.api.APIMessage

import java.sql.Connection

final case class CreateFrictionAPIMessage(
  commitmentId: Option[CommitmentId],
  category: FrictionCategory,
  description: String,
  impact: FrictionImpact
) extends APIMessage[FrictionObstacleRecord]:

  override def plan(connection: Connection): IO[FrictionObstacleRecord] =
    for
      clean <- validate
      _ <- commitmentId match
        case Some(id) =>
          CommitmentTable.findById(connection, id).flatMap {
            case Some(_) => IO.unit
            case None => IO.raiseError(HttpError.NotFound("Commitment not found."))
          }
        case None => IO.unit
      created <- FrictionObstacleTable.insert(connection, commitmentId, category, clean, impact)
    yield created

  private def validate: IO[String] =
    val clean = description.trim
    if clean.isEmpty then IO.raiseError(HttpError.BadRequest("Description is required."))
    else IO.pure(clean)
