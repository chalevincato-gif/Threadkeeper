package services.insights

import cats.effect.{IO, IOApp, Resource}
import services.system.DatabaseSession
import services.system.tables.migration.{ScheduleMigrationTable, StudyEvidenceMigrationTable}
import services.commitments.tables.commitment.CommitmentTableInitializer
import java.sql.Connection
import java.util.UUID

/** A rollback-only fixture; never requires downgrading the shared isolated database. */
object StudyEvidenceMigrationCheck extends IOApp.Simple:
  private def execute(c: Connection, sql: String): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(c.createStatement())).use(s => IO.blocking(s.execute(sql)).void)

  def run: IO[Unit] = StudyTestSupport.isolated(for
    before <- DatabaseSession.withTransactionConnection(c => StudyTestSupport.scalar(c, "select max(version) from schema_migrations"))
    schema <- IO("study_migration_" + UUID.randomUUID().toString.replace("-", ""))
    _ <- StudyTestSupport.rollback(c => for
      _ <- execute(c, s"create schema $schema; set local search_path to $schema")
      _ <- ScheduleMigrationTable.prepare(c)
      _ <- CommitmentTableInitializer.initialize(c)
      _ <- execute(c, "insert into schema_migrations(version) select generate_series(1,9)")
      _ <- execute(c, "insert into commitments(id,title,created_at,updated_at,estimated_minutes) values('11111111-1111-4111-8111-111111111111','Migration fixture',now(),now(),60)")
      original <- StudyTestSupport.scalar(c, "select to_jsonb(c)::text from commitments c")
      _ <- execute(c, "savepoint before_history")
      _ <- StudyEvidenceMigrationTable.upgrade(c)
      _ <- StudyEvidenceMigrationTable.upgrade(c)
      applied <- StudyEvidenceMigrationTable.applied(c)
      count <- StudyTestSupport.scalar(c, "select count(*) from commitment_study_events")
      retained <- StudyTestSupport.scalar(c, "select to_jsonb(c)::text from commitments c")
      _ <- StudyTestSupport.check(applied && count == "0" && retained == original, "schema 9 to 10 is additive, idempotent and does not backfill or rewrite tasks")
      _ <- execute(c, "update commitments set estimated_minutes=90")
      evidence <- StudyTestSupport.scalar(c, "select count(*) from commitment_study_events where before_data->>'estimatedMinutes'='60' and after_data->>'estimatedMinutes'='90'")
      _ <- StudyTestSupport.check(evidence == "1", "new updates produce genuine before/after history")
      _ <- execute(c, "rollback to savepoint before_history")
      version <- StudyTestSupport.scalar(c, "select max(version) from schema_migrations")
      table <- StudyTestSupport.scalar(c, s"select coalesce(to_regclass('$schema.commitment_study_events')::text,'absent')")
      _ <- StudyTestSupport.check(version == "9" && table == "absent", "migration rolls back schema and ledger together")
    yield ())
    after <- DatabaseSession.withTransactionConnection(c => StudyTestSupport.scalar(c, "select max(version) from schema_migrations"))
    absent <- DatabaseSession.withTransactionConnection(c => StudyTestSupport.scalar(c, s"select coalesce(to_regnamespace('$schema')::text,'absent')"))
    _ <- StudyTestSupport.check(after == before && absent == "absent", "temporary migration fixture fully rolled back; shared isolated schema preserved")
  yield ())

