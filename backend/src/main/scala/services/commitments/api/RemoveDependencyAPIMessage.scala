package services.commitments.api

import cats.effect.IO
import services.commitments.objects.CommitmentId
import services.commitments.objects.apiTypes.SimpleOkResponse
import services.commitments.tables.dependency.DependencyTable
import services.commitments.utils.StatusSync
import services.system.api.APIMessage

import java.sql.Connection

final case class RemoveDependencyAPIMessage(
  commitmentId: CommitmentId,
  blockingCommitmentId: CommitmentId
) extends APIMessage[SimpleOkResponse]:

  override def plan(connection: Connection): IO[SimpleOkResponse] =
    for
      deleted <- DependencyTable.delete(connection, commitmentId, blockingCommitmentId)
      _ <- StatusSync.activateIfUnblocked(connection, commitmentId)
    yield SimpleOkResponse(ok = deleted)
