package services.schedule.api
import cats.effect.IO
import cats.syntax.all.*
import services.schedule.tables.scheduleexception.ScheduleExceptionTable
import services.schedule.utils.ScheduleExceptions
import services.schedule.objects.*
import services.schedule.objects.apiTypes.*
import services.schedule.tables.scheduleevent.ScheduleEventTable
import services.schedule.utils.{ScheduleEngine, ScheduleValidation}
import services.system.{HttpError}
import services.system.api.APIMessage
import java.sql.Connection
import java.time.{Instant, ZoneId}
import java.util.UUID

final case class ListScheduleEventsAPIMessage(window: TimeInterval) extends APIMessage[ScheduleListResponse]:
  def plan(connection: Connection): IO[ScheduleListResponse] =
    for
      valid <- IO.fromEither(ScheduleValidation.input(ScheduleEngine.validateWindow(window)))
      candidates <- ScheduleEventTable.list(connection,valid)
      exceptions <- ScheduleExceptionTable.relevant(connection,valid)
      missing <- exceptions.map(_.eventId).distinct.filterNot(id => candidates.exists(_.id==id)).traverse(ScheduleEventTable.find(connection,_))
      events = candidates ++ missing.flatten
      occurrences <- IO.fromEither(ScheduleValidation.input(ScheduleExceptions.expand(events,exceptions,valid)))
      ids = occurrences.map(_.eventId).toSet
    yield ScheduleListResponse(events.filter(e => ids.contains(e.id)),occurrences)
