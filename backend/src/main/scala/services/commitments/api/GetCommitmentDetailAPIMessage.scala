package services.commitments.api

import cats.effect.IO
import cats.syntax.all.*
import services.commitments.objects.{CommitmentId, CommitmentRecord, WaitingStatus}
import services.commitments.objects.apiTypes.CommitmentDetailResponse
import services.commitments.tables.commitment.CommitmentTable
import services.commitments.tables.dependency.DependencyTable
import services.commitments.tables.waitingitem.WaitingItemTable
import services.commitments.utils.RiskRules
import services.system.HttpError
import services.system.api.APIMessage

import java.sql.Connection
import java.time.LocalDate

final case class GetCommitmentDetailAPIMessage(
  id: CommitmentId
) extends APIMessage[CommitmentDetailResponse]:

  override def plan(connection: Connection): IO[CommitmentDetailResponse] =
    for
      found <- CommitmentTable.findById(connection, id)
      commitment <- found match
        case Some(record) => IO.pure(record)
        case None => IO.raiseError(HttpError.NotFound("Commitment not found."))
      blockerDeps <- DependencyTable.listBlockersOf(connection, id)
      blockedBy <- blockerDeps.flatTraverse(dependency =>
        CommitmentTable.findById(connection, dependency.blockingCommitmentId).map(_.toList)
      )
      blockingDeps <- DependencyTable.listBlockedBy(connection, id)
      blocking <- blockingDeps.flatTraverse(dependency =>
        CommitmentTable.findById(connection, dependency.commitmentId).map(_.toList)
      )
      waitingItems <- WaitingItemTable.listByCommitment(connection, id)
      today <- IO(LocalDate.now())
      unresolvedBlockers = blockedBy.filter(blocker => RiskRules.isOpen(blocker.status))
      pendingWaiting = waitingItems.filter(_.status == WaitingStatus.Pending)
      risk = RiskRules.assess(commitment, unresolvedBlockers, pendingWaiting, today)
    yield CommitmentDetailResponse(
      commitment = commitment,
      risk = risk,
      blockedBy = blockedBy,
      blocking = blocking,
      waitingItems = waitingItems
    )
