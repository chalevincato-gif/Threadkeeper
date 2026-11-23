package services.focus.api
import cats.effect.IO
import services.system.api.APIMessage
import services.commitments.objects.CommitmentId
import services.focus.objects.FocusSession
import services.focus.tables.focussession.FocusSessionTable
import java.sql.Connection
final case class ListCommitmentFocusSessionsAPIMessage(commitmentId: CommitmentId) extends APIMessage[List[FocusSession]]:
  def plan(connection: Connection): IO[List[FocusSession]] =
    FocusSessionTable.byCommitment(connection,commitmentId)
