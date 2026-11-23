package services.system.tables.migration

import cats.effect.{IO, Resource}
import services.commitments.tables.commitmentcompletion.CommitmentCompletionTableInitializer

import java.sql.Connection

/** Version 6 is the completion-evidence foundation only; no reward schema is installed. */
object CommitmentCompletionMigrationTable:
  private val appliedSql: String = "select version from schema_migrations where version = 6"

  def applied(connection: Connection): IO[Boolean] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(appliedSql))).use { statement =>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use(rows => IO.blocking(rows.next()))
    }

  private val recordSql: String = "insert into schema_migrations(version) values (6)"

  private def record(connection: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(recordSql))).use { statement =>
      IO.blocking(statement.executeUpdate()).void
    }

  /** Caller holds the existing migration-ledger lock and owns the transaction. */
  def upgrade(connection: Connection): IO[Unit] =
    applied(connection).flatMap { alreadyApplied =>
      if alreadyApplied then IO.unit
      else CommitmentCompletionTableInitializer.initialize(connection) *> record(connection)
    }
