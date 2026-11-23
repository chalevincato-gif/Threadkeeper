package services.commitments.api

import cats.effect.IO
import services.commitments.objects.apiTypes.TodayResponse
import services.commitments.tables.commitment.CommitmentTable
import services.commitments.tables.waitingitem.WaitingItemTable
import services.commitments.utils.{CommitmentViews, RiskRules}
import services.system.api.NoRequestMessage

import java.sql.Connection
import java.time.LocalDate

final case class GetTodayAPIMessage() extends NoRequestMessage[TodayResponse]:

  override def plan(connection: Connection): IO[TodayResponse] =
    for
      all <- CommitmentTable.list(connection, "")
      views <- CommitmentViews.withRisk(connection, all)
      pendingWaiting <- WaitingItemTable.listPending(connection)
      today <- IO(LocalDate.now())
    yield
      val open = views.filter(view => RiskRules.isOpen(view.commitment.status))
      val overdueCommitments = open
        .filter(view => view.commitment.deadline.exists(_.isBefore(today)))
        .sortBy(view => view.commitment.deadline.map(_.toEpochDay).getOrElse(Long.MaxValue))
      val dueTodayActions = open
        .filter(view => view.commitment.nextActionDate.contains(today))
        .sortBy(_.commitment.title)
      val deadlinesToday = open
        .filter(view => view.commitment.deadline.contains(today))
        .sortBy(_.commitment.title)
      val overdueFollowUps = pendingWaiting
        .filter(item => item.followUpDate.isBefore(today))
        .sortBy(_.followUpDate.toEpochDay)
      TodayResponse(
        today = today,
        overdueCommitments = overdueCommitments,
        dueTodayActions = dueTodayActions,
        deadlinesToday = deadlinesToday,
        overdueFollowUps = overdueFollowUps
      )
