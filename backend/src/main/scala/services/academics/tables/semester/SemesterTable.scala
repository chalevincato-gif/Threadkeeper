package services.academics.tables.semester
import cats.effect.{IO, Resource}
import io.circe.Json
import io.circe.parser.parse
import services.academics.objects.*
import services.commitments.objects.CommitmentId
import java.sql.{Connection, PreparedStatement, ResultSet}
import java.util.UUID
object SemesterTable:
  private val listSql = "select id,name,start_date,end_date,zone_id,archived,version from academic_semesters order by id"
  def list(connection: Connection): IO[List[SemesterRecord]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(listSql))).use(s =>
      Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use { rows =>
        def remaining: IO[List[SemesterRecord]] = IO.blocking(rows.next()).flatMap(more =>
          if !more then IO.pure(Nil) else IO.blocking(readRow(rows)).flatMap(row => remaining.map(row :: _)))
        remaining
      })
  private val findSql = "select id,name,start_date,end_date,zone_id,archived,version from academic_semesters where id=? for update"
  def findForUpdate(connection: Connection, id: SemesterId): IO[Option[SemesterRecord]] =
    query(connection,findSql)(_.setObject(1,id.value))
  private val insertSql = "insert into academic_semesters(id,name,start_date,end_date,zone_id,archived) values(?,?,?,?,?,?) returning id,name,start_date,end_date,zone_id,archived,version"
  def insert(connection: Connection, r: SemesterRecord): IO[SemesterRecord] =
    query(connection,insertSql) { statement =>
      statement.setObject(1,r.semesterId.value)
      statement.setString(2,r.name)
      statement.setDate(3,java.sql.Date.valueOf(r.startDate))
      statement.setDate(4,java.sql.Date.valueOf(r.endDate))
      statement.setString(5,r.zoneId)
      statement.setBoolean(6,r.archived)
    }.flatMap(value=>IO.fromOption(value)(new IllegalStateException("Insert returned no record")))
  private val updateSql = "update academic_semesters set name=?,start_date=?,end_date=?,zone_id=?,archived=?,version=version+1 where id=? and version=? returning id,name,start_date,end_date,zone_id,archived,version"
  def update(connection: Connection, r: SemesterRecord): IO[SemesterRecord] =
    query(connection,updateSql) { statement =>
      statement.setString(1,r.name)
      statement.setDate(2,java.sql.Date.valueOf(r.startDate))
      statement.setDate(3,java.sql.Date.valueOf(r.endDate))
      statement.setString(4,r.zoneId)
      statement.setBoolean(5,r.archived)
      statement.setObject(6,r.semesterId.value)
      statement.setInt(7,r.version)
    }.flatMap(value=>IO.fromOption(value)(services.system.HttpError.Conflict("Record changed; refresh and retry")))
  private val exportSql = "select coalesce(jsonb_agg(to_jsonb(t) order by id),'[]'::jsonb)::text from academic_semesters t"
  def exportJson(connection: Connection): IO[Json] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(exportSql))).use(s =>
      Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use(rows =>
        IO.blocking {rows.next();rows.getString(1)}.flatMap(value=>IO.fromEither(parse(value)))))

  private def query(connection: Connection, sql: String)(bind: PreparedStatement=>Unit): IO[Option[SemesterRecord]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(sql))).use(s =>
      IO.blocking(bind(s)) *> Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use(rows =>
        IO.blocking(if rows.next() then Some(readRow(rows)) else None)))
  private def readRow(rows: ResultSet): SemesterRecord = SemesterRecord(SemesterId(rows.getObject("id",classOf[UUID])),rows.getString("name"),rows.getDate("start_date").toLocalDate,rows.getDate("end_date").toLocalDate,rows.getString("zone_id"),rows.getBoolean("archived"),rows.getInt("version"))
