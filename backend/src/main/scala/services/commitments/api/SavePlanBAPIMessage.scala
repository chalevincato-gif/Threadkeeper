package services.commitments.api

import cats.effect.IO
import services.commitments.objects.{CommitmentId, CommitmentRecord}
import services.commitments.tables.commitment.CommitmentTable
import services.system.HttpError
import services.system.api.APIMessage

import java.sql.Connection

final case class SavePlanBAPIMessage(
  id: CommitmentId,
  planB: String
) extends APIMessage[CommitmentRecord]:

  override def plan(connection: Connection): IO[CommitmentRecord] =
    val clean = planB.trim
    if clean.length > 500 then
      IO.raiseError(HttpError.BadRequest("Plan B must be 500 characters or fewer."))
    else
      CommitmentTable.updatePlanB(connection, id, clean).flatMap {
        case Some(record) => IO.pure(record)
        case None => IO.raiseError(HttpError.NotFound("Commitment not found."))
      }
