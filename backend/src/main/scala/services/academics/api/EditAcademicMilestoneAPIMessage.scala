package services.academics.api
import cats.effect.IO
import services.academics.objects.*
import services.academics.tables.academicmilestone.AcademicMilestoneTable
import services.academics.utils.AcademicAccess
import services.system.HttpError
import services.system.api.APIMessage
import java.sql.Connection
final case class EditAcademicMilestoneAPIMessage(milestoneId: AcademicMilestoneId,kind: AcademicKind,parentId: Option[AcademicMilestoneId],expectedVersion: Int) extends APIMessage[AcademicMilestoneRecord]:
  def plan(connection: Connection): IO[AcademicMilestoneRecord] =
    for
      old <- AcademicAccess.milestone(connection,milestoneId)
      _ <- IO.raiseUnless(old.version==expectedVersion)(HttpError.Conflict("Milestone changed"))
      all <- AcademicMilestoneTable.list(connection)
      _ <- IO.fromEither(AcademicAccess.parent(all,milestoneId,old.courseId,parentId))
      saved <- AcademicMilestoneTable.update(connection,old.copy(kind=kind,parentId=parentId))
    yield saved
