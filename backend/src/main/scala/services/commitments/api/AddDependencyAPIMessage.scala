package services.commitments.api

import cats.effect.IO
import services.commitments.objects.{CommitmentId, CommitmentStatus}
import services.commitments.objects.apiTypes.SimpleOkResponse
import services.commitments.tables.commitment.CommitmentTable
import services.commitments.tables.dependency.DependencyTable
import services.commitments.utils.{DependencyGraph, RiskRules}
import services.system.HttpError
import services.system.api.APIMessage

import java.sql.Connection

final case class AddDependencyAPIMessage(
  commitmentId: CommitmentId,
  blockingCommitmentId: CommitmentId
) extends APIMessage[SimpleOkResponse]:

  override def plan(connection: Connection): IO[SimpleOkResponse] =
    for
      _ <-
        if commitmentId == blockingCommitmentId then
          IO.raiseError(HttpError.BadRequest("A commitment cannot depend on itself."))
        else IO.unit
      commitment <- CommitmentTable.findById(connection, commitmentId)
      _ <- commitment match
        case Some(_) => IO.unit
        case None => IO.raiseError(HttpError.NotFound("Commitment not found."))
      blocker <- CommitmentTable.findById(connection, blockingCommitmentId)
      _ <- blocker match
        case Some(_) => IO.unit
        case None => IO.raiseError(HttpError.NotFound("Blocking commitment not found."))
      existing <- DependencyTable.listAll(connection)
      _ <-
        if DependencyGraph.createsCycle(existing, commitmentId, blockingCommitmentId) then
          IO.raiseError(HttpError.Conflict("This dependency would create a cycle."))
        else IO.unit
      _ <- DependencyTable.insert(connection, commitmentId, blockingCommitmentId)
      _ <- (commitment, blocker) match
        case (Some(target), Some(blockerRecord))
          if target.status == CommitmentStatus.Active && RiskRules.isOpen(blockerRecord.status) =>
          CommitmentTable.updateStatus(connection, commitmentId, CommitmentStatus.Blocked).void
        case _ => IO.unit
    yield SimpleOkResponse(ok = true)
