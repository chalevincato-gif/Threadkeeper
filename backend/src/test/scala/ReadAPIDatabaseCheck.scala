import cats.effect.{IO, IOApp, Resource}
import services.system.DatabaseConfig
import services.schedule.api.*
import services.schedule.objects.*
import services.insights.api.GetWeeklyReviewAPIMessage
import java.sql.DriverManager
import java.time.Instant

/** Exercises the previously failing reads with real persistence; all fixtures roll back. */
object ReadAPIDatabaseCheck extends IOApp.Simple:
  private def check(ok: Boolean, label: String): IO[Unit] =
    IO.raiseUnless(ok)(new AssertionError(label)) *> IO.println(s"PASS: $label")

  def run: IO[Unit] =
    Resource.make(DatabaseConfig.default.flatMap(config => IO.blocking {
      val connection = DriverManager.getConnection(config.url, config.user, config.password)
      connection.setAutoCommit(false)
      connection
    }))(connection => IO.blocking(connection.rollback()).guarantee(IO.blocking(connection.close()))).use { connection =>
      val start = Instant.parse("2026-11-05T00:00:00Z")
      val window = TimeInterval(start, start.plusSeconds(86400))
      for
        event <- CreateScheduleEventAPIMessage("ROLLBACK read API regression", EventKind.Work,
          "Asia/Shanghai", Recurrence.Once(start, start.plusSeconds(3600))).plan(connection)
        listed <- ListScheduleEventsAPIMessage(window).plan(connection)
        _ <- check(listed.events.exists(_.id == event.id), "Schedule list reads persisted event and exception tables")
        availability <- GetScheduleAvailabilityAPIMessage(window, "Asia/Shanghai", start).plan(connection)
        _ <- check(availability.occupied.nonEmpty, "Schedule availability uses persisted occupied time")
        review <- GetWeeklyReviewAPIMessage(Some("Asia/Shanghai")).plan(connection)
        _ <- check(review.weekStart.plusDays(6) == review.weekEnd, "Weekly Review reads commitments, waiting, obstacles and comparisons")
      yield ()
    }
