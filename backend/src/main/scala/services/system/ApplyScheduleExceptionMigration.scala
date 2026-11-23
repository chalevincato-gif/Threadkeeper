package services.system
import cats.effect.{IO,IOApp}
import services.system.tables.migration.{ScheduleMigrationTable,ScheduleExceptionMigrationTable}
import services.schedule.tables.scheduleexception.ScheduleExceptionTableInitializer
object ApplyScheduleExceptionMigration extends IOApp.Simple:
  def run: IO[Unit] = IO.raiseUnless(sys.env.get("SCHEDULE_EXCEPTION_ACTION").contains("upgrade"))(new IllegalArgumentException("Set SCHEDULE_EXCEPTION_ACTION=upgrade explicitly")) *>
    DatabaseSession.initialize.use(_ => DatabaseSession.withTransactionConnection(c => ScheduleMigrationTable.prepare(c) *> ScheduleExceptionTableInitializer.initialize(c) *> ScheduleExceptionMigrationTable.record(c)))
