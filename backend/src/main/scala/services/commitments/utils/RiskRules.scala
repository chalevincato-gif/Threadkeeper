package services.commitments.utils

import services.commitments.objects.{CommitmentRecord, CommitmentStatus, RiskLevel, WaitingItemRecord, WaitingStatus}
import services.commitments.objects.apiTypes.RiskReport

import java.time.LocalDate
import java.time.temporal.ChronoUnit

object RiskRules:

  private val HighDeadlineDays = 3L
  private val MediumDeadlineDays = 7L

  private[commitments] def isOpen(status: CommitmentStatus): Boolean =
    CommitmentStatus.isOpen(status)

  private[commitments] def assess(
    commitment: CommitmentRecord,
    unresolvedBlockers: List[CommitmentRecord],
    pendingWaitingItems: List[WaitingItemRecord],
    today: LocalDate
  ): RiskReport =
    if !isOpen(commitment.status) then RiskReport(RiskLevel.Low, Nil, "")
    else
      val deadlineReasons = commitment.deadline match
        case None => List.empty[(RiskLevel, String)]
        case Some(deadline) =>
          val daysLeft = ChronoUnit.DAYS.between(today, deadline)
          if daysLeft < 0 then
            List(RiskLevel.High -> s"Deadline passed ${-daysLeft} day(s) ago ($deadline).")
          else if daysLeft <= HighDeadlineDays then
            List(RiskLevel.High -> s"Deadline is in $daysLeft day(s) ($deadline).")
          else if daysLeft <= MediumDeadlineDays then
            List(RiskLevel.Medium -> s"Deadline is in $daysLeft day(s) ($deadline).")
          else Nil

      val blockerReasons =
        if unresolvedBlockers.isEmpty then Nil
        else
          val names = unresolvedBlockers.map(_.title).mkString(", ")
          val nearDeadline = commitment.deadline.exists(deadline =>
            ChronoUnit.DAYS.between(today, deadline) <= MediumDeadlineDays
          )
          val level = if nearDeadline then RiskLevel.High else RiskLevel.Medium
          List(level -> s"Blocked by ${unresolvedBlockers.size} unfinished commitment(s): $names.")

      val overdueFollowUps = pendingWaitingItems.filter(item =>
        item.status == WaitingStatus.Pending && item.followUpDate.isBefore(today)
      )
      val followUpReasons =
        if overdueFollowUps.isEmpty then Nil
        else
          overdueFollowUps.map { item =>
            val days = ChronoUnit.DAYS.between(item.followUpDate, today)
            RiskLevel.Medium -> s"Follow-up with ${item.personOrOrganization} is $days day(s) overdue (expected: ${item.expectedDescription})."
          }

      val nextActionReasons =
        if commitment.nextAction.trim.isEmpty then
          List(RiskLevel.Medium -> "No next action defined; decide the smallest concrete step.")
        else Nil

      val allReasons = deadlineReasons ++ blockerReasons ++ followUpReasons ++ nextActionReasons
      val level = allReasons.map((l, _) => l).maxByOption(RiskLevel.rank).getOrElse(RiskLevel.Low)
      RiskReport(
        level,
        allReasons.map((_, reason) => reason),
        recommendNextAction(commitment, unresolvedBlockers, overdueFollowUps, level, today)
      )

  private def recommendNextAction(
    commitment: CommitmentRecord,
    unresolvedBlockers: List[CommitmentRecord],
    overdueFollowUps: List[WaitingItemRecord],
    level: RiskLevel,
    today: LocalDate
  ): String =
    val earliestOverdueFollowUp = overdueFollowUps.sortBy(_.followUpDate).headOption
    val deadlineDaysLeft = commitment.deadline.map(deadline => ChronoUnit.DAYS.between(today, deadline))
    val nextAction = commitment.nextAction.trim

    earliestOverdueFollowUp match
      case Some(item) =>
        val days = ChronoUnit.DAYS.between(item.followUpDate, today)
        s"Follow up with ${item.personOrOrganization} today ($days day(s) overdue)."
      case None if unresolvedBlockers.nonEmpty && deadlineDaysLeft.exists(_ <= HighDeadlineDays) =>
        s"""Unblock: finish "${unresolvedBlockers.head.title}" first."""
      case None if unresolvedBlockers.nonEmpty =>
        s"""Unblock: start "${unresolvedBlockers.head.title}" today."""
      case None if deadlineDaysLeft.exists(_ <= HighDeadlineDays) =>
        val action = if nextAction.isEmpty then commitment.title else nextAction
        s"Do now: $action"
      case None if nextAction.isEmpty =>
        s"""Define the smallest next step for "${commitment.title}"."""
      case None if nextAction.nonEmpty && RiskLevel.rank(level) > RiskLevel.rank(RiskLevel.Low) =>
        s"Next: $nextAction"
      case None =>
        ""
