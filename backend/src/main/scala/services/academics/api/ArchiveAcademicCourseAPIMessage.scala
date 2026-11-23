package services.academics.api
import cats.effect.IO
import services.academics.objects.*
import services.academics.tables.academiccourse.AcademicCourseTable
import services.academics.utils.AcademicAccess
import services.system.HttpError
import services.system.api.APIMessage
import java.sql.Connection
final case class ArchiveAcademicCourseAPIMessage(courseId: AcademicCourseId,expectedVersion: Int) extends APIMessage[AcademicCourseRecord]:
  def plan(connection: Connection): IO[AcademicCourseRecord] =
    for
      record <- AcademicAccess.course(connection,courseId,false)
      _ <- IO.raiseUnless(expectedVersion==record.version)(HttpError.Conflict("Record changed; refresh"))
      saved <- if record.archived then IO.pure(record) else AcademicCourseTable.update(connection,record.copy(archived=true))
    yield saved
