package services.academics
import cats.effect.{IO,IOApp}
import services.system.{DatabaseSession}
import services.system.tables.migration.{AcademicsMigrationTable,ScheduleMigrationTable,RewardClaimsMigrationTable}
object SemesterMigrationCheck extends IOApp.Simple:
  def run: IO[Unit] = AcademicTestSupport.isolated(
    AcademicTestSupport.rollback(c=>for
      old <- RewardClaimsMigrationTable.applied(c)
      added <- AcademicsMigrationTable.applied(c)
      _ <- AcademicTestSupport.check(old && !added,"isolated version 8 required before migration")
      _ <- ScheduleMigrationTable.prepare(c)
      _ <- AcademicsMigrationTable.upgrade(c)
      _ <- AcademicsMigrationTable.upgrade(c)
      done <- AcademicsMigrationTable.applied(c)
      _ <- AcademicTestSupport.check(done,"migration 9 installation and rerun")
    yield ()) *> DatabaseSession.withTransactionConnection(c=>
      AcademicsMigrationTable.applied(c).flatMap(done=>AcademicTestSupport.check(!done,"migration 9 transaction rollback preserves version 8"))))
