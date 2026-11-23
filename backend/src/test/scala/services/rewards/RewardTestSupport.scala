package services.rewards

import cats.effect.{IO, Resource}
import io.circe.Json
import io.circe.parser.parse
import services.commitments.api.CreateCommitmentAPIMessage
import services.commitments.objects.{CommitmentRecord, Priority}
import services.system.{DatabaseConfig, DatabaseSession}
import java.sql.Connection

/** Test-only boundaries shared by executable checks; never loads the application's .env. */
private[rewards] object RewardTestSupport:
  private final class RollbackExpected extends RuntimeException("Rollback reward fixtures")

  def check(ok: Boolean, label: String): IO[Unit] =
    IO.raiseUnless(ok)(new AssertionError(label)) *> IO.println(s"PASS: $label")

  def isolated(action: IO[Unit]): IO[Unit] =
    DatabaseConfig.default.flatMap { config =>
      IO.raiseUnless(config.host == "127.0.0.1" && config.port == 15432 && config.databaseName == "postgres" &&
        config.user == "threadkeeper_test" && sys.env.get("DB_PORT").contains("15432") &&
        sys.env.get("DB_NAME").contains("postgres") && sys.env.get("DB_USER").contains("threadkeeper_test") &&
        sys.env.get("THREADKEEPER_ISOLATED_TESTS").contains("1"))(
        new IllegalArgumentException("Explicit isolated 127.0.0.1:15432/postgres as threadkeeper_test required")) *>
        DatabaseSession.initialize.use(_ => action)
    }

  def rollbackCheck(action: Connection => IO[Unit]): IO[Unit] =
    DatabaseSession.withTransactionConnection(connection =>
      action(connection) *> IO.raiseError[Unit](new RollbackExpected)).attempt.flatMap {
      case Left(_: RollbackExpected) => IO.unit
      case Left(error) => IO.raiseError(error)
      case Right(_) => IO.raiseError(new AssertionError("Expected rollback"))
    }

  def createTask(connection: Connection, title: String): IO[CommitmentRecord] =
    CreateCommitmentAPIMessage(title, "", "reward regression", Priority.Low, None, "", "Next", None).plan(connection)

  def reject(connection: Connection, action: IO[?], label: String)(expected: Throwable => Boolean): IO[Unit] =
    for
      savepoint <- IO.blocking(connection.setSavepoint())
      result <- action.attempt
      _ <- IO.blocking(connection.rollback(savepoint))
      _ <- IO.blocking(connection.releaseSavepoint(savepoint))
      _ <- check(result.left.exists(expected), label)
    yield ()

  private val snapshotSql = """select jsonb_build_object(
    'milestones', (select coalesce(jsonb_agg(to_jsonb(m) order by id), '[]') from reward_milestones m),
    'choices', (select coalesce(jsonb_agg(to_jsonb(c) order by id), '[]') from reward_choices c)
  )::text"""
  def snapshot(connection: Connection): IO[Json] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(snapshotSql))).use(statement =>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use(rows =>
        IO.blocking { rows.next(); rows.getString(1) }.flatMap(value => IO.fromEither(parse(value)))))
