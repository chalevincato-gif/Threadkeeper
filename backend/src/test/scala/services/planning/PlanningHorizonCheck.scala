package services.planning
import cats.effect.{IO,IOApp}
import services.planning.utils.PlanningHorizon
import services.schedule.objects.{AvailableTimeSlot,TimeInterval}
import java.time.{Instant,ZoneId,LocalTime,Duration}
object PlanningHorizonCheck extends IOApp.Simple:
  def run: IO[Unit] =
    val now=Instant.parse("2026-11-01T04:00:00Z")
    val windows=PlanningHorizon.windows(now,ZoneId.of("America/New_York"),LocalTime.MIDNIGHT,LocalTime.of(23,59))
    val short=AvailableTimeSlot(TimeInterval(now,now.plusSeconds(60)))
    val seventh=AvailableTimeSlot(windows.last)
    val checks=List(windows.size==7,Duration.between(windows.head.start,windows.head.end).toMinutes==1499,
      PlanningHorizon.useful(List(short,seventh),now,5).contains(seventh),
      PlanningHorizon.useful(Nil,now,5).isEmpty,PlanningHorizon.useful(List(short),now,5).isEmpty,
      PlanningHorizon.useful(List(short),now.plusSeconds(120),5).isEmpty,
      PlanningHorizon.longer(List(short,seventh),now,60).contains(seventh),
      PlanningHorizon.longer(List(short),now,600).isEmpty)
    IO.raiseUnless(checks.forall(identity))(new AssertionError("Seven-day horizon failed")) *>
      IO.println("PASS seven local days, DST fallback, seventh-day availability, insufficient current slot, no slots, elapsed exclusion")
