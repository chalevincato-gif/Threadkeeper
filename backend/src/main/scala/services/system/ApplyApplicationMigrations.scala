package services.system

import cats.effect.{IO, IOApp}
import services.commitments.tables.commitment.CommitmentTableInitializer
import services.commitments.tables.dependency.DependencyTableInitializer
import services.commitments.tables.waitingitem.WaitingItemTableInitializer
import services.insights.tables.frictionobstacle.FrictionObstacleTableInitializer
import services.focus.tables.whatifcomparison.WhatIfComparisonTableInitializer
import services.focus.tables.focussession.{FocusSessionTable, FocusSessionTableInitializer}
import services.focus.tables.focussegment.{FocusSegmentTable, FocusSegmentTableInitializer}
import services.schedule.tables.scheduleevent.ScheduleEventTableInitializer
import services.schedule.tables.scheduleexception.ScheduleExceptionTableInitializer
import services.system.tables.migration.*
import java.sql.Connection

/** Explicit, additive upgrade of the configured database. Main never runs migrations. */
object ApplyApplicationMigrations extends IOApp.Simple:
  def run: IO[Unit] =
    services.system.auth.AuthConfig.load *> IO.raiseUnless(sys.env.get("APPLICATION_SCHEMA_ACTION").contains("upgrade"))(
      new IllegalArgumentException("Set APPLICATION_SCHEMA_ACTION=upgrade explicitly")) *>
      DatabaseSession.initialize.use(_ => DatabaseSession.withTransactionConnection(c => upgrade(c) *>
        services.system.ownership.OwnershipSchema.grantRuntime(c,sys.env.getOrElse("APP_RUNTIME_ROLE",throw new IllegalArgumentException("APP_RUNTIME_ROLE required"))))) *>
      IO.println("Application schema 11 ready; no legacy records imported")

  private[system] def upgrade(connection: Connection): IO[Unit] =
    services.system.ownership.OwnershipSchema.applied(connection).flatMap(done =>
      if done then services.system.ownership.OwnershipSchema.verifySchema(connection)
      else legacyUpgrade(connection) *> services.system.ownership.OwnershipSchema.upgrade(connection))

  private[system] def legacyUpgrade(connection: Connection): IO[Unit] =
        for
          _ <- ScheduleMigrationTable.prepare(connection)
          _ <- CommitmentTableInitializer.initialize(connection)
          _ <- DependencyTableInitializer.initialize(connection)
          _ <- WaitingItemTableInitializer.initialize(connection)
          _ <- FrictionObstacleTableInitializer.initialize(connection)
          _ <- WhatIfComparisonTableInitializer.initialize(connection)
          _ <- ScheduleEventTableInitializer.initialize(connection)
          scheduleApplied <- ScheduleMigrationTable.applied(connection)
          _ <- if scheduleApplied then IO.unit else ScheduleMigrationTable.record(connection)
          _ <- EstimateMigrationTable.upgrade(connection)
          _ <- FocusSessionTableInitializer.initialize(connection)
          _ <- FocusSegmentTableInitializer.initialize(connection)
          _ <- FocusMigrationTable.record(connection)
          _ <- FocusSegmentTable.addWindowIndexes(connection)
          _ <- FocusSessionTable.addActiveIndex(connection)
          _ <- FocusIndexMigrationTable.record(connection)
          _ <- ScheduleExceptionTableInitializer.initialize(connection)
          _ <- ScheduleExceptionMigrationTable.record(connection)
          _ <- CommitmentCompletionMigrationTable.upgrade(connection)
          _ <- RewardMilestonesMigrationTable.upgrade(connection)
          _ <- RewardClaimsMigrationTable.upgrade(connection)
          _ <- AcademicsMigrationTable.upgrade(connection)
          _ <- StudyEvidenceMigrationTable.upgrade(connection)
        yield ()
