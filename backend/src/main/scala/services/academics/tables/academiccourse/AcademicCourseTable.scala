package services.academics.tables.academiccourse
import cats.effect.{IO, Resource}
import io.circe.Json
import io.circe.parser.parse
import services.academics.objects.*
import services.commitments.objects.CommitmentId
import java.sql.{Connection, PreparedStatement, ResultSet}
import java.util.UUID
object AcademicCourseTable:
  private val listSql = "select id,semester_id,name,code,lecturer,colour,archived,version from academic_courses order by id"
  def list(connection: Connection): IO[List[AcademicCourseRecord]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(listSql))).use(s =>
      Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use { rows =>
        def remaining: IO[List[AcademicCourseRecord]] = IO.blocking(rows.next()).flatMap(more =>
          if !more then IO.pure(Nil) else IO.blocking(readRow(rows)).flatMap(row => remaining.map(row :: _)))
        remaining
      })
  private val findSql = "select id,semester_id,name,code,lecturer,colour,archived,version from academic_courses where id=? for update"
  def findForUpdate(connection: Connection, id: AcademicCourseId): IO[Option[AcademicCourseRecord]] =
    query(connection,findSql)(_.setObject(1,id.value))
  private val insertSql = "insert into academic_courses(id,semester_id,name,code,lecturer,colour,archived) values(?,?,?,?,?,?,?) returning id,semester_id,name,code,lecturer,colour,archived,version"
  def insert(connection: Connection, r: AcademicCourseRecord): IO[AcademicCourseRecord] =
    query(connection,insertSql) { statement =>
      statement.setObject(1,r.courseId.value)
      statement.setObject(2,r.semesterId.value)
      statement.setString(3,r.name)
      statement.setString(4,r.code)
      statement.setString(5,r.lecturer)
      statement.setString(6,AcademicColour.toString(r.colour))
      statement.setBoolean(7,r.archived)
    }.flatMap(value=>IO.fromOption(value)(new IllegalStateException("Insert returned no record")))
  private val updateSql = "update academic_courses set semester_id=?,name=?,code=?,lecturer=?,colour=?,archived=?,version=version+1 where id=? and version=? returning id,semester_id,name,code,lecturer,colour,archived,version"
  def update(connection: Connection, r: AcademicCourseRecord): IO[AcademicCourseRecord] =
    query(connection,updateSql) { statement =>
      statement.setObject(1,r.semesterId.value)
      statement.setString(2,r.name)
      statement.setString(3,r.code)
      statement.setString(4,r.lecturer)
      statement.setString(5,AcademicColour.toString(r.colour))
      statement.setBoolean(6,r.archived)
      statement.setObject(7,r.courseId.value)
      statement.setInt(8,r.version)
    }.flatMap(value=>IO.fromOption(value)(services.system.HttpError.Conflict("Record changed; refresh and retry")))
  private val exportSql = "select coalesce(jsonb_agg(to_jsonb(t) order by id),'[]'::jsonb)::text from academic_courses t"
  def exportJson(connection: Connection): IO[Json] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(exportSql))).use(s =>
      Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use(rows =>
        IO.blocking {rows.next();rows.getString(1)}.flatMap(value=>IO.fromEither(parse(value)))))

  private def query(connection: Connection, sql: String)(bind: PreparedStatement=>Unit): IO[Option[AcademicCourseRecord]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(sql))).use(s =>
      IO.blocking(bind(s)) *> Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use(rows =>
        IO.blocking(if rows.next() then Some(readRow(rows)) else None)))
  private def readRow(rows: ResultSet): AcademicCourseRecord = AcademicCourseRecord(AcademicCourseId(rows.getObject("id",classOf[UUID])),SemesterId(rows.getObject("semester_id",classOf[UUID])),rows.getString("name"),rows.getString("code"),rows.getString("lecturer"),AcademicColour.fromString(rows.getString("colour")).fold(error=>throw new IllegalStateException(error),identity),rows.getBoolean("archived"),rows.getInt("version"))
