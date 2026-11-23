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

final case class UpdateScheduleEventAPIMessage(id: ScheduleEventId, title: String, kind: EventKind, zoneId: String, recurrence: Recurrence) extends APIMessage[ScheduleEvent]:
  def plan(connection: Connection): IO[ScheduleEvent] =
    for
      zone <- IO.fromEither(ScheduleValidation.input(ScheduleEngine.zone(zoneId)))
      event <- IO.fromEither(ScheduleValidation.input(ScheduleEngine.validate(ScheduleEvent(id,title.trim,kind,zone,recurrence))))
      previous <- ScheduleEventTable.find(connection,id)
      _ <- IO.fromOption(previous)(HttpError.NotFound("SCHEDULE_NOT_FOUND"))
      hasExceptions <- services.schedule.tables.scheduleexception.ScheduleExceptionTable.has(connection,id)
      _ <- IO.raiseWhen(hasExceptions && previous.exists(p => p.recurrence != event.recurrence || p.zoneId != event.zoneId))(
        HttpError.BadRequest("SCHEDULE_INVALID: Restore occurrence exceptions before changing recurrence or timezone"))
      now <- IO(Instant.now())
      found <- ScheduleEventTable.update(connection,event,now)
      created <- IO.fromOption(found)(HttpError.NotFound("SCHEDULE_NOT_FOUND"))
    yield created
