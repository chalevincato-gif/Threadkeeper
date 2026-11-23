package services.focus.tables.focussession

import cats.effect.{IO, Resource}
import cats.syntax.all.*
import services.focus.objects.{FocusSession, FocusStatus}
import services.commitments.objects.CommitmentId
import java.sql.{Connection, ResultSet, Timestamp}
import java.time.Instant
import java.util.UUID

object FocusSessionTable:
  private val activeIndexSql = "create index if not exists focus_unfinished_started_idx on focus_sessions(started_at desc) where status <> 'completed'"
  def addActiveIndex(connection: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.createStatement())).use(s => IO.blocking(s.execute(activeIndexSql))).void

  private val reviewTotalsSql = """select f.commitment_id,sum(extract(epoch from(coalesce(s.ended_at,statement_timestamp())-s.started_at)))/60.0
    from focus_sessions f join focus_session_segments s on s.focus_session_id=f.id
    where f.commitment_id in(select f2.commitment_id from focus_sessions f2 join focus_session_segments s2 on s2.focus_session_id=f2.id
      where s2.started_at < ? and (s2.ended_at is null or s2.ended_at > ?)) group by f.commitment_id"""
  def lifetimeMinutesForReview(connection: Connection, start: Instant, end: Instant): IO[Map[CommitmentId,Double]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(reviewTotalsSql))).use { s =>
      IO.blocking {s.setTimestamp(1,Timestamp.from(end));s.setTimestamp(2,Timestamp.from(start))} *>
      Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use { r =>
        def read: IO[List[(CommitmentId,Double)]] = IO.blocking(r.next()).flatMap {
          case false => IO.pure(Nil)
          case true => IO.blocking(CommitmentId(r.getObject(1,classOf[UUID])) -> r.getDouble(2)).flatMap(head => read.map(head :: _))
        }
        read.map(_.toMap)
      }
    }

  private val activeSql = "select f.*, statement_timestamp() as measured_at, coalesce((select sum(extract(epoch from(coalesce(s.ended_at,statement_timestamp())-s.started_at))) from focus_session_segments s where s.focus_session_id=f.id),0) as actual_seconds from focus_sessions f where f.status <> 'completed' order by f.started_at desc,f.id"
  def active(connection: Connection): IO[List[FocusSession]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(activeSql))).use(s =>
      Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use(readAll))

  private val findSql = "select f.*, statement_timestamp() as measured_at, coalesce((select sum(extract(epoch from(coalesce(s.ended_at,statement_timestamp())-s.started_at))) from focus_session_segments s where s.focus_session_id=f.id),0) as actual_seconds from focus_sessions f where f.id=?"
  def find(connection: Connection, id: UUID): IO[Option[FocusSession]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(findSql))).use(s =>
      IO.blocking(s.setObject(1,id)) *> Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use(readAll).map(_.headOption))

  private val byCommitmentSql = "select f.*, statement_timestamp() as measured_at, coalesce((select sum(extract(epoch from(coalesce(s.ended_at,statement_timestamp())-s.started_at))) from focus_session_segments s where s.focus_session_id=f.id),0) as actual_seconds from focus_sessions f where f.commitment_id=? order by f.started_at desc,f.id"
  def byCommitment(connection: Connection, id: CommitmentId): IO[List[FocusSession]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(byCommitmentSql))).use(s =>
      IO.blocking(s.setObject(1,id.value)) *> Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use(readAll))

  private val totalsSql = "select f.commitment_id,sum(extract(epoch from (coalesce(s.ended_at,statement_timestamp())-s.started_at)))/60.0 from focus_sessions f join focus_session_segments s on s.focus_session_id=f.id where f.commitment_id is not null group by f.commitment_id"
  def lifetimeMinutes(connection: Connection): IO[Map[CommitmentId,Double]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(totalsSql))).use(s =>
      Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use { r =>
        def read: IO[List[(CommitmentId,Double)]] = IO.blocking(r.next()).flatMap {
          case false => IO.pure(Nil)
          case true => IO.blocking(CommitmentId(r.getObject(1,classOf[UUID])) -> r.getDouble(2)).flatMap(head => read.map(head :: _))
        }
        read.map(_.toMap)
      })

  private val reviewSql = """select f.*, statement_timestamp() as measured_at,
    coalesce((select sum(extract(epoch from(coalesce(s.ended_at,statement_timestamp())-s.started_at))) from focus_session_segments s where s.focus_session_id=f.id),0) as actual_seconds
    from focus_sessions f where exists(select 1 from focus_session_segments s3 where s3.focus_session_id=f.id and s3.started_at < ? and (s3.ended_at is null or s3.ended_at > ?))
    order by f.started_at desc,f.id"""
  def forReview(connection: Connection, start: Instant, end: Instant): IO[List[FocusSession]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(reviewSql))).use { s =>
      IO.blocking { s.setTimestamp(1,Timestamp.from(end));s.setTimestamp(2,Timestamp.from(start)) } *>
        Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use(readAll)
    }

  private val runningSql = "select exists(select 1 from focus_sessions where status='running')"
  def hasRunning(connection: Connection): IO[Boolean] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(runningSql))).use(s =>
      Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use(r => IO.blocking { r.next();r.getBoolean(1) }))

  private val exportJsonSql = "select coalesce(jsonb_agg(to_jsonb(t) order by to_jsonb(t)::text),'[]'::jsonb)::text from focus_sessions t"
  def exportJson(connection: java.sql.Connection): cats.effect.IO[io.circe.Json] =
    cats.effect.Resource.fromAutoCloseable(cats.effect.IO.blocking(connection.prepareStatement(exportJsonSql))).use(s =>
      cats.effect.Resource.fromAutoCloseable(cats.effect.IO.blocking(s.executeQuery())).use(r =>
        cats.effect.IO.blocking { r.next(); r.getString(1) }.flatMap(value =>
          cats.effect.IO.fromEither(io.circe.parser.parse(value)))))

  private val lockSql = "select pg_advisory_xact_lock(hashtextextended(tk_auth.current_user_id()::text,82417933))"
  def lock(connection: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(lockSql))).use(s =>
      IO.blocking(s.execute())).void

  private val listSql = """
    select f.*, clock_timestamp() as measured_at,
      coalesce((select sum(extract(epoch from (coalesce(s.ended_at, clock_timestamp()) - s.started_at)))
        from focus_session_segments s where s.focus_session_id=f.id),0) as actual_seconds
    from focus_sessions f order by f.started_at desc, f.id
  """
  def list(connection: Connection): IO[List[FocusSession]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(listSql))).use(s =>
      Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use(readAll))

  private val insertSql = """insert into focus_sessions
    (id,commitment_id,commitment_title_snapshot,status,started_at,created_at,updated_at)
    values (?,?,?,'running',?,?,?)"""
  def insert(connection: Connection, id: UUID, commitmentId: CommitmentId, title: String, now: Instant): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(insertSql))).use(s => IO.blocking {
      s.setObject(1,id); s.setObject(2,commitmentId.value); s.setString(3,title)
      s.setTimestamp(4,Timestamp.from(now)); s.setTimestamp(5,Timestamp.from(now)); s.setTimestamp(6,Timestamp.from(now))
      s.executeUpdate()
    }).void

  private val statusSql = "update focus_sessions set status=?, ended_at=?, updated_at=? where id=?"
  def setStatus(connection: Connection, id: UUID, status: FocusStatus, now: Instant): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(statusSql))).use(s => IO.blocking {
      s.setString(1,FocusStatus.toString(status))
      s.setTimestamp(2,if status == FocusStatus.Completed then Timestamp.from(now) else null)
      s.setTimestamp(3,Timestamp.from(now)); s.setObject(4,id); s.executeUpdate()
    }).void

  private def readAll(rows: ResultSet): IO[List[FocusSession]] =
    IO.blocking(rows.next()).flatMap {
      case false => IO.pure(Nil)
      case true => IO.blocking {
        FocusSession(rows.getObject("id",classOf[UUID]),
          Option(rows.getObject("commitment_id",classOf[UUID])).map(CommitmentId.apply),
          rows.getString("commitment_title_snapshot"),
          FocusStatus.fromString(rows.getString("status")).fold(e => throw new IllegalStateException(e),identity),
          rows.getTimestamp("started_at").toInstant, Option(rows.getTimestamp("ended_at")).map(_.toInstant),
          rows.getDouble("actual_seconds"), rows.getTimestamp("measured_at").toInstant)
      }.flatMap(head => readAll(rows).map(head :: _))
    }
