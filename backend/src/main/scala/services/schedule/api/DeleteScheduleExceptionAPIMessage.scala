package services.schedule.api
import cats.effect.IO
import services.schedule.objects.*
import services.schedule.tables.scheduleevent.ScheduleEventTable
import services.schedule.tables.scheduleexception.ScheduleExceptionTable
import services.system.HttpError
import services.system.api.APIMessage
import java.sql.Connection
import java.time.LocalDate
final case class DeleteScheduleExceptionAPIMessage(eventId: ScheduleEventId, originalDate: LocalDate) extends APIMessage[ScheduleException]:
  def plan(connection: Connection): IO[ScheduleException] =
    for
      found <- ScheduleEventTable.find(connection,eventId)
      _ <- IO.fromOption(found)(HttpError.NotFound("SCHEDULE_NOT_FOUND"))
      _ <- ScheduleExceptionTable.remove(connection,eventId,originalDate)
    yield ScheduleException(eventId,originalDate,None)
