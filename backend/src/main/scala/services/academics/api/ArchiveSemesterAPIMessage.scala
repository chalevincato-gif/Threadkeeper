package services.academics.api
import cats.effect.IO
import services.academics.objects.*
import services.academics.tables.semester.SemesterTable
import services.academics.utils.AcademicAccess
import services.system.HttpError
import services.system.api.APIMessage
import java.sql.Connection
final case class ArchiveSemesterAPIMessage(semesterId: SemesterId,expectedVersion: Int) extends APIMessage[SemesterRecord]:
  def plan(connection: Connection): IO[SemesterRecord] =
    for
      record <- AcademicAccess.semester(connection,semesterId,false)
      _ <- IO.raiseUnless(expectedVersion==record.version)(HttpError.Conflict("Record changed; refresh"))
      saved <- if record.archived then IO.pure(record) else SemesterTable.update(connection,record.copy(archived=true))
    yield saved
