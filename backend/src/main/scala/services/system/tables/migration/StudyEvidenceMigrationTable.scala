package services.system.tables.migration
import cats.effect.{IO,Resource}
import services.commitments.tables.commitmentstudyevent.CommitmentStudyEventTableInitializer
import java.sql.Connection
object StudyEvidenceMigrationTable:
  private val appliedSql = "select version from schema_migrations where version=10"
  def applied(connection: Connection): IO[Boolean] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(appliedSql))).use(s=>Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use(r=>IO.blocking(r.next())))
  private val recordSql = "insert into schema_migrations(version) values(10)"
  private def record(connection: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(recordSql))).use(s=>IO.blocking(s.executeUpdate()).void)
  def upgrade(connection: Connection): IO[Unit] =
    applied(connection).flatMap(done=>if done then IO.unit else CommitmentStudyEventTableInitializer.initialize(connection) *> record(connection))
