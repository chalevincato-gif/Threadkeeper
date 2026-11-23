package services.academics.tables.academicmilestone
import cats.effect.{IO, Resource}
import io.circe.Json
import io.circe.parser.parse
import services.academics.objects.*
import services.commitments.objects.CommitmentId
import java.sql.{Connection, PreparedStatement, ResultSet}
import java.util.UUID
object AcademicMilestoneTable:
  private val listSql = "select id,course_id,commitment_id,kind,parent_id,version,creation_request from academic_milestones order by id"
  def list(connection: Connection): IO[List[AcademicMilestoneRecord]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(listSql))).use(s =>
      Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use { rows =>
        def remaining: IO[List[AcademicMilestoneRecord]] = IO.blocking(rows.next()).flatMap(more =>
          if !more then IO.pure(Nil) else IO.blocking(readRow(rows)).flatMap(row => remaining.map(row :: _)))
        remaining
      })
  private val findSql = "select id,course_id,commitment_id,kind,parent_id,version,creation_request from academic_milestones where id=? for update"
  def findForUpdate(connection: Connection, id: AcademicMilestoneId): IO[Option[AcademicMilestoneRecord]] =
    query(connection,findSql)(_.setObject(1,id.value))
  private val insertSql = "insert into academic_milestones(id,course_id,commitment_id,kind,parent_id,creation_request) values(?,?,?,?,?,?::jsonb) returning id,course_id,commitment_id,kind,parent_id,version,creation_request"
  def insert(connection: Connection, r: AcademicMilestoneRecord): IO[AcademicMilestoneRecord] =
    query(connection,insertSql) { statement =>
      statement.setObject(1,r.milestoneId.value)
      statement.setObject(2,r.courseId.value)
      statement.setObject(3,r.commitmentId.value)
      statement.setString(4,AcademicKind.toString(r.kind))
      statement.setObject(5,r.parentId.map(_.value).orNull)
      statement.setString(6,r.creationRequest.noSpaces)
    }.flatMap(value=>IO.fromOption(value)(new IllegalStateException("Insert returned no record")))
  private val updateSql = "update academic_milestones set course_id=?,commitment_id=?,kind=?,parent_id=?,version=version+1 where id=? and version=? returning id,course_id,commitment_id,kind,parent_id,version,creation_request"
  def update(connection: Connection, r: AcademicMilestoneRecord): IO[AcademicMilestoneRecord] =
    query(connection,updateSql) { statement =>
      statement.setObject(1,r.courseId.value)
      statement.setObject(2,r.commitmentId.value)
      statement.setString(3,AcademicKind.toString(r.kind))
      statement.setObject(4,r.parentId.map(_.value).orNull)
      statement.setObject(5,r.milestoneId.value)
      statement.setInt(6,r.version)
    }.flatMap(value=>IO.fromOption(value)(services.system.HttpError.Conflict("Record changed; refresh and retry")))
  private val exportSql = "select coalesce(jsonb_agg(to_jsonb(t) order by id),'[]'::jsonb)::text from academic_milestones t"
  def exportJson(connection: Connection): IO[Json] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(exportSql))).use(s =>
      Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use(rows =>
        IO.blocking {rows.next();rows.getString(1)}.flatMap(value=>IO.fromEither(parse(value)))))
  private val unlinkSql = "delete from academic_milestones where id=? and version=?"
  def unlink(connection: Connection, id: AcademicMilestoneId, version: Int): IO[Boolean] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(unlinkSql))).use(s =>
      IO.blocking {s.setObject(1,id.value);s.setInt(2,version);s.executeUpdate()==1})

  private def query(connection: Connection, sql: String)(bind: PreparedStatement=>Unit): IO[Option[AcademicMilestoneRecord]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(sql))).use(s =>
      IO.blocking(bind(s)) *> Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use(rows =>
        IO.blocking(if rows.next() then Some(readRow(rows)) else None)))
  private def readRow(rows: ResultSet): AcademicMilestoneRecord = AcademicMilestoneRecord(AcademicMilestoneId(rows.getObject("id",classOf[UUID])),AcademicCourseId(rows.getObject("course_id",classOf[UUID])),CommitmentId(rows.getObject("commitment_id",classOf[UUID])),AcademicKind.fromString(rows.getString("kind")).fold(error=>throw new IllegalStateException(error),identity),Option(rows.getObject("parent_id",classOf[UUID])).map(AcademicMilestoneId.apply),rows.getInt("version"),parse(rows.getString("creation_request")).fold(throw _,identity))
