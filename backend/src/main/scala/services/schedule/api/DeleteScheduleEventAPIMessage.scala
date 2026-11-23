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

final case class DeleteScheduleEventAPIMessage(id: ScheduleEventId) extends APIMessage[DeleteScheduleEventResponse]:
  def plan(connection: Connection): IO[DeleteScheduleEventResponse] =
    ScheduleEventTable.delete(connection,id).flatMap(deleted =>
      IO.raiseUnless(deleted)(HttpError.NotFound("SCHEDULE_NOT_FOUND")).as(DeleteScheduleEventResponse(id,true)))
