package services.schedule.tables.scheduleexception
import cats.effect.{IO, Resource}
import services.schedule.objects.*
import java.sql.{Connection, Timestamp, Types}
import java.time.LocalDate
import java.util.UUID
object ScheduleExceptionTable:
  private val relevantSql = """select x.* from schedule_event_exceptions x join schedule_events e on e.id=x.event_id
    where (x.original_date between (?::timestamptz at time zone e.zone_id)::date-1 and (?::timestamptz at time zone e.zone_id)::date)
    or (x.replacement_start < ? and x.replacement_end > ?) order by x.event_id,x.original_date"""
  def relevant(c: Connection, window: TimeInterval): IO[List[ScheduleException]] =
    Resource.fromAutoCloseable(IO.blocking(c.prepareStatement(relevantSql))).use(s =>
      IO.blocking {
        s.setTimestamp(1,Timestamp.from(window.start)); s.setTimestamp(2,Timestamp.from(window.end))
        s.setTimestamp(3,Timestamp.from(window.end)); s.setTimestamp(4,Timestamp.from(window.start))
      } *> Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use { rows =>
        def remaining(acc: List[ScheduleException]): IO[List[ScheduleException]] = IO.blocking(rows.next()).flatMap {
          case false => IO.pure(acc.reverse)
          case true => IO.blocking {
            ScheduleException(ScheduleEventId(rows.getObject("event_id",classOf[UUID])),rows.getObject("original_date",classOf[LocalDate]),
              Option(rows.getTimestamp("replacement_start")).map(start => TimeInterval(start.toInstant,rows.getTimestamp("replacement_end").toInstant)))
          }.flatMap(x => remaining(x::acc))
        }
        remaining(Nil)
      })
  private val putSql = """insert into tk_data.schedule_event_exceptions(owner_id,event_id,original_date,replacement_start,replacement_end) values(tk_auth.current_user_id(),?,?,?,?)
    on conflict(owner_id,event_id,original_date) do update set replacement_start=excluded.replacement_start,replacement_end=excluded.replacement_end
    where tk_data.schedule_event_exceptions.owner_id=tk_auth.current_user_id()"""
  def put(c: Connection, value: ScheduleException): IO[ScheduleException] =
    Resource.fromAutoCloseable(IO.blocking(c.prepareStatement(putSql))).use(s => IO.blocking {
      s.setObject(1,value.eventId.value); s.setObject(2,value.originalDate)
      s.setNull(3,Types.TIMESTAMP_WITH_TIMEZONE); s.setNull(4,Types.TIMESTAMP_WITH_TIMEZONE)
      value.replacement.foreach(i => {s.setTimestamp(3,Timestamp.from(i.start));s.setTimestamp(4,Timestamp.from(i.end))})
      s.executeUpdate()
    }).as(value)
  private val removeSql = "delete from schedule_event_exceptions where event_id=? and original_date=?"
  def remove(c: Connection, id: ScheduleEventId, date: LocalDate): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(c.prepareStatement(removeSql))).use(s => IO.blocking {s.setObject(1,id.value);s.setObject(2,date);s.executeUpdate()}).void
  private val hasSql = "select exists(select 1 from schedule_event_exceptions where event_id=?)"
  def has(c: Connection, id: ScheduleEventId): IO[Boolean] =
    Resource.fromAutoCloseable(IO.blocking(c.prepareStatement(hasSql))).use(s => IO.blocking(s.setObject(1,id.value)) *>
      Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use(r => IO.blocking {r.next();r.getBoolean(1)}))
  private val exportJsonSql = "select coalesce(jsonb_agg(to_jsonb(t) order by event_id,original_date),'[]'::jsonb)::text from schedule_event_exceptions t"
  def exportJson(c: Connection): IO[io.circe.Json] =
    Resource.fromAutoCloseable(IO.blocking(c.prepareStatement(exportJsonSql))).use(s =>
      Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use(r => IO.blocking {r.next();r.getString(1)}.flatMap(v => IO.fromEither(io.circe.parser.parse(v)))))
