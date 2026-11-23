import cats.effect.{IO, IOApp, Resource}
import services.system.DatabaseConfig
import services.commitments.tables.commitment.CommitmentTableInitializer
import services.commitments.tables.dependency.DependencyTableInitializer
import services.commitments.tables.waitingitem.WaitingItemTableInitializer
import services.focus.tables.focussession.FocusSessionTableInitializer
import services.focus.tables.focussegment.FocusSegmentTableInitializer
import services.system.tables.migration.{ScheduleMigrationTable,EstimateMigrationTable,FocusMigrationTable}
import services.schedule.tables.scheduleevent.ScheduleEventTableInitializer
import java.sql.DriverManager
object FocusFreshSchemaCheck extends IOApp.Simple:
  def run: IO[Unit] = DatabaseConfig.default.flatMap { config =>
    IO.raiseUnless(config.port == 15432 && config.user == "threadkeeper_test")(new IllegalArgumentException("Isolated database required")) *>
    Resource.make(IO.blocking {
      val c = DriverManager.getConnection(config.url,config.user,config.password)
      c.setAutoCommit(false)
      c
    })(c => IO.blocking(c.rollback()).guarantee(IO.blocking(c.close()))).use { c =>
      Resource.fromAutoCloseable(IO.blocking(c.createStatement())).use(s =>
        IO.blocking(s.execute("create schema focus_fresh_20261104; set local search_path to focus_fresh_20261104"))) *>
      CommitmentTableInitializer.initialize(c) *> DependencyTableInitializer.initialize(c) *> WaitingItemTableInitializer.initialize(c) *>
      ScheduleEventTableInitializer.initialize(c) *> ScheduleMigrationTable.prepare(c) *> ScheduleMigrationTable.record(c) *>
      services.schedule.tables.scheduleexception.ScheduleExceptionTableInitializer.initialize(c) *>
      services.schedule.tables.scheduleexception.ScheduleExceptionTableInitializer.initialize(c) *>
      services.system.tables.migration.ScheduleExceptionMigrationTable.record(c) *>
      EstimateMigrationTable.upgrade(c) *> EstimateMigrationTable.upgrade(c) *>
      FocusSessionTableInitializer.initialize(c) *> FocusSegmentTableInitializer.initialize(c) *> FocusMigrationTable.record(c) *>
      services.focus.tables.focussegment.FocusSegmentTable.addWindowIndexes(c) *> services.system.tables.migration.FocusIndexMigrationTable.record(c) *>
      services.focus.tables.focussession.FocusSessionTable.addActiveIndex(c) *>
      services.focus.tables.focussegment.FocusSegmentTable.addWindowIndexes(c) *> services.system.tables.migration.FocusIndexMigrationTable.record(c) *>
      FocusSessionTableInitializer.initialize(c) *> FocusSegmentTableInitializer.initialize(c) *> FocusMigrationTable.record(c) *>
      IO.println("PASS fresh schema and repeated v2/v3/v4/v5 initialization in isolated search_path; schema rolled back")
    }
  }
