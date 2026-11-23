package services.focus.tables.focussegment

import cats.effect.{IO, Resource}
import java.sql.Connection

object FocusSegmentTableInitializer:
  private val initializeSql = """
    create table if not exists focus_session_segments (
      id uuid primary key,
      focus_session_id uuid not null references focus_sessions(id) on delete cascade,
      started_at timestamptz not null,
      ended_at timestamptz,
      check (ended_at is null or ended_at > started_at)
    );
    create unique index if not exists focus_one_open_segment on focus_session_segments(focus_session_id) where ended_at is null;
    create index if not exists focus_segment_session_idx on focus_session_segments(focus_session_id);
    create or replace function validate_focus_open_segment() returns trigger language plpgsql as $$
    declare target uuid; expected integer; actual integer; segment_count integer;
    begin
      if TG_TABLE_NAME = 'focus_sessions' then target := NEW.id;
      elsif TG_OP = 'DELETE' then target := OLD.focus_session_id;
      else target := NEW.focus_session_id;
      end if;
      select case when status = 'running' then 1 else 0 end into expected from focus_sessions where id=target;
      if not found then return null; end if;
      select count(*) filter (where ended_at is null), count(*) into actual, segment_count from focus_session_segments where focus_session_id=target;
      if actual <> expected or segment_count = 0 then raise exception 'Focus status and segments disagree' using errcode='23514'; end if;
      return null;
    end $$;
    do $$ begin
      if not exists(select 1 from pg_trigger where tgname='focus_session_segment_consistency' and tgrelid='focus_sessions'::regclass) then
        create constraint trigger focus_session_segment_consistency after insert or update on focus_sessions
          deferrable initially deferred for each row execute function validate_focus_open_segment();
      end if;
      if not exists(select 1 from pg_trigger where tgname='focus_segment_session_consistency' and tgrelid='focus_session_segments'::regclass) then
        create constraint trigger focus_segment_session_consistency after insert or update or delete on focus_session_segments
          deferrable initially deferred for each row execute function validate_focus_open_segment();
      end if;
    end $$;
  """
  def initialize(connection: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.createStatement())).use(s =>
      IO.blocking(s.execute(initializeSql))).void
