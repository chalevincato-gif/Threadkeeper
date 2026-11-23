import cats.effect.{IO, IOApp, Resource}
import services.commitments.api.*
import services.commitments.objects.*
import services.commitments.tables.commitment.CommitmentTable
import services.focus.api.CreateWhatIfComparisonAPIMessage
import services.system.{DatabaseConfig, HttpError}
import java.sql.DriverManager
import java.time.LocalDate

/** Only fresh fixtures, no initialization/DDL, transaction always rolls back. */
object FinalRegressionCheck extends IOApp.Simple:
  private def check(ok: Boolean, label: String): IO[Unit] =
    IO.raiseUnless(ok)(new AssertionError(label)) *> IO.println(s"PASS: $label")
  private def reject(action: IO[?], label: String): IO[Unit] =
    action.attempt.flatMap(r => check(r.left.exists(_.isInstanceOf[HttpError]), label))
  def run: IO[Unit] =
    Resource.make(DatabaseConfig.default.flatMap { config => IO.blocking {
      val connection = DriverManager.getConnection(config.url, config.user, config.password)
      connection.setAutoCommit(false)
      connection
    } })(c => IO.blocking(c.rollback()).guarantee(IO.blocking(c.close()))).use { c =>
      val data = CommitmentSaveData("ROLLBACK final regression", "", "test", Priority.Low, None, "", "Next", None)
      for
        today <- IO(LocalDate.now())
        parent <- CommitmentTable.insert(c, data)
        blocker <- CommitmentTable.insert(c, data.copy(title = "ROLLBACK blocker"))
        _ <- AddDependencyAPIMessage(parent.id, blocker.id).plan(c)
        blocked <- GetCommitmentDetailAPIMessage(parent.id).plan(c)
        _ <- check(blocked.commitment.status == CommitmentStatus.Blocked, "dependency marks commitment blocked")
        _ <- RemoveDependencyAPIMessage(parent.id, blocker.id).plan(c)
        cleared <- GetCommitmentDetailAPIMessage(parent.id).plan(c)
        _ <- check(cleared.commitment.status == CommitmentStatus.Active, "removing final dependency clears blocked status")
        one <- CreateWaitingItemAPIMessage(parent.id, "Office", "Response", today, today).plan(c)
        two <- CreateWaitingItemAPIMessage(parent.id, "Office 2", "Response", today, today).plan(c)
        _ <- MarkWaitingReceivedAPIMessage(one.id).plan(c)
        stillWaiting <- GetCommitmentDetailAPIMessage(parent.id).plan(c)
        _ <- check(stillWaiting.commitment.status == CommitmentStatus.Waiting, "remaining pending request preserves waiting status")
        _ <- MarkWaitingReceivedAPIMessage(two.id).plan(c)
        received <- GetCommitmentDetailAPIMessage(parent.id).plan(c)
        _ <- check(received.commitment.status == CommitmentStatus.Active, "last received response clears waiting status")
        _ <- AddDependencyAPIMessage(parent.id, blocker.id).plan(c)
        three <- CreateWaitingItemAPIMessage(parent.id, "Office 3", "Response", today, today).plan(c)
        _ <- MarkWaitingReceivedAPIMessage(three.id).plan(c)
        remainsBlocked <- GetCommitmentDetailAPIMessage(parent.id).plan(c)
        _ <- check(remainsBlocked.commitment.status == CommitmentStatus.Blocked, "receiving response preserves unresolved dependency")
        _ <- CompleteCommitmentAPIMessage(parent.id).plan(c)
        _ <- reject(CreateWaitingItemAPIMessage(parent.id, "Office", "Response", today, today).plan(c), "waiting request cannot reopen completed commitment")
        _ <- reject(CreateCommitmentAPIMessage("x" * 201, "", "", Priority.Low, None, "", "", None).plan(c), "reject oversized title before SQL")
        _ <- reject(UpdateCommitmentAPIMessage(parent.id, "Title", "", "x" * 81, Priority.Low, None, "", "", None).plan(c), "reject oversized area before SQL")
        _ <- reject(CreateWhatIfComparisonAPIMessage(Some(parent.id), "x" * 201, "B", 1, 2, 3, 4).plan(c), "reject oversized decision option before SQL")
        _ <- IO.blocking(c.rollback())
        absent <- CommitmentTable.findById(c, parent.id)
        absentBlocker <- CommitmentTable.findById(c, blocker.id)
        _ <- check(absent.isEmpty && absentBlocker.isEmpty, "all final-regression fixtures rolled back")
      yield ()
    }
