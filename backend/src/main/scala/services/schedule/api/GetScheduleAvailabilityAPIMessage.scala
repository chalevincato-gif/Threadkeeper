package services.schedule.api
import cats.effect.IO
import services.schedule.objects.*
import services.schedule.objects.apiTypes.*
import services.schedule.tables.scheduleevent.ScheduleEventTable
import services.schedule.utils.{ScheduleEngine, ScheduleValidation}
import services.system.{HttpError}
import services.system.api.APIMessage
import java.sql.Connection
import java.time.{Instant, ZoneId}
import java.util.UUID

final case class GetScheduleAvailabilityAPIMessage(window: TimeInterval, zoneId: String, now: Instant) extends APIMessage[ScheduleAvailabilityResponse]:
  def plan(connection: Connection): IO[ScheduleAvailabilityResponse] =
    for
      _ <- IO.fromEither(ScheduleValidation.input(ScheduleEngine.zone(zoneId)))
      listed <- ListScheduleEventsAPIMessage(window).plan(connection)
      occupied <- IO.fromEither(ScheduleValidation.input(ScheduleEngine.merge(listed.occurrences.filterNot(_.exception.contains(OccurrenceExceptionKind.Cancelled)).map(_.clipped))))
      slots <- IO.fromEither(ScheduleValidation.input(ScheduleEngine.available(window,occupied)))
      minutes <- IO.fromEither(ScheduleValidation.input(ScheduleEngine.availableMinutes(slots)))
    yield ScheduleAvailabilityResponse(listed.events,listed.occurrences,occupied,slots,ScheduleEngine.current(slots,now),ScheduleEngine.next(slots,now),minutes)
