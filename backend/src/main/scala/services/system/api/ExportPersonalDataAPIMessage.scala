package services.system.api
import cats.effect.IO
import io.circe.Json
import services.commitments.tables.commitment.CommitmentTable
import services.commitments.tables.dependency.DependencyTable
import services.commitments.tables.waitingitem.WaitingItemTable
import services.schedule.tables.scheduleevent.ScheduleEventTable
import services.focus.tables.focussession.FocusSessionTable
import services.focus.tables.focussegment.FocusSegmentTable
import services.focus.tables.whatifcomparison.WhatIfComparisonTable
import services.insights.tables.frictionobstacle.FrictionObstacleTable
import java.sql.Connection
import services.commitments.tables.commitmentcompletion.CommitmentCompletionTable
import services.rewards.tables.rewardmilestone.RewardMilestoneTable
import services.rewards.tables.rewardchoice.RewardChoiceTable
import services.rewards.tables.rewardclaim.RewardClaimTable
final case class ExportPersonalDataAPIMessage() extends NoRequestMessage[Json]:
  def plan(connection: Connection): IO[Json] =
    for
      _ <- services.system.ownership.OwnedExport.requirePermit(connection)
      now <- IO.realTimeInstant
      commitments <- services.system.ownership.OwnedExport.table(connection,"commitments")
      dependencies <- services.system.ownership.OwnedExport.table(connection,"dependencies")
      waiting <- services.system.ownership.OwnedExport.table(connection,"waiting_items")
      schedule <- services.system.ownership.OwnedExport.table(connection,"schedule_events")
      exceptions <- services.system.ownership.OwnedExport.table(connection,"schedule_event_exceptions")
      sessions <- services.system.ownership.OwnedExport.table(connection,"focus_sessions")
      segments <- services.system.ownership.OwnedExport.table(connection,"focus_session_segments")
      comparisons <- services.system.ownership.OwnedExport.table(connection,"whatif_comparisons")
      obstacles <- services.system.ownership.OwnedExport.table(connection,"friction_obstacles")
      completionEvidence <- services.system.ownership.OwnedExport.table(connection,"commitment_completion_events")
      studyEvidence <- services.system.ownership.OwnedExport.table(connection,"commitment_study_events")
      milestones <- services.system.ownership.OwnedExport.table(connection,"reward_milestones")
      choices <- services.system.ownership.OwnedExport.table(connection,"reward_choices")
      claims <- services.system.ownership.OwnedExport.table(connection,"reward_claims")
      semesters <- services.system.ownership.OwnedExport.table(connection,"academic_semesters")
      courses <- services.system.ownership.OwnedExport.table(connection,"academic_courses")
      academicMilestones <- services.system.ownership.OwnedExport.table(connection,"academic_milestones")
    yield Json.obj("schemaVersion" -> Json.fromInt(2),"exportedAt" -> Json.fromString(now.toString),
      "semesters" -> semesters, "academicCourses" -> courses, "academicMilestones" -> academicMilestones,
      "commitmentCompletionEvents" -> completionEvidence, "commitmentStudyEvents" -> studyEvidence, "rewardMilestones" -> milestones,
      "rewardChoices" -> choices, "rewardClaims" -> claims,
      "rewardHistoryNote" -> Json.fromString("Completion evidence begins at migration 6; no historical backfill. Reopening does not revoke earned rewards. Pending evidence may not yet be reconciled."),
      "commitments" -> commitments,"dependencies" -> dependencies,"waitingRequests" -> waiting,
      "scheduleEvents" -> schedule,"scheduleExceptions" -> exceptions,"focusSessions" -> sessions,"focusSegments" -> segments,
      "whatIfComparisons" -> comparisons,"frictionObstacles" -> obstacles,
      "historyNote" -> Json.fromString("Waiting rows contain retained follow-up fields; no separate historical follow-up log exists."))

