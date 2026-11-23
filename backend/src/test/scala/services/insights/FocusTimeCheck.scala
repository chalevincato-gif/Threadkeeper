package services.insights
import cats.effect.{IO, IOApp}
import services.insights.utils.FocusTimeRules
import services.focus.objects.FocusSegment
import java.time.{Instant, LocalDate, ZoneId}
import java.util.UUID
object FocusTimeCheck extends IOApp.Simple:
  def run: IO[Unit] =
    val zone = ZoneId.of("America/New_York")
    val spring = LocalDate.parse("2026-03-08")
    val fall = LocalDate.parse("2026-11-01")
    val dates = List(spring -> 1380.0,fall -> 1500.0)
    val checks = dates.map { case (date,expected) =>
      val start = date.atStartOfDay(zone).toInstant
      val end = date.plusDays(1).atStartOfDay(zone).toInstant
      FocusTimeRules.minutes(List(FocusSegment(UUID.fromString("00000000-0000-0000-0000-000000000001"),start,Some(end))),start,end,end) == expected
    }
    IO.raiseUnless(checks.forall(identity))(new AssertionError("DST day split failed")) *>
      IO.println("PASS focus local-day aggregation: 23-hour spring day and 25-hour fall day")
