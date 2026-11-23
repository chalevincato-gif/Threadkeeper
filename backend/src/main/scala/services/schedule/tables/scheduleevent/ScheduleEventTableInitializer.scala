package services.schedule.tables.scheduleevent
import cats.effect.{IO, Resource}
import cats.syntax.all.*
import java.sql.Connection

object ScheduleEventTableInitializer:
  private val initSql = """
    create table if not exists schedule_events (
      id uuid primary key, title varchar(200) not null check (length(trim(title)) > 0),
      kind text not null check (kind in ('class','work','appointment','personal')),
      recurrence text not null check (recurrence in ('once','weekly')), zone_id text not null,
      starts_at timestamptz, ends_at timestamptz, weekday smallint,
      local_start time, local_end time, ends_next_day boolean, valid_from date, valid_until date,
      created_at timestamptz not null, updated_at timestamptz not null,
      check (
        (recurrence='once' and starts_at is not null and ends_at is not null and ends_at>starts_at
         and weekday is null and local_start is null and local_end is null and ends_next_day is null and valid_from is null and valid_until is null)
        or
        (recurrence='weekly' and starts_at is null and ends_at is null and weekday is not null and weekday between 1 and 7
         and local_start is not null and local_end is not null and local_start < time '24:00' and local_end < time '24:00'
         and ends_next_day is not null and valid_from is not null and (valid_until is null or valid_until>=valid_from)
         and local_end-local_start + case when ends_next_day then interval '1 day' else interval '0' end > interval '0'
         and local_end-local_start + case when ends_next_day then interval '1 day' else interval '0' end <= interval '1 day')
      )
    );
    create index if not exists schedule_once_window_idx on schedule_events(starts_at, ends_at) where recurrence='once';
    create index if not exists schedule_weekly_validity_idx on schedule_events(weekday, valid_from, valid_until) where recurrence='weekly';
    """
  def initialize(connection: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.createStatement())).use(s => IO.blocking(s.execute(initSql)).void)
