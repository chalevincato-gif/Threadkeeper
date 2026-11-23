package services.commitments

import cats.effect.{IO, IOApp, Resource}
import services.commitments.api.{CompleteCommitmentAPIMessage, CreateCommitmentAPIMessage, ReopenCommitmentAPIMessage}
import services.commitments.objects.Priority
import services.commitments.tables.commitmentcompletion.CommitmentCompletionTable
import services.system.{DatabaseConfig, DatabaseSession}
import services.system.tables.migration.{CommitmentCompletionMigrationTable, ScheduleMigrationTable}

import java.sql.Connection

/** Run before installing version 6, exclusively on the existing isolated version-5 cluster. */
object CommitmentCompletionMigrationCheck extends IOApp.Simple:
  private final class RollbackMigration extends RuntimeException("Rollback migration fixture")

  private def check(ok: Boolean, label: String): IO[Unit] =
    IO.raiseUnless(ok)(new AssertionError(label)) *> IO.println(s"PASS: $label")

  private val objectsAbsentSql: String =
    """
      |select to_regclass('public.commitment_completion_events') is null
      |  and to_regprocedure('public.record_commitment_completion()') is null
      |  and not exists (select 1 from pg_trigger where tgname = 'commitment_completion_transition')
      |""".stripMargin

  private def objectsAbsent(connection: Connection): IO[Boolean] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(objectsAbsentSql))).use { statement =>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use { rows =>
        IO.blocking { rows.next(); rows.getBoolean(1) }
      }
    }

  def run: IO[Unit] =
    for
      config <- DatabaseConfig.default
      _ <- IO.raiseUnless(config.host == "127.0.0.1" && config.port == 15432 && config.databaseName == "postgres" &&
        config.user == "threadkeeper_test" && sys.env.get("THREADKEEPER_ISOLATED_TESTS").contains("1") &&
        sys.env.get("DB_PORT").contains("15432") && sys.env.get("DB_NAME").contains("postgres") &&
        sys.env.get("DB_USER").contains("threadkeeper_test"))(
        new IllegalArgumentException("Explicit isolated 127.0.0.1:15432/postgres as threadkeeper_test required"))
      _ <- DatabaseSession.initialize.use { _ =>
        for
          result <- DatabaseSession.withTransactionConnection { connection =>
            for
              applied <- CommitmentCompletionMigrationTable.applied(connection)
              absent <- objectsAbsent(connection)
              _ <- IO.raiseUnless(!applied && absent)(new IllegalStateException("Requires unmigrated isolated version-5 schema"))
              legacy <- CreateCommitmentAPIMessage("ROLLBACK pre-migration completion", "", "test", Priority.Low,
                None, "", "", None).plan(connection)
              _ <- CompleteCommitmentAPIMessage(legacy.id).plan(connection)
              _ <- ScheduleMigrationTable.prepare(connection)
              _ <- CommitmentCompletionMigrationTable.upgrade(connection)
              recorded <- CommitmentCompletionMigrationTable.applied(connection)
              initial <- CommitmentCompletionTable.latestEventIdForSource(connection, legacy.id)
              _ <- check(recorded && initial.isEmpty, "version 6 installs without fabricating evidence for an already-completed task")
              _ <- CompleteCommitmentAPIMessage(legacy.id).plan(connection)
              duplicate <- CommitmentCompletionTable.latestEventIdForSource(connection, legacy.id)
              _ <- check(duplicate.isEmpty, "retry of pre-migration completion does not backfill evidence")
              _ <- ReopenCommitmentAPIMessage(legacy.id).plan(connection)
              _ <- CompleteCommitmentAPIMessage(legacy.id).plan(connection)
              first <- CommitmentCompletionTable.firstAfterBaseline(connection, legacy.id, None)
              before <- CommitmentCompletionTable.exportJson(connection)
              _ <- CommitmentCompletionMigrationTable.upgrade(connection)
              after <- CommitmentCompletionTable.exportJson(connection)
              _ <- check(first.nonEmpty && before == after, "migration rerun preserves evidence and does not reinstall the trigger")
              _ <- IO.raiseError[Unit](new RollbackMigration)
            yield ()
          }.attempt
          _ <- result match
            case Left(_: RollbackMigration) => IO.unit
            case Left(error) => IO.raiseError(error)
            case Right(_) => IO.raiseError(new AssertionError("Expected rollback"))
          _ <- DatabaseSession.withTransactionConnection { connection =>
            for
              applied <- CommitmentCompletionMigrationTable.applied(connection)
              absent <- objectsAbsent(connection)
              _ <- check(!applied && absent, "failed migration transaction rolls back ledger, table, function and trigger together")
            yield ()
          }
        yield ()
      }
    yield ()
