package services.system

import cats.effect.{IO, IOApp}
import services.system.tables.migration.{EstimateMigrationTable, ScheduleMigrationTable}

/** Explicit additive version 2 migration; never invoked by Main. */
object ApplyEstimateMigration extends IOApp.Simple:
  def run: IO[Unit] =
    IO.raiseUnless(sys.env.get("ESTIMATE_SCHEMA_ACTION").contains("upgrade"))(
      new IllegalArgumentException("Set ESTIMATE_SCHEMA_ACTION=upgrade explicitly")) *>
      DatabaseSession.initialize.use(_ => DatabaseSession.withTransactionConnection { c =>
        ScheduleMigrationTable.prepare(c) *> EstimateMigrationTable.upgrade(c) *>
          IO.println("Commitment estimate schema version 2 ready")
      })
