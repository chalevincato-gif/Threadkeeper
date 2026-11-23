package services.academics.api
import cats.effect.IO
import services.academics.objects.*
import services.academics.tables.academiccourse.AcademicCourseTable
import services.academics.utils.AcademicAccess
import services.system.HttpError
import services.system.api.APIMessage
import java.sql.Connection
final case class SaveAcademicCourseAPIMessage(courseId: AcademicCourseId,semesterId: SemesterId,name: String,code: String,lecturer: String,colour: AcademicColour,expectedVersion: Option[Int]) extends APIMessage[AcademicCourseRecord]:
  def plan(connection: Connection): IO[AcademicCourseRecord] =
    for
      _ <- IO.raiseUnless(name.trim.nonEmpty && name.trim.length<=120 && code.trim.length<=30 && lecturer.trim.length<=120)(HttpError.BadRequest("Check course fields"))
      _ <- AcademicAccess.semester(connection,semesterId)
      old <- AcademicCourseTable.findForUpdate(connection,courseId)
      proposed = AcademicCourseRecord(courseId,semesterId,name.trim,code.trim.toUpperCase,lecturer.trim,colour,false,1)
      saved <- old match
        case None => IO.raiseWhen(expectedVersion.nonEmpty)(HttpError.Conflict("Course no longer exists")) *> AcademicCourseTable.insert(connection,proposed)
        case Some(record) if expectedVersion.isEmpty && record.copy(archived=false,version=1)==proposed => IO.pure(record)
        case Some(record) => IO.raiseUnless(record.semesterId==semesterId && !record.archived && expectedVersion.contains(record.version))(HttpError.Conflict("Course changed or archived")) *>
          AcademicCourseTable.update(connection,proposed.copy(version=record.version))
    yield saved
