package services.commitments.utils

import cats.effect.IO
import services.commitments.objects.{CommitmentId, CommitmentRecord}
import services.commitments.objects.apiTypes.CommitmentWithRisk
import services.commitments.tables.commitment.CommitmentTable
import services.commitments.tables.dependency.DependencyTable
import services.commitments.tables.waitingitem.WaitingItemTable

import java.sql.Connection
import java.time.LocalDate

object CommitmentViews:

  private[commitments] def withRisk(connection: Connection, commitments: List[CommitmentRecord], assessmentDate: Option[LocalDate] = None): IO[List[CommitmentWithRisk]] =
    for
      all <- CommitmentTable.list(connection, "")
      dependencies <- DependencyTable.listAll(connection)
      pendingWaiting <- WaitingItemTable.listPending(connection)
      today <- IO(assessmentDate.getOrElse(LocalDate.now()))
    yield
      val byId = all.map(commitment => commitment.id -> commitment).toMap
      val dependenciesByCommitment = dependencies.groupBy(_.commitmentId)
      val waitingByCommitment = pendingWaiting.groupBy(_.commitmentId)
      commitments.map { commitment =>
        val blockers = dependenciesByCommitment
          .getOrElse(commitment.id, Nil)
          .flatMap(dependency => byId.get(dependency.blockingCommitmentId))
        val unresolvedBlockers = blockers.filter(blocker => RiskRules.isOpen(blocker.status))
        val waitingItems = waitingByCommitment.getOrElse(commitment.id, Nil)
        CommitmentWithRisk(
          commitment = commitment,
          risk = RiskRules.assess(commitment, unresolvedBlockers, waitingItems, today),
          blockerTitles = blockers.map(_.title)
        )
      }
