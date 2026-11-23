package services.system
import cats.effect.{IO,IOApp}
import services.system.tables.migration.ScheduleMigrationTable
import services.focus.tables.focussegment.FocusSegmentTable
object ApplyFocusIndexMigration extends IOApp.Simple:
  def run: IO[Unit] = IO.raiseUnless(sys.env.get("FOCUS_INDEX_ACTION").contains("upgrade"))(new IllegalArgumentException("Set FOCUS_INDEX_ACTION=upgrade explicitly")) *>
    DatabaseSession.initialize.use(_ => DatabaseSession.withTransactionConnection(c => ScheduleMigrationTable.prepare(c) *> FocusSegmentTable.addWindowIndexes(c) *> services.focus.tables.focussession.FocusSessionTable.addActiveIndex(c) *> services.system.tables.migration.FocusIndexMigrationTable.record(c)))
