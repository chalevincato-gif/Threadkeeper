package services.commitments.utils

import cats.effect.IO
import cats.syntax.all.*
import services.commitments.objects.{CommitmentId, CommitmentRecord, CommitmentStatus}
import services.commitments.tables.commitment.CommitmentTable
import services.commitments.tables.dependency.DependencyTable
import services.commitments.tables.waitingitem.WaitingItemTable
import services.commitments.objects.WaitingStatus

import java.sql.Connection

object StatusSync:

  private[commitments] def finishWaitingIfReceived(connection: Connection, commitmentId: CommitmentId): IO[Unit] =
    CommitmentTable.findById(connection, commitmentId).flatMap {
      case Some(record) if record.status == CommitmentStatus.Waiting =>
        for
          items <- WaitingItemTable.listByCommitment(connection, commitmentId)
          _ <- if items.exists(_.status == WaitingStatus.Pending) then IO.unit
            else
              for
                _ <- CommitmentTable.updateStatus(connection, commitmentId, CommitmentStatus.Blocked)
                _ <- activateIfUnblocked(connection, commitmentId)
              yield ()
        yield ()
      case _ => IO.unit
    }

  private[commitments] def activateIfUnblocked(connection: Connection, commitmentId: CommitmentId): IO[Option[CommitmentRecord]] =
    CommitmentTable.findById(connection, commitmentId).flatMap {
      case Some(commitment) if commitment.status == CommitmentStatus.Blocked =>
        for
          blockers <- DependencyTable.listBlockersOf(connection, commitmentId)
          blockerRecords <- blockers.traverse(dependency =>
            CommitmentTable.findById(connection, dependency.blockingCommitmentId)
          )
          anyOpen = blockerRecords.flatten.exists(record => RiskRules.isOpen(record.status))
          result <-
            if anyOpen then IO.pure(Some(commitment))
            else CommitmentTable.updateStatus(connection, commitmentId, CommitmentStatus.Active)
        yield result
      case other => IO.pure(other)
    }

  private[commitments] def activateDependentsOf(connection: Connection, completedCommitmentId: CommitmentId): IO[Unit] =
    DependencyTable.listBlockedBy(connection, completedCommitmentId).flatMap { dependents =>
      dependents.traverse_(dependency => activateIfUnblocked(connection, dependency.commitmentId)).void
    }

  private[commitments] def blockDependentsOf(connection: Connection, reopenedCommitmentId: CommitmentId): IO[Unit] =
    DependencyTable.listBlockedBy(connection, reopenedCommitmentId).flatMap { dependents =>
      dependents.traverse_ { dependency =>
        CommitmentTable.findById(connection, dependency.commitmentId).flatMap {
          case Some(record) if record.status == CommitmentStatus.Active =>
            CommitmentTable.updateStatus(connection, record.id, CommitmentStatus.Blocked).void
          case _ => IO.unit
        }
      }
    }
