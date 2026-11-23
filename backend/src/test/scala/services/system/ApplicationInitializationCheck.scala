package services.system

import cats.effect.{IO, IOApp, Resource}
import services.system.tables.migration.ApplicationSchemaTable
import java.sql.Connection
import java.util.UUID

object ApplicationInitializationCheck extends IOApp.Simple:
  private final class Rollback extends RuntimeException
  private def execute(c: Connection, sql: String): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(c.createStatement())).use(s => IO.blocking(s.execute(sql)).void)
  private def check(ok: Boolean, label: String): IO[Unit] = IO.raiseUnless(ok)(new AssertionError(label)) *> IO.println("PASS: " + label)
  def run: IO[Unit] = DatabaseConfig.default.flatMap { config =>
    IO.raiseUnless(config.host=="127.0.0.1" && config.port==15432 && config.databaseName=="postgres" && config.user=="threadkeeper_test" && sys.env.get("THREADKEEPER_ISOLATED_TESTS").contains("1"))(new IllegalArgumentException("Isolated database required")) *>
      DatabaseSession.initialize.use { _ =>
        DatabaseSession.withTransactionConnection { c =>
          val schema = "quality_" + UUID.randomUUID().toString.replace("-", "")
          for
            _ <- ApplicationSchemaTable.verify(c)
            _ <- execute(c, s"create schema $schema; set local search_path to $schema")
            empty <- ApplicationSchemaTable.verify(c).attempt
            _ <- check(empty.isLeft, "startup rejects an empty schema without creating tables")
            _ <- ApplyApplicationMigrations.upgrade(c)
            _ <- ApplicationSchemaTable.verify(c)
            _ <- check(true, "explicit initialization installs schema 1-10 in a fresh isolated schema")
            _ <- ApplyApplicationMigrations.upgrade(c)
            _ <- ApplicationSchemaTable.verify(c)
            _ <- check(true, "repeated explicit upgrade is compatible and idempotent")
            _ <- execute(c, "delete from schema_migrations where version=10")
            old <- ApplicationSchemaTable.verify(c).attempt
            _ <- check(old.isLeft, "startup rejects missing migration 10 without upgrading")
            _ <- IO.raiseError[Unit](new Rollback)
          yield ()
        }.attempt.flatMap {
          case Left(_: Rollback) => IO.println("PASS: fresh schema and all initialization checks rolled back")
          case Left(error) => IO.raiseError(error)
          case Right(_) => IO.raiseError(new AssertionError("Expected rollback"))
        }
      }
  }
