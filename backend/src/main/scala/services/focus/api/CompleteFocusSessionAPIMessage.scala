package services.focus.api
import cats.effect.IO
import services.system.api.APIMessage
import services.system.HttpError
import services.focus.objects.{FocusSession, FocusStatus}
import services.focus.tables.focussession.FocusSessionTable
import services.focus.tables.focussegment.FocusSegmentTable
import java.sql.Connection
import java.util.UUID
final case class CompleteFocusSessionAPIMessage(id: UUID) extends APIMessage[FocusSession]:
  def plan(connection: Connection): IO[FocusSession] =
    for
      _ <- FocusSessionTable.lock(connection)
      session <- FocusSessionTable.find(connection,id).flatMap(IO.fromOption(_)(HttpError.NotFound("Focus session not found")))
      _ <- IO.raiseUnless(session.status != FocusStatus.Completed)(HttpError.Conflict("Invalid focus transition"))
      _ <- IO.unit
      now <- IO.realTimeInstant
      _ <- FocusSegmentTable.close(connection,id,now)
      _ <- FocusSessionTable.setStatus(connection,id,FocusStatus.Completed,now)
      result <- FocusSessionTable.find(connection,id).flatMap(IO.fromOption(_)(HttpError.NotFound("Focus session not found")))
    yield result
