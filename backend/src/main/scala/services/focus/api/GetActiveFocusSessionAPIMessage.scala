package services.focus.api
import cats.effect.IO
import services.system.api.NoRequestMessage
import services.focus.objects.{FocusSession, FocusStatus}
import services.focus.tables.focussession.FocusSessionTable
import java.sql.Connection
final case class GetActiveFocusSessionAPIMessage() extends NoRequestMessage[List[FocusSession]]:
  def plan(connection: Connection): IO[List[FocusSession]] =
    FocusSessionTable.active(connection)
