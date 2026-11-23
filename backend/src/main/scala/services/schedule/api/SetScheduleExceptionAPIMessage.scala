package services.schedule.api
import cats.effect.IO
import services.schedule.objects.*
import services.schedule.tables.scheduleevent.ScheduleEventTable
import services.schedule.tables.scheduleexception.ScheduleExceptionTable
import services.schedule.utils.{ScheduleEngine,ScheduleExceptions,ScheduleValidation}
import services.system.HttpError
import services.system.api.APIMessage
import services.schedule.objects.ScheduleTimeCodecs.given
import java.sql.Connection
import java.time.LocalDate
final case class SetScheduleExceptionAPIMessage(eventId: ScheduleEventId, originalDate: LocalDate, replacement: Option[TimeInterval]) extends APIMessage[ScheduleException]:
  def plan(connection: Connection): IO[ScheduleException] =
    for
      found <- ScheduleEventTable.find(connection,eventId)
      event <- IO.fromOption(found)(HttpError.NotFound("SCHEDULE_NOT_FOUND"))
      _ <- IO.fromEither(ScheduleValidation.input(ScheduleExceptions.origin(event,originalDate)))
      _ <- replacement.fold(IO.unit)(i => IO.fromEither(ScheduleValidation.input(ScheduleEngine.validateWindow(i))).void)
      saved <- ScheduleExceptionTable.put(connection,ScheduleException(eventId,originalDate,replacement))
    yield saved
