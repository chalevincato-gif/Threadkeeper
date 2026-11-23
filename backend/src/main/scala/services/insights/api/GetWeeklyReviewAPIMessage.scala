package services.insights.api

import cats.effect.IO
import cats.syntax.all.*
import services.commitments.api.ListCommitmentsAPIMessage
import services.commitments.objects.{CommitmentStatus, RiskLevel}
import services.commitments.tables.waitingitem.WaitingItemTable
import services.focus.tables.whatifcomparison.WhatIfComparisonTable
import services.insights.objects.apiTypes.WeeklyReviewResponse
import services.insights.tables.frictionobstacle.FrictionObstacleTable
import services.insights.utils.WeeklyReviewRules
import services.system.api.APIMessage
import services.system.HttpError

import java.sql.Connection
import java.time.{Instant, LocalDate, ZoneId}

final case class GetWeeklyReviewAPIMessage(zoneId: Option[String] = None) extends APIMessage[WeeklyReviewResponse]:

  override def plan(connection: Connection): IO[WeeklyReviewResponse] =
    for
      _ <- IO.raiseUnless(ZoneId.getAvailableZoneIds.contains(zoneId.getOrElse("Asia/Shanghai")))(HttpError.BadRequest("Invalid timezone"))
      zone <- IO(ZoneId.of(zoneId.getOrElse("Asia/Shanghai"))).adaptError { case _ => HttpError.BadRequest("Invalid timezone") }
      now <- IO.realTimeInstant
      today = now.atZone(zone).toLocalDate
      commitmentsResponse <- ListCommitmentsAPIMessage("",Some(today)).plan(connection)
      pendingWaiting <- WaitingItemTable.listPending(connection)
      obstacles <- FrictionObstacleTable.listAll(connection)
      comparisons <- WhatIfComparisonTable.listAll(connection)
      completions <- services.commitments.tables.commitmentcompletion.CommitmentCompletionTable.list(connection)
    yield
      val views = commitmentsResponse.commitments
      val weekStart = today.minusDays(6)
      val startInstant = weekStart.atStartOfDay(zone).toInstant
      val endInstant = today.plusDays(1).atStartOfDay(zone).toInstant
      def inRange(moment: Instant): Boolean =
        !moment.isBefore(startInstant) && moment.isBefore(endInstant)

      val open = views.filter(view => CommitmentStatus.isOpen(view.commitment.status))
      // Closed commitments always carry RiskLevel.Low from the commitments service,
      // so filtering by level reuses its risk computation without duplicating it.
      val atRisk = views.filter(view => view.risk.level != RiskLevel.Low)
      val overdueFollowUps = pendingWaiting.count(item => item.followUpDate.isBefore(today))
      val commitmentsCompleted = completions.filter(c=>inRange(c.completedAt) && !c.completedAt.isAfter(now)).map(_.sourceCommitmentId).distinct.size
      val atRiskWithoutPlanB = atRisk.filter(view => view.commitment.planB.trim.isEmpty)
      WeeklyReviewResponse(
        weekStart = weekStart,
        weekEnd = today,
        commitmentsCreated = views.count(view => inRange(view.commitment.createdAt)),
        commitmentsCompleted = commitmentsCompleted,
        atRiskNow = atRisk.size,
        overdueFollowUps = overdueFollowUps,
        obstaclesRecorded = obstacles.count(obstacle => inRange(obstacle.createdAt)),
        planBFilled = open.count(view => view.commitment.planB.trim.nonEmpty),
        whatIfComparisons = comparisons.count(comparison => inRange(comparison.createdAt)),
        reviewPrompts = WeeklyReviewRules.buildReviewPrompts(atRisk, overdueFollowUps, atRiskWithoutPlanB)
      )
