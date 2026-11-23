package services.system

import cats.effect.{IO, IOApp}
import services.focus.tables.focussession.FocusSessionTableInitializer
import services.focus.tables.focussegment.FocusSegmentTableInitializer
import services.system.tables.migration.{EstimateMigrationTable, FocusMigrationTable, ScheduleMigrationTable}
import services.commitments.tables.commitment.CommitmentTableInitializer
import services.commitments.tables.dependency.DependencyTableInitializer
import services.commitments.tables.waitingitem.WaitingItemTableInitializer
import services.insights.tables.frictionobstacle.FrictionObstacleTableInitializer
import services.focus.tables.whatifcomparison.WhatIfComparisonTableInitializer
import services.schedule.tables.scheduleevent.ScheduleEventTableInitializer

/** Explicit additive migration. Never called from ordinary backend startup. */
object ApplyFocusMigration extends IOApp.Simple:
  def run: IO[Unit] =
    IO.raiseUnless(sys.env.get("FOCUS_SCHEMA_ACTION").exists(Set("upgrade","fresh")))(
      new IllegalArgumentException("Set FOCUS_SCHEMA_ACTION=upgrade or fresh explicitly")) *>
      DatabaseSession.initialize.use(_ => DatabaseSession.withTransactionConnection { c =>
        (if sys.env.get("FOCUS_SCHEMA_ACTION").contains("fresh") then
          CommitmentTableInitializer.initialize(c) *> DependencyTableInitializer.initialize(c) *>
            WaitingItemTableInitializer.initialize(c) *> FrictionObstacleTableInitializer.initialize(c) *>
            WhatIfComparisonTableInitializer.initialize(c) *> ScheduleEventTableInitializer.initialize(c)
        else IO.unit) *>
        ScheduleMigrationTable.prepare(c) *>
          ScheduleMigrationTable.applied(c).flatMap(applied => if applied then IO.unit else ScheduleEventTableInitializer.initialize(c) *> ScheduleMigrationTable.record(c)) *>
          EstimateMigrationTable.upgrade(c) *>
          FocusSessionTableInitializer.initialize(c) *> FocusSegmentTableInitializer.initialize(c) *>
          FocusMigrationTable.record(c) *> IO.println("Focus schema version 3 ready")
      })
