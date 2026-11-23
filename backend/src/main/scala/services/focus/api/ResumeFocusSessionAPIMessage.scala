package services.focus.api
import cats.effect.IO
import services.system.api.APIMessage
import services.system.HttpError
import services.focus.objects.{FocusSession, FocusStatus}
import services.focus.tables.focussession.FocusSessionTable
import services.focus.tables.focussegment.FocusSegmentTable
import java.sql.Connection
import java.util.UUID
final case class ResumeFocusSessionAPIMessage(id: UUID) extends APIMessage[FocusSession]:
  def plan(connection: Connection): IO[FocusSession] =
    for
      _ <- FocusSessionTable.lock(connection)
      session <- FocusSessionTable.find(connection,id).flatMap(IO.fromOption(_)(HttpError.NotFound("Focus session not found")))
      _ <- IO.raiseUnless(session.status == FocusStatus.Paused)(HttpError.Conflict("Invalid focus transition"))
      running <- FocusSessionTable.hasRunning(connection)
      _ <- IO.raiseWhen(running)(HttpError.Conflict("A focus session is already running"))
      now <- IO.realTimeInstant
      segmentId <- IO(UUID.randomUUID())
      _ <- FocusSegmentTable.open(connection,segmentId,id,now)
      _ <- FocusSessionTable.setStatus(connection,id,FocusStatus.Running,now)
      result <- FocusSessionTable.find(connection,id).flatMap(IO.fromOption(_)(HttpError.NotFound("Focus session not found")))
    yield result
