package services.system.tables.migration
import cats.effect.{IO, Resource}
import services.academics.tables.semester.SemesterTableInitializer
import services.academics.tables.academiccourse.AcademicCourseTableInitializer
import services.academics.tables.academicmilestone.AcademicMilestoneTableInitializer
import java.sql.Connection
object AcademicsMigrationTable:
  private val appliedSql = "select version from schema_migrations where version=9"
  def applied(connection: Connection): IO[Boolean] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(appliedSql))).use(s =>
      Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use(r=>IO.blocking(r.next())))
  private val recordSql = "insert into schema_migrations(version) values(9)"
  private def record(connection: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(recordSql))).use(s=>IO.blocking(s.executeUpdate()).void)
  def upgrade(connection: Connection): IO[Unit] =
    applied(connection).flatMap(done=>if done then IO.unit else
      SemesterTableInitializer.initialize(connection) *> AcademicCourseTableInitializer.initialize(connection) *>
        AcademicMilestoneTableInitializer.initialize(connection) *> record(connection))
