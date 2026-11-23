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

final case class CreateScheduleEventAPIMessage(title: String, kind: EventKind, zoneId: String, recurrence: Recurrence) extends APIMessage[ScheduleEvent]:
  def plan(connection: Connection): IO[ScheduleEvent] =
    for
      zone <- IO.fromEither(ScheduleValidation.input(ScheduleEngine.zone(zoneId)))
      rawId <- IO(UUID.randomUUID())
      event <- IO.fromEither(ScheduleValidation.input(ScheduleEngine.validate(ScheduleEvent(ScheduleEventId(rawId),title.trim,kind,zone,recurrence))))
      now <- IO(Instant.now())
      created <- ScheduleEventTable.insert(connection,event,now)
    yield created
