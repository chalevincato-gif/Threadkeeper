package services.schedule
import cats.effect.{IO, IOApp}
import cats.syntax.all.*
import services.schedule.api.*
import services.schedule.objects.*
import services.schedule.routes.ScheduleRoutes
import services.system.HttpError
import java.time.{Instant, Duration}
object ScheduleAPIValidationCheck extends IOApp.Simple:
  private val start=Instant.parse("2026-11-03T00:00:00Z")
  private val once=Recurrence.Once(start,start.plusSeconds(3600))
  private def reject(action: IO[?]): IO[Unit] = action.attempt.flatMap(result =>
    IO.raiseUnless(result.left.exists(_.isInstanceOf[HttpError.BadRequest]))(new AssertionError("Expected validation before database access")))
  def run: IO[Unit] =
    val cases=List(
      CreateScheduleEventAPIMessage("",EventKind.Class,"Asia/Shanghai",once).plan(null),
      CreateScheduleEventAPIMessage("x",EventKind.Class,"Mars/Unknown",once).plan(null),
      CreateScheduleEventAPIMessage("x",EventKind.Class,"Asia/Shanghai",Recurrence.Once(start,start)).plan(null),
      CreateScheduleEventAPIMessage("x"*201,EventKind.Class,"Asia/Shanghai",once).plan(null),
      ListScheduleEventsAPIMessage(TimeInterval(start,start.plus(Duration.ofDays(32)))).plan(null),
      GetScheduleAvailabilityAPIMessage(TimeInterval(start,start.plusSeconds(60)),"+08:00",start).plan(null),
      UpdateScheduleEventAPIMessage(ScheduleEventId(java.util.UUID.fromString("11111111-1111-4111-8111-111111111111")),"",EventKind.Class,"Asia/Shanghai",once).plan(null)
    )
    cases.traverse_(reject) *>
      IO.raiseUnless(ScheduleRoutes.apiMessages.map(_.apiName.toLowerCase).toSet == Set("setscheduleexceptionapi","deletescheduleexceptionapi","createscheduleeventapi","updatescheduleeventapi","deletescheduleeventapi","listscheduleeventsapi","getscheduleavailabilityapi"))(new AssertionError("Route contract")) *>
      IO.println("PASS: 7 API validation cases and seven derived route contracts; no database")
