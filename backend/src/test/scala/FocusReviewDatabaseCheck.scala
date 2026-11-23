import cats.effect.{IO,IOApp,Resource}
import services.system.DatabaseConfig
import services.commitments.objects.*
import services.commitments.tables.commitment.CommitmentTable
import services.focus.tables.focussession.FocusSessionTable
import services.focus.tables.focussegment.FocusSegmentTable
import services.focus.objects.FocusStatus
import services.insights.api.GetFocusReviewAPIMessage
import java.sql.DriverManager
import java.time.Instant
import java.util.UUID
object FocusReviewDatabaseCheck extends IOApp.Simple:
  private def check(value: Boolean): IO[Unit]=IO.raiseUnless(value)(new AssertionError("Bounded review/lifetime comparison failed"))
  def run: IO[Unit]=DatabaseConfig.default.flatMap { config=>
    IO.raiseUnless(config.port==15432 && config.user=="threadkeeper_test")(new IllegalArgumentException("Isolated database required")) *>
    Resource.make(IO.blocking {val c=DriverManager.getConnection(config.url,config.user,config.password);c.setAutoCommit(false);c})(c=>IO.blocking(c.rollback()).guarantee(IO.blocking(c.close()))).use { c=>
      for
        commitment <- CommitmentTable.insert(c,CommitmentSaveData("ROLLBACK bounded review", "", "test",Priority.High,None,"","",None,Some(60)))
        old <- IO(UUID.randomUUID())
        recent <- IO(UUID.randomUUID())
        oldSegment <- IO(UUID.randomUUID())
        recentSegment <- IO(UUID.randomUUID())
        oldStart=Instant.parse("2019-01-01T00:00:00Z")
        recentStart=Instant.parse("2026-11-03T23:50:00Z")
        _ <- FocusSessionTable.insert(c,old,commitment.id,commitment.title,oldStart)
        _ <- FocusSegmentTable.open(c,oldSegment,old,oldStart)
        _ <- FocusSegmentTable.close(c,old,oldStart.plusSeconds(600))
        _ <- FocusSessionTable.setStatus(c,old,FocusStatus.Completed,oldStart.plusSeconds(600))
        _ <- FocusSessionTable.insert(c,recent,commitment.id,commitment.title,recentStart)
        _ <- FocusSegmentTable.open(c,recentSegment,recent,recentStart)
        _ <- FocusSegmentTable.close(c,recent,recentStart.plusSeconds(1200))
        _ <- FocusSessionTable.setStatus(c,recent,FocusStatus.Completed,recentStart.plusSeconds(1200))
        segments <- FocusSegmentTable.intersecting(c,Instant.parse("2026-11-02T00:00:00Z"),Instant.parse("2026-11-09T00:00:00Z"))
        _ <- check(segments.exists(_.sessionId==recent) && !segments.exists(_.sessionId==old))
        review <- GetFocusReviewAPIMessage("2026-11-02","UTC").plan(c)
        row <- IO.fromOption(review.commitments.find(_.title==commitment.title))(new AssertionError("Missing review row"))
        _ <- check(math.abs(row.actualMinutes-30)<0.001)
        _ <- check(review.weeks.size==4 && review.weeks.last.startDate=="2026-11-02")
        _ <- check(math.abs(review.weeks.last.minutes-review.totalMinutes)<0.001 && review.weeks.last.activeDays==review.days.count(_.focusMinutes>0))
        _ <- check(review.weeks.last.activeDays>=2 && review.unfinishedHighPriority.contains(commitment.title))
        _ <- check(review.days.find(_.date=="2026-11-03").exists(_.focusMinutes>=10) && review.days.find(_.date=="2026-11-04").exists(_.focusMinutes>=10))
        _ <- CommitmentTable.delete(c,commitment.id)
        orphan <- FocusSessionTable.find(c,recent)
        _ <- check(orphan.exists(s=>s.commitmentId.isEmpty && s.commitmentTitleSnapshot==commitment.title))
        _ <- IO.println("PASS bounded review excludes old segment, retains 30-minute lifetime comparison, splits midnight 10+10 minutes, verifies four-period totals/recorded-day consistency and unfinished high priority, preserves deleted title; rollback cleanup")
      yield ()
    }
  }
