package services.system.ownership

import cats.effect.{IO, Resource}
import io.circe.Json
import java.sql.Connection
import java.time.Instant
import services.system.{DatabaseSession,HttpError}

object OwnedExport:
  def requirePermit(c: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(c.createStatement())).use(s =>
      Resource.fromAutoCloseable(IO.blocking(s.executeQuery("select current_setting('threadkeeper.export_allowed',true)='true'"))).use(r =>
        IO.blocking {r.next();r.getBoolean(1)}.flatMap(ok => IO.raiseUnless(ok)(HttpError.Forbidden("Export authorization required")))))
  final case class RateLimited() extends RuntimeException
  // Explicit field approval. New schema columns are never automatically exported.
  val fields: Map[String,String] = Map(
    "commitments" -> "id,title,description,area,status,priority,deadline,consequence_of_delay,next_action,next_action_date,plan_b,created_at,updated_at,estimated_minutes",
    "dependencies" -> "commitment_id,blocking_commitment_id,created_at",
    "waiting_items" -> "id,commitment_id,person_or_organization,expected_description,request_date,follow_up_date,last_follow_up_date,status,created_at,updated_at",
    "friction_obstacles" -> "id,commitment_id,category,description,impact,resolved,created_at",
    "whatif_comparisons" -> "id,commitment_id,option_a,option_b,effort_a,effort_b,impact_a,impact_b,created_at",
    "schedule_events" -> "id,title,kind,recurrence,zone_id,starts_at,ends_at,weekday,local_start,local_end,ends_next_day,valid_from,valid_until,created_at,updated_at",
    "schedule_event_exceptions" -> "event_id,original_date,replacement_start,replacement_end",
    "focus_sessions" -> "id,commitment_id,commitment_title_snapshot,status,started_at,ended_at,created_at,updated_at",
    "focus_session_segments" -> "id,focus_session_id,started_at,ended_at",
    "commitment_completion_events" -> "id,commitment_id,source_commitment_id,commitment_title_snapshot,completed_at",
    "commitment_study_events" -> "id,commitment_id,source_commitment_id,before_data,after_data,recorded_at",
    "reward_milestones" -> "id,commitment_id,source_commitment_id,task_title_snapshot,baseline_completion_event_id,completion_event_id,achieved_at,archived_at,created_at,version",
    "reward_choices" -> "id,milestone_id,description,position",
    "reward_claims" -> "milestone_id,choice_id,completion_event_id,request_id,claimed_at",
    "academic_semesters" -> "id,name,start_date,end_date,zone_id,archived,version",
    "academic_courses" -> "id,semester_id,name,code,lecturer,colour,archived,version",
    "academic_milestones" -> "id,course_id,commitment_id,kind,parent_id,version")

  def authorize(user: UserContext): IO[Unit] = IO.realTimeInstant.flatMap { now =>
    IO.raiseUnless(user.authenticatedAt.isAfter(now.minusSeconds(300)) && !user.authenticatedAt.isAfter(now.plusSeconds(30)))(
      HttpError.Forbidden("Sign in again before exporting")) *>
      DatabaseSession.withTransactionConnection { c =>
        Resource.fromAutoCloseable(IO.blocking(c.prepareStatement("""insert into tk_auth.export_limits(user_id,next_allowed_at) values(?,clock_timestamp()+interval '60 seconds')
          on conflict(user_id) do update set next_allowed_at=excluded.next_allowed_at where tk_auth.export_limits.next_allowed_at<=clock_timestamp() returning user_id"""))).use(s =>
          IO.blocking(s.setObject(1,user.id)) *> Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use(r =>
            IO.blocking(r.next()).flatMap(ok => IO.raiseUnless(ok)(RateLimited()))))
      }
  }
  def table(c: Connection,name: String): IO[Json] =
    val approved = fields(name).split(",").toList
    val stringIds = Set("completion_event_id","baseline_completion_event_id") ++ (if Set("commitment_completion_events","commitment_study_events")(name) then Set("id") else Set.empty[String])
    val projection=approved.map(f => s"'$f',t.$f" + (if stringIds(f) then "::text" else "")).mkString(",")
    val sql=s"select coalesce(jsonb_agg(jsonb_build_object($projection) order by to_jsonb(t)::text),'[]'::jsonb)::text from public.$name t"
    Resource.fromAutoCloseable(IO.blocking(c.createStatement())).use(s =>
      Resource.fromAutoCloseable(IO.blocking(s.executeQuery(sql))).use(r => IO.blocking {r.next();r.getString(1)}.flatMap(v => IO.fromEither(io.circe.parser.parse(v)))))
