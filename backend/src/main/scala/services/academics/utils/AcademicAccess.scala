package services.academics.utils
import cats.effect.IO
import services.academics.objects.*
import services.academics.tables.semester.SemesterTable
import services.academics.tables.academiccourse.AcademicCourseTable
import services.academics.tables.academicmilestone.AcademicMilestoneTable
import services.system.HttpError
import java.sql.Connection
object AcademicAccess:
  private[academics] def semester(connection: Connection,id: SemesterId,active: Boolean = true): IO[SemesterRecord] =
    SemesterTable.findForUpdate(connection,id).flatMap(value=>IO.fromOption(value)(HttpError.NotFound("Semester not found"))).flatTap(record=>
      IO.raiseWhen(active && record.archived)(HttpError.Conflict("Semester is archived")))
  private[academics] def course(connection: Connection,id: AcademicCourseId,active: Boolean = true): IO[AcademicCourseRecord] =
    for
      all <- AcademicCourseTable.list(connection)
      found <- IO.fromOption(all.find(_.courseId==id))(HttpError.NotFound("Course not found"))
      _ <- semester(connection,found.semesterId,active)
      locked <- AcademicCourseTable.findForUpdate(connection,id).flatMap(value=>IO.fromOption(value)(HttpError.NotFound("Course not found")))
      _ <- IO.raiseWhen(active && locked.archived)(HttpError.Conflict("Course is archived"))
    yield locked
  private[academics] def milestone(connection: Connection,id: AcademicMilestoneId,active: Boolean = true): IO[AcademicMilestoneRecord] =
    for
      all <- AcademicMilestoneTable.list(connection)
      found <- IO.fromOption(all.find(_.milestoneId==id))(HttpError.NotFound("Milestone not found"))
      _ <- course(connection,found.courseId,active)
      locked <- AcademicMilestoneTable.findForUpdate(connection,id).flatMap(value=>IO.fromOption(value)(HttpError.NotFound("Milestone not found")))
    yield locked
  private[academics] def parent(all: List[AcademicMilestoneRecord],id: AcademicMilestoneId,courseId: AcademicCourseId,parentId: Option[AcademicMilestoneId]): Either[HttpError,Unit] =
    Either.cond(parentId.forall(parent=>parent!=id && all.exists(p=>p.milestoneId==parent && p.courseId==courseId && p.parentId.isEmpty)) &&
      !(parentId.nonEmpty && all.exists(_.parentId.contains(id))),(),HttpError.BadRequest("Stages must belong to a root milestone in the same course"))
