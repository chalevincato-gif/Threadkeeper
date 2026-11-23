package services.focus.tables.focussegment

import cats.effect.{IO, Resource}
import java.sql.{Connection, Timestamp}
import java.time.Instant
import java.util.UUID

object FocusSegmentTable:
  private val windowIndexesSql = "create index if not exists focus_segment_started_idx on focus_session_segments(started_at); create index if not exists focus_segment_ended_idx on focus_session_segments(ended_at) where ended_at is not null"
  def addWindowIndexes(connection: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.createStatement())).use(s => IO.blocking(s.execute(windowIndexesSql))).void

  private val exportJsonSql = "select coalesce(jsonb_agg(to_jsonb(t) order by to_jsonb(t)::text),'[]'::jsonb)::text from focus_session_segments t"
  def exportJson(connection: java.sql.Connection): cats.effect.IO[io.circe.Json] =
    cats.effect.Resource.fromAutoCloseable(cats.effect.IO.blocking(connection.prepareStatement(exportJsonSql))).use(s =>
      cats.effect.Resource.fromAutoCloseable(cats.effect.IO.blocking(s.executeQuery())).use(r =>
        cats.effect.IO.blocking { r.next(); r.getString(1) }.flatMap(value =>
          cats.effect.IO.fromEither(io.circe.parser.parse(value)))))

  private val intersectingSql = "select focus_session_id,started_at,ended_at from focus_session_segments where started_at < ? and (ended_at is null or ended_at > ?) order by started_at,id"
  def intersecting(connection: Connection, start: Instant, end: Instant): IO[List[services.focus.objects.FocusSegment]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(intersectingSql))).use { s =>
      IO.blocking { s.setTimestamp(1,Timestamp.from(end)); s.setTimestamp(2,Timestamp.from(start)) } *>
      Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use { rows =>
        def read: IO[List[services.focus.objects.FocusSegment]] = IO.blocking(rows.next()).flatMap {
          case false => IO.pure(Nil)
          case true => IO.blocking(services.focus.objects.FocusSegment(rows.getObject(1,classOf[UUID]),rows.getTimestamp(2).toInstant,Option(rows.getTimestamp(3)).map(_.toInstant))).flatMap(head => read.map(head :: _))
        }
        read
      }
    }

  private val listSql = "select focus_session_id,started_at,ended_at from focus_session_segments order by started_at,id"
  def list(connection: Connection): IO[List[services.focus.objects.FocusSegment]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(listSql))).use(s =>
      Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use { rows =>
        def read: IO[List[services.focus.objects.FocusSegment]] = IO.blocking(rows.next()).flatMap {
          case false => IO.pure(Nil)
          case true => IO.blocking(services.focus.objects.FocusSegment(rows.getObject(1,classOf[UUID]),rows.getTimestamp(2).toInstant,Option(rows.getTimestamp(3)).map(_.toInstant))).flatMap(head => read.map(head :: _))
        }
        read
      })

  private val openSql = "insert into focus_session_segments(id,focus_session_id,started_at) values (?,?,?)"
  def open(connection: Connection, id: UUID, sessionId: UUID, now: Instant): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(openSql))).use(s => IO.blocking {
      s.setObject(1,id); s.setObject(2,sessionId); s.setTimestamp(3,Timestamp.from(now)); s.executeUpdate()
    }).void

  private val closeSql = """update focus_session_segments
    set ended_at=greatest(?,started_at + interval '1 microsecond') where focus_session_id=? and ended_at is null"""
  def close(connection: Connection, sessionId: UUID, now: Instant): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(closeSql))).use(s => IO.blocking {
      s.setTimestamp(1,Timestamp.from(now)); s.setObject(2,sessionId); s.executeUpdate()
    }).void
