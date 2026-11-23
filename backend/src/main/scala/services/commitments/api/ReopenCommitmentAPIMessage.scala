package services.commitments.api

import cats.effect.IO
import services.commitments.objects.{CommitmentId, CommitmentRecord, CommitmentStatus}
import services.commitments.tables.commitment.CommitmentTable
import services.commitments.utils.StatusSync
import services.system.HttpError
import services.system.api.APIMessage

import java.sql.Connection

final case class ReopenCommitmentAPIMessage(
  id: CommitmentId
) extends APIMessage[CommitmentRecord]:

  override def plan(connection: Connection): IO[CommitmentRecord] =
    for
      updated <- CommitmentTable.updateStatus(connection, id, CommitmentStatus.Active)
      result <- updated match
        case Some(record) => IO.pure(record)
        case None => IO.raiseError(HttpError.NotFound("Commitment not found."))
      _ <- StatusSync.blockDependentsOf(connection, id)
    yield result
