package services.schedule.tables.scheduleexception
import cats.effect.{IO, Resource}
import java.sql.Connection
object ScheduleExceptionTableInitializer:
  private val initializeSql = """create table if not exists schedule_event_exceptions (
    event_id uuid not null references schedule_events(id) on delete cascade,
    original_date date not null, replacement_start timestamptz, replacement_end timestamptz,
    primary key(event_id,original_date),
    check ((replacement_start is null and replacement_end is null) or
      (replacement_start is not null and replacement_end is not null and replacement_end>replacement_start)));
    create index if not exists schedule_exception_window_idx on schedule_event_exceptions(replacement_start,replacement_end)
      where replacement_start is not null"""
  def initialize(c: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(c.createStatement())).use(s => IO.blocking(s.execute(initializeSql))).void
