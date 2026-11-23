package services.schedule.tables.scheduleevent
import cats.effect.{IO, Resource}
import services.schedule.objects.*
import java.sql.{Connection, PreparedStatement, ResultSet, Timestamp, Types}
import java.time.{DayOfWeek, Instant, LocalDate, LocalTime, ZoneId}
import java.util.UUID

object ScheduleEventTable:
  private val exportJsonSql = "select coalesce(jsonb_agg(to_jsonb(t) order by to_jsonb(t)::text),'[]'::jsonb)::text from schedule_events t"
  def exportJson(connection: java.sql.Connection): cats.effect.IO[io.circe.Json] =
    cats.effect.Resource.fromAutoCloseable(cats.effect.IO.blocking(connection.prepareStatement(exportJsonSql))).use(s =>
      cats.effect.Resource.fromAutoCloseable(cats.effect.IO.blocking(s.executeQuery())).use(r =>
        cats.effect.IO.blocking { r.next(); r.getString(1) }.flatMap(value =>
          cats.effect.IO.fromEither(io.circe.parser.parse(value)))))

  private val insertSql = """insert into schedule_events
    (title,kind,zone_id,recurrence,starts_at,ends_at,weekday,local_start,local_end,ends_next_day,valid_from,valid_until,id,created_at,updated_at)
    values (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)"""
  def insert(c: Connection, event: ScheduleEvent, now: Instant): IO[ScheduleEvent] =
    statement(c, insertSql).use(s => bind(s,event) *> IO.blocking {
      s.setObject(13,event.id.value); s.setTimestamp(14,Timestamp.from(now)); s.setTimestamp(15,Timestamp.from(now)); s.executeUpdate()
    }).as(event)

  private val updateSql = """update schedule_events set title=?,kind=?,zone_id=?,recurrence=?,starts_at=?,ends_at=?,weekday=?,local_start=?,local_end=?,ends_next_day=?,valid_from=?,valid_until=?,updated_at=? where id=?"""
  def update(c: Connection, event: ScheduleEvent, now: Instant): IO[Option[ScheduleEvent]] =
    statement(c,updateSql).use(s => bind(s,event) *> IO.blocking {
      s.setTimestamp(13,Timestamp.from(now)); s.setObject(14,event.id.value); s.executeUpdate()
    }).map(count => Option.when(count==1)(event))

  private val deleteSql = "delete from schedule_events where id=?"
  def delete(c: Connection, id: ScheduleEventId): IO[Boolean] =
    statement(c,deleteSql).use(s => IO.blocking { s.setObject(1,id.value); s.executeUpdate()==1 })

  // Filter validity in each event's own zone and include the previous start date.
  private val listSql = """select * from schedule_events where
    (recurrence='once' and starts_at < ? and ends_at > ?) or
    (recurrence='weekly' and valid_from <= (?::timestamptz at time zone zone_id)::date
      and (valid_until is null or valid_until >= (?::timestamptz at time zone zone_id)::date - 1)) order by id"""
  def list(c: Connection, window: TimeInterval): IO[List[ScheduleEvent]] =
    statement(c,listSql).use(s => IO.blocking {
      s.setTimestamp(1,Timestamp.from(window.end)); s.setTimestamp(2,Timestamp.from(window.start))
      s.setTimestamp(3,Timestamp.from(window.end)); s.setTimestamp(4,Timestamp.from(window.start))
    } *> Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use(rows => readRemaining(rows,Nil)))

  private val findSql = "select * from schedule_events where id=? for update"
  def find(c: Connection, id: ScheduleEventId): IO[Option[ScheduleEvent]] =
    statement(c,findSql).use(s => IO.blocking(s.setObject(1,id.value)) *>
      Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use(r => IO.blocking(r.next()).flatMap {
        case true => read(r).map(Some(_))
        case false => IO.pure(None)
      }))

  private def statement(c: Connection, sql: String): Resource[IO,PreparedStatement] =
    Resource.fromAutoCloseable(IO.blocking(c.prepareStatement(sql)))
  private def bind(s: PreparedStatement, event: ScheduleEvent): IO[Unit] = IO.blocking {
    s.setString(1,event.title); s.setString(2,EventKind.toString(event.kind)); s.setString(3,event.zoneId.getId)
    s.setNull(5,Types.TIMESTAMP_WITH_TIMEZONE); s.setNull(6,Types.TIMESTAMP_WITH_TIMEZONE)
    s.setNull(7,Types.SMALLINT); s.setNull(8,Types.TIME); s.setNull(9,Types.TIME)
    s.setNull(10,Types.BOOLEAN); s.setNull(11,Types.DATE); s.setNull(12,Types.DATE)
    event.recurrence match
      case Recurrence.Once(start,end) =>
        s.setString(4,"once"); s.setTimestamp(5,Timestamp.from(start)); s.setTimestamp(6,Timestamp.from(end))
      case Recurrence.Weekly(day,start,end,overnight,from,until) =>
        s.setString(4,"weekly"); s.setInt(7,day.getValue); s.setObject(8,start); s.setObject(9,end)
        s.setBoolean(10,overnight); s.setObject(11,from); until.foreach(s.setObject(12,_))
  }
  private def readRemaining(rows: ResultSet, acc: List[ScheduleEvent]): IO[List[ScheduleEvent]] =
    IO.blocking(rows.next()).flatMap {
      case false => IO.pure(acc.reverse)
      case true => read(rows).flatMap(event => readRemaining(rows,event::acc))
    }
  private def read(r: ResultSet): IO[ScheduleEvent] = IO.blocking {
    val recurrence = if r.getString("recurrence")=="once" then
      Recurrence.Once(r.getTimestamp("starts_at").toInstant,r.getTimestamp("ends_at").toInstant)
    else Recurrence.Weekly(DayOfWeek.of(r.getInt("weekday")),r.getObject("local_start",classOf[LocalTime]),r.getObject("local_end",classOf[LocalTime]),r.getBoolean("ends_next_day"),r.getObject("valid_from",classOf[LocalDate]),Option(r.getObject("valid_until",classOf[LocalDate])))
    (r.getObject("id",classOf[UUID]),r.getString("title"),r.getString("kind"),r.getString("zone_id"),recurrence)
  }.flatMap { case (id,title,kind,zone,recurrence) =>
    IO.fromEither(EventKind.fromString(kind).left.map(new IllegalStateException(_))).map(k => ScheduleEvent(ScheduleEventId(id),title,k,ZoneId.of(zone),recurrence))
  }
