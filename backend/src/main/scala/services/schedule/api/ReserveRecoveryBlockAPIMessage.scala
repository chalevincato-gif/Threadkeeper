package services.schedule.api
import cats.effect.IO
import services.schedule.objects.*
import services.schedule.tables.scheduleevent.ScheduleEventTable
import services.schedule.utils.{ScheduleEngine,ScheduleValidation}
import services.system.HttpError
import services.system.api.APIMessage
import java.sql.Connection
// Schedule owns creation/validation. Caller supplies a stable event identity for safe transaction retries.
final case class ReserveRecoveryBlockAPIMessage(event: ScheduleEvent) extends APIMessage[ScheduleEvent]:
  def plan(connection: Connection): IO[ScheduleEvent] =
    for
      valid <- IO.fromEither(ScheduleValidation.input(ScheduleEngine.validate(event)))
      existing <- ScheduleEventTable.find(connection,event.id)
      now <- IO.realTimeInstant
      result <- existing match
        case Some(value) if value==valid => IO.pure(value)
        case Some(_) => IO.raiseError(HttpError.Conflict("Recovery block changed; refresh before applying"))
        case None => ScheduleEventTable.insert(connection,valid,now)
    yield result
