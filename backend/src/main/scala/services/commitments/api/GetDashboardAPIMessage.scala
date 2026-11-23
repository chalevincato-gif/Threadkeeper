package services.commitments.api

import cats.effect.IO
import services.commitments.objects.RiskLevel
import services.commitments.objects.apiTypes.DashboardResponse
import services.commitments.tables.commitment.CommitmentTable
import services.commitments.tables.waitingitem.WaitingItemTable
import services.commitments.utils.{CommitmentViews, RiskRules}
import services.system.api.NoRequestMessage

import java.sql.Connection
import java.time.LocalDate

final case class GetDashboardAPIMessage() extends NoRequestMessage[DashboardResponse]:

  override def plan(connection: Connection): IO[DashboardResponse] =
    for
      all <- CommitmentTable.list(connection, "")
      views <- CommitmentViews.withRisk(connection, all)
      pendingWaiting <- WaitingItemTable.listPending(connection)
      today <- IO(LocalDate.now())
      open = views.filter(view => RiskRules.isOpen(view.commitment.status))
      atRisk = open
        .filter(view => view.risk.level != RiskLevel.Low)
        .sortBy(view => -RiskLevel.rank(view.risk.level))
      overdueFollowUps = pendingWaiting.filter(_.followUpDate.isBefore(today))
      upcoming = open
        .filter(view => view.commitment.deadline.exists(deadline => !deadline.isBefore(today)))
        .sortBy(view => view.commitment.deadline.map(_.toEpochDay).getOrElse(Long.MaxValue))
        .take(5)
    yield DashboardResponse(
      activeCount = open.size,
      atRiskCount = atRisk.size,
      atRisk = atRisk.take(6),
      overdueFollowUps = overdueFollowUps,
      upcoming = upcoming
    )
