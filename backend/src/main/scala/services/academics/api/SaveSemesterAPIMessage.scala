package services.academics.api
import cats.effect.IO
import services.academics.objects.*
import services.academics.tables.semester.SemesterTable
import services.system.{HttpError}
import services.system.api.APIMessage
import java.sql.Connection
import java.time.{LocalDate,ZoneId}
final case class SaveSemesterAPIMessage(semesterId: SemesterId,name: String,startDate: LocalDate,endDate: LocalDate,zoneId: String,expectedVersion: Option[Int]) extends APIMessage[SemesterRecord]:
  def plan(connection: Connection): IO[SemesterRecord] =
    for
      _ <- IO.raiseUnless(name.trim.nonEmpty && name.trim.length<=120 && !endDate.isBefore(startDate) &&
        endDate.toEpochDay-startDate.toEpochDay<=365 && startDate.getYear>=1900 && endDate.getYear<=2200 &&
        ZoneId.getAvailableZoneIds.contains(zoneId))(HttpError.BadRequest("Check semester name, dates (up to one year) and timezone"))
      old <- SemesterTable.findForUpdate(connection,semesterId)
      proposed = SemesterRecord(semesterId,name.trim,startDate,endDate,zoneId,false,1)
      saved <- old match
        case None => IO.raiseWhen(expectedVersion.nonEmpty)(HttpError.Conflict("Semester no longer exists")) *> SemesterTable.insert(connection,proposed)
        case Some(record) if expectedVersion.isEmpty && record.copy(archived=false,version=1)==proposed => IO.pure(record)
        case Some(record) => IO.raiseUnless(!record.archived && expectedVersion.contains(record.version))(HttpError.Conflict("Semester changed or archived")) *>
          SemesterTable.update(connection,proposed.copy(version=record.version))
    yield saved
