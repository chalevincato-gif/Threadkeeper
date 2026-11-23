package services.academics.api
import cats.effect.IO
import services.academics.objects.*
import services.academics.tables.academicmilestone.AcademicMilestoneTable
import services.academics.utils.AcademicAccess
import services.commitments.objects.apiTypes.SimpleOkResponse
import services.system.HttpError
import services.system.api.APIMessage
import java.sql.Connection
final case class UnlinkAcademicMilestoneAPIMessage(milestoneId: AcademicMilestoneId,expectedVersion: Int) extends APIMessage[SimpleOkResponse]:
  def plan(connection: Connection): IO[SimpleOkResponse] =
    for
      old <- AcademicAccess.milestone(connection,milestoneId)
      removed <- AcademicMilestoneTable.unlink(connection,milestoneId,expectedVersion)
      _ <- IO.raiseUnless(removed)(HttpError.Conflict("Milestone changed"))
    yield SimpleOkResponse(true)
