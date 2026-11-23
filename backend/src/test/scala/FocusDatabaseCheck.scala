import cats.effect.{IO, IOApp, Resource}
import services.commitments.objects.*
import services.commitments.tables.commitment.CommitmentTable
import services.focus.api.*
import services.focus.objects.FocusStatus
import services.system.DatabaseConfig
import java.sql.DriverManager
import scala.concurrent.duration.*

object FocusDatabaseCheck extends IOApp.Simple:
  private def check(value: Boolean, message: String): IO[Unit] = IO.raiseUnless(value)(new AssertionError(message))
  def run: IO[Unit] = DatabaseConfig.default.flatMap { config =>
    IO.raiseUnless(config.port.toString == "15432" && config.user == "threadkeeper_test")(
      new IllegalArgumentException("Isolated database required")) *>
    Resource.make(IO.blocking {
      val c = DriverManager.getConnection(config.url,config.user,config.password)
      c.setAutoCommit(false)
      c
    })(c => IO.blocking(c.rollback()).guarantee(IO.blocking(c.close()))).use { c =>
      for
        commitment <- CommitmentTable.insert(c,CommitmentSaveData("ROLLBACK focus lifecycle", "", "test", Priority.Low,None,"","",None,Some(25)))
        started <- StartFocusSessionAPIMessage(commitment.id).plan(c)
        bounded <- services.focus.tables.focussegment.FocusSegmentTable.intersecting(c,started.startedAt.minusSeconds(1),started.startedAt.plusSeconds(60))
        _ <- check(bounded.exists(_.sessionId==started.id),"Bounded query omitted open segment")
        duplicate <- StartFocusSessionAPIMessage(commitment.id).plan(c).attempt
        _ <- check(duplicate.isLeft,"Duplicate running session accepted")
        _ <- IO.sleep(100.millis)
        paused <- PauseFocusSessionAPIMessage(started.id).plan(c)
        _ <- IO.sleep(100.millis)
        restored <- GetActiveFocusSessionAPIMessage().plan(c)
        _ <- check(restored.exists(s => s.id == started.id && s.status == FocusStatus.Paused && math.abs(s.actualSeconds-paused.actualSeconds)<0.001),"Paused time counted")
        invalid <- PauseFocusSessionAPIMessage(started.id).plan(c).attempt
        _ <- check(invalid.isLeft,"Invalid pause accepted")
        resumed <- ResumeFocusSessionAPIMessage(started.id).plan(c)
        _ <- IO.sleep(100.millis)
        completed <- CompleteFocusSessionAPIMessage(started.id).plan(c)
        outside <- services.focus.tables.focussegment.FocusSegmentTable.intersecting(c,started.startedAt.minusSeconds(100),started.startedAt.minusSeconds(1))
        _ <- check(!outside.exists(_.sessionId==started.id),"Bounded query included outside segment")
        _ <- check(completed.status == FocusStatus.Completed && completed.actualSeconds > paused.actualSeconds,"Completion duration invalid")
        summary <- GetCommitmentTimeSummaryAPIMessage(commitment.id).plan(c)
        _ <- check(summary.completedSessions == 1 && summary.actualMinutes > 0,"Summary invalid")
        second <- StartFocusSessionAPIMessage(commitment.id).plan(c)
        _ <- CommitmentTable.delete(c,commitment.id)
        orphan <- CompleteFocusSessionAPIMessage(second.id).plan(c)
        _ <- check(orphan.commitmentId.isEmpty && orphan.commitmentTitleSnapshot == commitment.title,"Deleted commitment history lost")
        _ <- IO.println("PASS focus real DB lifecycle, paused exclusion, transitions, multiple sessions, deletion retention; all fixtures rolled back")
      yield ()
    }
  }
