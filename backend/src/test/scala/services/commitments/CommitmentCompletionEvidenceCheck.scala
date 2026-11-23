package services.commitments

import cats.effect.{IO, IOApp}
import cats.syntax.all.*
import io.circe.Json
import io.circe.syntax.*
import services.commitments.api.*
import services.commitments.objects.*
import services.commitments.tables.commitment.CommitmentTable
import services.commitments.tables.commitmentcompletion.CommitmentCompletionTable
import services.system.{DatabaseConfig, DatabaseSession}

import java.sql.Connection

/** Real PostgreSQL checks. Fixtures always roll back, including on assertion failure. */
object CommitmentCompletionEvidenceCheck extends IOApp.Simple:
  private final class FixtureRollback(val sourceId: CommitmentId) extends RuntimeException("Rollback evidence fixtures")

  private def check(ok: Boolean, label: String): IO[Unit] =
    IO.raiseUnless(ok)(new AssertionError(label)) *> IO.println(s"PASS: $label")

  private def requireEvent(event: Option[CommitmentCompletionEvent]): IO[CommitmentCompletionEvent] =
    IO.fromOption(event)(new AssertionError("Expected completion evidence"))

  private def create(connection: Connection, title: String): IO[CommitmentRecord] =
    CreateCommitmentAPIMessage(title, "", "evidence regression", Priority.Low, None, "", "Next", None).plan(connection)

  private def codecChecks: IO[Unit] =
    val large = CommitmentCompletionId(Long.MaxValue)
    for
      _ <- check(large.asJson == Json.fromString(Long.MaxValue.toString), "64-bit completion IDs encode as decimal strings")
      _ <- check(large.asJson.as[CommitmentCompletionId].contains(large), "large completion ID codec round trip")
      _ <- List(Json.fromLong(1), Json.fromString("0"), Json.fromString("-1"), Json.fromString("01"),
        Json.fromString("9223372036854775808")).traverse_(value =>
        check(value.as[CommitmentCompletionId].isLeft, s"reject invalid completion ID ${value.noSpaces}"))
    yield ()

  private def lifecycleChecks(connection: Connection): IO[CommitmentId] =
    for
      primary <- create(connection, "ROLLBACK completion evidence · 完成记录")
      absent <- CommitmentCompletionTable.latestEventIdForSource(connection, primary.id)
      locked <- CommitmentTable.findByIdForUpdate(connection, primary.id)
      _ <- check(absent.isEmpty && locked.contains(primary), "new task has no fabricated evidence; typed locking read returns task")
      before <- IO.realTimeInstant
      completed <- CompleteCommitmentAPIMessage(primary.id).plan(connection)
      after <- IO.realTimeInstant
      firstOption <- CommitmentCompletionTable.firstAfterBaseline(connection, primary.id, None)
      first <- requireEvent(firstOption)
      _ <- check(completed.status == CommitmentStatus.Completed && first.commitmentId.contains(primary.id) &&
        first.sourceCommitmentId == primary.id && first.commitmentTitleSnapshot == primary.title &&
        !first.completedAt.isBefore(before.minusSeconds(1)) && !first.completedAt.isAfter(after.plusSeconds(1)),
        "normal completion records source, title and database transition time")
      _ <- check(first.asJson.as[CommitmentCompletionEvent].contains(first), "completion event codec round trip")
      _ <- CompleteCommitmentAPIMessage(primary.id).plan(connection)
      _ <- ChangeCommitmentStatusAPIMessage(primary.id, CommitmentStatus.Completed).plan(connection)
      duplicate <- CommitmentCompletionTable.firstAfterBaseline(connection, primary.id, Some(first.id))
      _ <- check(duplicate.isEmpty, "duplicate completion through both APIs creates no event")
      _ <- UpdateCommitmentAPIMessage(primary.id, "ROLLBACK renamed task", "Edited", "evidence regression", Priority.High,
        None, "Later", "Updated", None, Some(45)).plan(connection)
      _ <- SavePlanBAPIMessage(primary.id, "Alternative").plan(connection)
      unchanged <- CommitmentCompletionTable.firstAfterBaseline(connection, primary.id, None)
      afterEdit <- CommitmentCompletionTable.firstAfterBaseline(connection, primary.id, Some(first.id))
      _ <- check(unchanged.contains(first) && afterEdit.isEmpty, "editing completed task preserves evidence and original title")
      _ <- ReopenCommitmentAPIMessage(primary.id).plan(connection)
      reopened <- CommitmentCompletionTable.latestEventIdForSource(connection, primary.id)
      _ <- check(reopened.contains(first.id), "reopening retains evidence without emitting another event")
      _ <- ChangeCommitmentStatusAPIMessage(primary.id, CommitmentStatus.Completed).plan(connection)
      secondOption <- CommitmentCompletionTable.firstAfterBaseline(connection, primary.id, Some(first.id))
      second <- requireEvent(secondOption)
      latest <- CommitmentCompletionTable.latestEventIdForSource(connection, primary.id)
      original <- CommitmentCompletionTable.firstAfterBaseline(connection, primary.id, None)
      _ <- check(second.id.value > first.id.value && latest.contains(second.id) && original.contains(first) &&
        second.commitmentTitleSnapshot == "ROLLBACK renamed task", "reopen then complete records a distinct ordered snapshot")
      other <- create(connection, "ROLLBACK other source")
      unrelated <- CommitmentCompletionTable.firstAfterBaseline(connection, other.id, None)
      _ <- check(unrelated.isEmpty, "evidence reads are restricted to their owning source")
      _ <- CommitmentTable.updateStatus(connection, other.id, CommitmentStatus.Completed)
      otherEventOption <- CommitmentCompletionTable.firstAfterBaseline(connection, other.id, None)
      otherEvent <- requireEvent(otherEventOption)
      primaryLatest <- CommitmentCompletionTable.latestEventIdForSource(connection, primary.id)
      _ <- check(otherEvent.sourceCommitmentId == other.id && otherEvent.id.value > second.id.value &&
        primaryLatest.contains(second.id), "direct table completion also records source-isolated evidence")
      exhausted <- CommitmentCompletionTable.firstAfterBaseline(connection, primary.id, Some(second.id))
      _ <- check(exhausted.isEmpty, "baseline reads exclude earlier events and unrelated later completions")
      exported <- CommitmentCompletionTable.exportJson(connection)
      rows = exported.asArray.toList.flatten.filter(_.hcursor.get[String]("source_commitment_id").contains(primary.id.value.toString))
      _ <- check(rows.flatMap(_.hcursor.get[String]("id").toOption) == List(first.id.value.toString, second.id.value.toString),
        "table export is ordered and completion IDs are JSON strings")
      _ <- DeleteCommitmentAPIMessage(primary.id).plan(connection)
      orphanFirst <- CommitmentCompletionTable.firstAfterBaseline(connection, primary.id, None)
      orphanSecond <- CommitmentCompletionTable.firstAfterBaseline(connection, primary.id, Some(first.id))
      missing <- CommitmentTable.findByIdForUpdate(connection, primary.id)
      _ <- check(orphanFirst.contains(first.copy(commitmentId = None)) &&
        orphanSecond.contains(second.copy(commitmentId = None)) && missing.isEmpty,
        "task deletion preserves permanent ownership, both title snapshots and timestamps")
      orphanExport <- CommitmentCompletionTable.exportJson(connection)
      orphanRows = orphanExport.asArray.toList.flatten.filter(_.hcursor.get[String]("source_commitment_id").contains(primary.id.value.toString))
      _ <- check(orphanRows.size == 2 && orphanRows.forall(_.hcursor.downField("commitment_id").focus.contains(Json.Null)),
        "orphan evidence remains exportable with a null live source link")
      _ <- List(CommitmentStatus.Waiting, CommitmentStatus.Blocked, CommitmentStatus.Cancelled).traverse_ { status =>
        for
          task <- create(connection, s"ROLLBACK ${CommitmentStatus.toString(status)} transition")
          _ <- ChangeCommitmentStatusAPIMessage(task.id, status).plan(connection)
          beforeCompletion <- CommitmentCompletionTable.latestEventIdForSource(connection, task.id)
          _ <- ChangeCommitmentStatusAPIMessage(task.id, CommitmentStatus.Completed).plan(connection)
          event <- CommitmentCompletionTable.firstAfterBaseline(connection, task.id, None)
          _ <- check(beforeCompletion.isEmpty && event.exists(_.sourceCommitmentId == task.id),
            s"${CommitmentStatus.toString(status)} to completed emits exactly the relevant evidence")
        yield ()
      }
      rollbackTask <- create(connection, "ROLLBACK savepoint completion")
      savepoint <- IO.blocking(connection.setSavepoint())
      _ <- CompleteCommitmentAPIMessage(rollbackTask.id).plan(connection)
      recorded <- CommitmentCompletionTable.latestEventIdForSource(connection, rollbackTask.id)
      _ <- check(recorded.nonEmpty, "completion evidence is present inside its transaction")
      _ <- IO.blocking(connection.rollback(savepoint))
      restored <- CommitmentTable.findById(connection, rollbackTask.id)
      rolledBackEvent <- CommitmentCompletionTable.latestEventIdForSource(connection, rollbackTask.id)
      _ <- IO.blocking(connection.releaseSavepoint(savepoint))
      _ <- check(restored.exists(_.status == CommitmentStatus.Active) && rolledBackEvent.isEmpty,
        "transaction savepoint rollback restores status and removes its completion evidence")
    yield other.id

  def run: IO[Unit] =
    for
      config <- DatabaseConfig.default
      _ <- IO.raiseUnless(
        config.host == "127.0.0.1" && config.port == 15432 && config.databaseName == "postgres" &&
          config.user == "threadkeeper_test" && sys.env.get("THREADKEEPER_ISOLATED_TESTS").contains("1") &&
          sys.env.get("DB_PORT").contains("15432") && sys.env.get("DB_NAME").contains("postgres") &&
          sys.env.get("DB_USER").contains("threadkeeper_test")
      )(new IllegalArgumentException("Explicit isolated 127.0.0.1:15432/postgres as threadkeeper_test required"))
      _ <- codecChecks
      _ <- DatabaseSession.initialize.use { _ =>
        for
          baseline <- DatabaseSession.withTransactionConnection { connection =>
            (CommitmentTable.exportJson(connection), CommitmentCompletionTable.exportJson(connection)).tupled
          }
          result <- DatabaseSession.withTransactionConnection { connection =>
            lifecycleChecks(connection).flatMap(source => IO.raiseError[Unit](new FixtureRollback(source)))
          }.attempt
          source <- result match
            case Left(rollback: FixtureRollback) => IO.pure(rollback.sourceId)
            case Left(error) => IO.raiseError(error)
            case Right(_) => IO.raiseError(new AssertionError("Expected fixture transaction rollback"))
          _ <- DatabaseSession.withTransactionConnection { connection =>
            for
              task <- CommitmentTable.findById(connection, source)
              evidence <- CommitmentCompletionTable.latestEventIdForSource(connection, source)
              tasksAfter <- CommitmentTable.exportJson(connection)
              eventsAfter <- CommitmentCompletionTable.exportJson(connection)
              _ <- check(task.isEmpty && evidence.isEmpty && tasksAfter == baseline._1 && eventsAfter == baseline._2,
                "DatabaseSession error rolls back all fixtures; pre-existing tasks and evidence unchanged")
            yield ()
          }
        yield ()
      }
    yield ()
