import cats.effect.{IO,IOApp,Resource}
import services.system.DatabaseConfig
import services.focus.tables.focussegment.FocusSegmentTable
import services.focus.tables.focussession.FocusSessionTable
import services.system.api.ExportPersonalDataAPIMessage
import java.sql.DriverManager
import java.time.Instant
object HardeningDatabaseCheck extends IOApp.Simple:
  def run: IO[Unit] = DatabaseConfig.default.flatMap { config =>
    IO.raiseUnless(config.port==15432 && config.user=="threadkeeper_test")(new IllegalArgumentException("Isolated database required")) *>
    Resource.make(IO.blocking {val c=DriverManager.getConnection(config.url,config.user,config.password);c.setAutoCommit(false);c})(c=>IO.blocking(c.rollback()).guarantee(IO.blocking(c.close()))).use { c =>
      for
        exported <- ExportPersonalDataAPIMessage().plan(c)
        _ <- IO.raiseUnless(exported.hcursor.get[Int]("schemaVersion").contains(2) &&
          List("focusSegments", "commitmentCompletionEvents", "rewardMilestones", "rewardChoices", "rewardClaims", "semesters", "academicCourses", "academicMilestones").forall(key =>
            exported.hcursor.downField(key).focus.exists(_.isArray)))(new AssertionError("Export contract"))
        start=Instant.parse("2026-11-01T00:00:00Z")
        end=start.plusSeconds(604800)
        bounded <- FocusSegmentTable.intersecting(c,start,end)
        _ <- IO.raiseUnless(bounded.forall(s=>s.startedAt.isBefore(end)&&s.endedAt.forall(_.isAfter(start))))(new AssertionError("Window intersection"))
        review <- FocusSessionTable.forReview(c,start,end)
        _ <- IO.println(s"PASS read-only repeatable snapshot export, bounded segments=${bounded.size}, relevant lifetime sessions=${review.size}")
      yield ()
    }
  }
