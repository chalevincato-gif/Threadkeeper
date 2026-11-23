package services.system
import cats.effect.{IO, IOApp}
import services.system.tables.migration.ScheduleMigrationTable
import services.schedule.tables.scheduleevent.ScheduleEventTableInitializer
/** Explicit command only. Ordinary Main never invokes this migration. */
object ApplyScheduleMigration extends IOApp.Simple:
  def run: IO[Unit] =
    IO.raiseUnless(sys.env.get("SCHEDULE_SCHEMA_ACTION").exists(Set("upgrade","fresh")))(new IllegalArgumentException("Set SCHEDULE_SCHEMA_ACTION=upgrade or fresh explicitly")) *>
      DatabaseSession.initialize.use(_ => DatabaseSession.withTransactionConnection { c =>
        for
          _ <- ScheduleMigrationTable.prepare(c)
          applied <- ScheduleMigrationTable.applied(c)
          _ <- if applied then IO.unit else ScheduleEventTableInitializer.initialize(c) *> ScheduleMigrationTable.record(c)
          _ <- IO.println("Schedule schema version 1 ready")
        yield ()
      })
