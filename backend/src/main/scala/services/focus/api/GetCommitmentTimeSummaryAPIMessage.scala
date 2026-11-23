package services.focus.api
import cats.effect.IO
import services.system.api.APIMessage
import services.system.HttpError
import services.commitments.objects.CommitmentId
import services.commitments.tables.commitment.CommitmentTable
import services.focus.objects.FocusStatus
import services.focus.objects.apiTypes.CommitmentTimeSummary
import java.sql.Connection
final case class GetCommitmentTimeSummaryAPIMessage(commitmentId: CommitmentId) extends APIMessage[CommitmentTimeSummary]:
  def plan(connection: Connection): IO[CommitmentTimeSummary] =
    for
      commitment <- CommitmentTable.findById(connection,commitmentId).flatMap(IO.fromOption(_)(HttpError.NotFound("Commitment not found")))
      sessions <- ListCommitmentFocusSessionsAPIMessage(commitmentId).plan(connection)
      actual = sessions.map(_.actualSeconds).sum / 60.0
    yield CommitmentTimeSummary(commitment.estimatedMinutes,actual,sessions.count(_.status == FocusStatus.Completed),sessions.count(_.status == FocusStatus.Paused),commitment.estimatedMinutes.map(e => math.max(0.0,e-actual)))
