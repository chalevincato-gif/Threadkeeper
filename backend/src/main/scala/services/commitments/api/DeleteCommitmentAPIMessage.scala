package services.commitments.api

import cats.effect.IO
import services.commitments.objects.CommitmentId
import services.commitments.objects.apiTypes.DeleteCommitmentResponse
import services.commitments.tables.commitment.CommitmentTable
import services.system.HttpError
import services.system.api.APIMessage

import java.sql.Connection

final case class DeleteCommitmentAPIMessage(
  id: CommitmentId
) extends APIMessage[DeleteCommitmentResponse]:

  override def plan(connection: Connection): IO[DeleteCommitmentResponse] =
    for
      deleted <- CommitmentTable.delete(connection, id)
      result <-
        if deleted then IO.pure(DeleteCommitmentResponse(deleted = true))
        else IO.raiseError(HttpError.NotFound("Commitment not found."))
    yield result
