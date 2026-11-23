package services.schedule
import cats.effect.{IO,IOApp}
import services.schedule.objects.*
import services.schedule.utils.{ScheduleEngine,ScheduleExceptions}
import java.time.{Instant,LocalDate,LocalTime,DayOfWeek,ZoneId}
import java.util.UUID
object ScheduleExceptionCheck extends IOApp.Simple:
  def run: IO[Unit] =
    val id=ScheduleEventId(UUID.fromString("00000000-0000-0000-0000-000000000123"))
    val event=ScheduleEvent(id,"Weekly",EventKind.Class,ZoneId.of("America/New_York"),Recurrence.Weekly(DayOfWeek.SUNDAY,LocalTime.of(23,0),LocalTime.of(2,0),true,LocalDate.parse("2026-01-01"),None))
    val date=LocalDate.parse("2026-11-01")
    val window=TimeInterval(Instant.parse("2026-11-02T00:00:00Z"),Instant.parse("2026-11-03T00:00:00Z"))
    val moved=TimeInterval(Instant.parse("2026-11-10T01:00:00Z"),Instant.parse("2026-11-10T03:00:00Z"))
    val target=TimeInterval(Instant.parse("2026-11-09T00:00:00Z"),Instant.parse("2026-11-11T00:00:00Z"))
    val checks=for
      base <- ScheduleExceptions.expand(List(event),Nil,window)
      cancelled <- ScheduleExceptions.expand(List(event),List(ScheduleException(id,date,None)),window)
      source <- ScheduleExceptions.expand(List(event),List(ScheduleException(id,date,Some(moved))),window)
      destination <- ScheduleExceptions.expand(List(event),List(ScheduleException(id,date,Some(moved))),target)
      springEvent = event.copy(recurrence=Recurrence.Weekly(DayOfWeek.SUNDAY,LocalTime.of(2,10),LocalTime.of(2,40),false,LocalDate.parse("2026-01-01"),None))
      springDate=LocalDate.parse("2026-03-08")
      springWindow=TimeInterval(Instant.parse("2026-03-08T00:00:00Z"),Instant.parse("2026-03-09T00:00:00Z"))
      springOverride=TimeInterval(Instant.parse("2026-03-08T08:00:00Z"),Instant.parse("2026-03-08T09:00:00Z"))
      spring <- ScheduleExceptions.expand(List(springEvent),List(ScheduleException(id,springDate,Some(springOverride))),springWindow)
      cancelledSpring <- ScheduleExceptions.expand(List(springEvent),List(ScheduleException(id,springDate,None)),springWindow)
      fallEvent=event.copy(recurrence=Recurrence.Weekly(DayOfWeek.SUNDAY,LocalTime.of(1,30),LocalTime.of(2,30),false,LocalDate.parse("2026-01-01"),None))
      fallOriginal <- ScheduleExceptions.origin(fallEvent,date)
      merged <- ScheduleEngine.merge(destination.filterNot(_.exception.contains(OccurrenceExceptionKind.Cancelled)).map(_.clipped))
      slots <- ScheduleEngine.available(target,merged)
    yield List(base.size==1,base.head.originalDate.contains(date),cancelled.size==1,cancelled.head.exception.contains(OccurrenceExceptionKind.Cancelled),source.isEmpty,
      destination.count(_.originalDate.contains(date))==1,destination.exists(_.interval==moved),slots.nonEmpty,
      ScheduleExceptions.origin(event,date.plusDays(1)).isLeft,
      spring.size==1,spring.head.interval==springOverride,cancelledSpring.isEmpty,
      java.time.Duration.between(fallOriginal.start,fallOriginal.end).toMinutes==120,
      ScheduleExceptions.origin(event,LocalDate.of(9999,1,1)).isLeft)
    IO.fromEither(checks.left.map(new AssertionError(_))).flatMap(values => IO.raiseUnless(values.forall(identity))(new AssertionError("Exception boundary checks"))) *>
      IO.println("PASS pure exceptions: overnight origin, cancel marker, source suppression, cross-week destination, no duplicate, occupied union, invalid origin, spring-gap override/cancel and fall-back duration")
