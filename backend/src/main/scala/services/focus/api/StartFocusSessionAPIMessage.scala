package services.focus.api
import cats.effect.IO
import services.system.api.APIMessage
import services.system.HttpError
import services.commitments.objects.{CommitmentId, CommitmentStatus}
import services.commitments.tables.commitment.CommitmentTable
import services.commitments.api.GetCommitmentDetailAPIMessage
import services.focus.objects.{FocusSession, FocusStatus}
import services.focus.tables.focussession.FocusSessionTable
import services.focus.tables.focussegment.FocusSegmentTable
import java.sql.Connection
import java.time.Instant
import java.util.UUID
final case class StartFocusSessionAPIMessage(commitmentId: CommitmentId) extends APIMessage[FocusSession]:
  def plan(connection: Connection): IO[FocusSession] =
    for
      _ <- FocusSessionTable.lock(connection)
      commitment <- CommitmentTable.findById(connection,commitmentId).flatMap(IO.fromOption(_)(HttpError.NotFound("Commitment not found")))
      _ <- IO.raiseUnless(commitment.status == CommitmentStatus.Active)(HttpError.BadRequest("Only active commitments can start focus"))
      detail <- GetCommitmentDetailAPIMessage(commitmentId).plan(connection)
      _ <- IO.raiseWhen(detail.blockedBy.exists(c => CommitmentStatus.isOpen(c.status)))(HttpError.BadRequest("Commitment has unresolved dependencies"))
      running <- FocusSessionTable.hasRunning(connection)
      _ <- IO.raiseWhen(running)(HttpError.Conflict("A focus session is already running"))
      now <- IO.realTimeInstant
      id <- IO(UUID.randomUUID())
      segmentId <- IO(UUID.randomUUID())
      _ <- FocusSessionTable.insert(connection,id,commitmentId,commitment.title,now)
      _ <- FocusSegmentTable.open(connection,segmentId,id,now)
      result <- FocusSessionTable.find(connection,id).flatMap(IO.fromOption(_)(HttpError.NotFound("Focus session not found")))
    yield result
