package services.system.ownership

import cats.effect.IO
import cats.syntax.all.*
import io.circe.Json
import io.circe.syntax.*
import java.sql.Connection
import java.time.{Instant,LocalDate,ZoneOffset}
import java.util.UUID
import java.nio.charset.StandardCharsets.UTF_8
import services.system.routes.ApiRouter

object D2Fixtures:
  def id(user: UserContext,key: String): String = UUID.nameUUIDFromBytes((user.id.toString+key).getBytes(UTF_8)).toString
  def value(s: String): Json=Json.fromString(s)
  def obj(values: (String,Json)*): Json=Json.obj(values*)
  def j(s: String): Json=io.circe.parser.parse(s).fold(throw _,identity)
  def api(name: String)=ApiRouter.registered.find(_.apiName==name.toLowerCase).get
  def seed(c: Connection,u: UserContext,label: String): IO[Unit] =
    val deadline=LocalDate.now(ZoneOffset.UTC).plusDays(7)
    def uid(key: String)=id(u,key)
    val roots=List("task","dependent","completed","wait-task","academic-task","unused-task","new-reward-task","reward-task","claim-task")
    for
      _ <- roots.traverse_(key => D2Database.exec(c,s"""insert into commitments(id,title,description,area,status,priority,deadline,consequence_of_delay,next_action,next_action_date,plan_b,created_at,updated_at,estimated_minutes)
        values('${uid(key)}','${label}_PRIVATE_$key','','work','active','high','$deadline','','Continue','${deadline.minusDays(2)}','',now(),now(),120)"""))
      _ <- D2Database.exec(c,s"""insert into dependencies values('${uid("dependent")}','${uid("task")}',now());
        insert into waiting_items values('${uid("waiting")}','${uid("wait-task")}','${label}_PRIVATE_contact','A synthetic response',(now() at time zone 'UTC')::date,(now() at time zone 'UTC')::date+1,null,'pending',now(),now());
        insert into friction_obstacles values('${uid("friction")}','${uid("task")}','time','${label}_PRIVATE_obstacle','medium',false,now());
        insert into whatif_comparisons values('${uid("comparison")}','${uid("task")}','${label}_PRIVATE_choice','Other option',2,3,4,3,now());
        insert into schedule_events(id,title,kind,recurrence,zone_id,starts_at,ends_at,created_at,updated_at)
          values('${uid("event")}','${label}_PRIVATE_event','class','once','UTC','${deadline.minusDays(6).atTime(10,0).toInstant(ZoneOffset.UTC)}','${deadline.minusDays(6).atTime(11,0).toInstant(ZoneOffset.UTC)}',now(),now());
        insert into schedule_event_exceptions values('${uid("event")}',(now() at time zone 'UTC')::date+1,null,null);
        insert into academic_semesters(id,name,start_date,end_date,zone_id) values('${uid("semester")}','${label}_PRIVATE_semester',(now() at time zone 'UTC')::date-7,(now() at time zone 'UTC')::date+80,'UTC');
        insert into academic_courses(id,semester_id,name,code,lecturer,colour) values('${uid("course")}','${uid("semester")}','${label}_PRIVATE_course','ECO','Tutor','sage');
        insert into academic_milestones(id,course_id,commitment_id,kind,creation_request) values('${uid("milestone")}','${uid("course")}','${uid("academic-task")}','assignment','{}');
        insert into focus_sessions(id,commitment_id,commitment_title_snapshot,status,started_at,created_at,updated_at)
          values('${uid("focus")}','${uid("task")}','${label}_PRIVATE_focus','paused',now()-interval '1 hour',now()-interval '1 hour',now());
        insert into focus_session_segments values('${uid("segment")}','${uid("focus")}',now()-interval '1 hour',now()-interval '30 minutes');
        insert into reward_milestones(id,commitment_id,source_commitment_id,task_title_snapshot,baseline_completion_event_id,created_at,creation_request)
          values('${uid("reward")}','${uid("reward-task")}','${uid("reward-task")}','${label}_PRIVATE_reward',0,now(),'{}'),
                ('${uid("claim-reward")}','${uid("claim-task")}','${uid("claim-task")}','${label}_PRIVATE_claim',0,now(),'{}');
        insert into reward_choices(id,milestone_id,description,position) values('${uid("choice")}','${uid("reward")}','${label}_PRIVATE_tea',0),('${uid("claim-choice")}','${uid("claim-reward")}','${label}_PRIVATE_book',0);
        update commitments set status='completed' where id in('${uid("completed")}','${uid("claim-task")}');
        """)
    yield ()

  def payload(c: Connection,u: UserContext,name: String): IO[Json] =
    def uid(key: String): Json=value(id(u,key))
    val today=LocalDate.now(ZoneOffset.UTC)
    val date=today.plusDays(1)
    val now=Instant.now()
    val window=obj("start"->value(date.atStartOfDay(ZoneOffset.UTC).toInstant.toString),"end"->value(date.plusDays(2).atStartOfDay(ZoneOffset.UTC).toInstant.toString))
    val task=j(s"""{"title":"Edited task","description":"Synthetic","area":"work","priority":"high","deadline":"${today.plusDays(7)}","consequenceOfDelay":"","nextAction":"Continue","nextActionDate":"$date","estimatedMinutes":120}""")
    val choices=j("""[{"description":"Tea"},{"description":"Walk"}]""")
    val recurrence=obj("Once"->obj("start"->value(date.atTime(10,0).toInstant(ZoneOffset.UTC).toString),"end"->value(date.atTime(11,0).toInstant(ZoneOffset.UTC).toString)))
    val scenario=j(s"""{"firstDate":"$date","days":7,"zoneId":"UTC","workingStart":"08:00","workingEnd":"22:00","dailyStudyMinutes":120,"studyDays":[1,2,3,4,5,6,7],"dayChanges":[],"taskChanges":[]}""")
    val plain: Json = name match
      case "createcommitmentapi" => task
      case "updatecommitmentapi" => task.deepMerge(obj("id"->uid("task")))
      case "completecommitmentapi" | "deletecommitmentapi" | "getcommitmentdetailapi" => obj("id"->uid("task"))
      case "reopencommitmentapi" => obj("id"->uid("completed"))
      case "changecommitmentstatusapi" => obj("id"->uid("task"),"status"->value("cancelled"))
      case "saveplanbapi" => obj("id"->uid("task"),"planB"->value("Take a smaller step"))
      case "listcommitmentsapi" => obj("keyword"->value(""),"assessmentDate"->value(today.toString))
      case "adddependencyapi" => obj("commitmentId"->uid("unused-task"),"blockingCommitmentId"->uid("task"))
      case "removedependencyapi" => obj("commitmentId"->uid("dependent"),"blockingCommitmentId"->uid("task"))
      case "createwaitingitemapi" => obj("commitmentId"->uid("unused-task"),"personOrOrganization"->value("Coordinator"),"expectedDescription"->value("Response"),"requestDate"->value(today.toString),"followUpDate"->value(date.toString))
      case "updatewaitingitemapi" => obj("id"->uid("waiting"),"personOrOrganization"->value("Coordinator"),"expectedDescription"->value("Response"),"requestDate"->value(today.toString),"followUpDate"->value(date.toString))
      case "markwaitingreceivedapi" => obj("id"->uid("waiting"))
      case "recordfollowupapi" => obj("id"->uid("waiting"),"followUpDate"->value(today.toString),"nextFollowUpDate"->value(date.toString))
      case "listwaitingitemsapi" => obj("pendingOnly"->true.asJson)
      case "getcommitmenttimesummaryapi" | "listcommitmentfocussessionsapi" | "startfocussessionapi" => obj("commitmentId"->uid("task"))
      case "pausefocussessionapi" | "resumefocussessionapi" | "completefocussessionapi" => obj("id"->uid("focus"))
      case "createwhatifcomparisonapi" => obj("commitmentId"->uid("task"),"optionA"->value("Small scope"),"optionB"->value("Large scope"),"effortA"->2.asJson,"effortB"->4.asJson,"impactA"->3.asJson,"impactB"->4.asJson)
      case "createfrictionapi" => obj("commitmentId"->uid("task"),"category"->value("time"),"description"->value("A short window"),"impact"->value("medium"))
      case "resolvefrictionapi" => obj("id"->uid("friction"))
      case "listfrictionapi" => obj("commitmentId"->uid("task"))
      case "getfocusreviewapi" => obj("weekStart"->value(today.minusDays(today.getDayOfWeek.getValue-1).toString),"zoneId"->value("UTC"),"workingStart"->value("08:00"),"workingEnd"->value("22:00"))
      case "getstudyintelligenceapi" => j("""{"zoneId":"UTC","historyDays":28,"workingStart":"08:00","workingEnd":"22:00","dailyStudyMinutes":120,"studyDays":[1,2,3,4,5]}""")
      case "getweeklyreviewapi" => obj("zoneId"->value("UTC"))
      case "getrecommendationapi" => j("""{"zoneId":"UTC","workingStart":"08:00","workingEnd":"22:00","starterMinutes":15,"minimumMinutes":5}""")
      case "gettaskrewardapi" => obj("commitmentId"->uid("reward-task"))
      case "createtaskrewardapi" => obj("milestoneId"->uid("new-reward"),"commitmentId"->uid("new-reward-task"),"choices"->choices)
      case "edittaskrewardapi" => obj("milestoneId"->uid("reward"),"expectedVersion"->1.asJson,"choices"->choices)
      case "archivetaskrewardapi" => obj("milestoneId"->uid("reward"),"expectedVersion"->1.asJson)
      case "claimtaskrewardapi" => obj("milestoneId"->uid("claim-reward"),"choiceId"->uid("claim-choice"),"requestId"->uid("claim-request"))
      case "reconciletaskrewardsapi" => obj("milestoneIds"->List(uid("claim-reward"),uid("reward")).asJson)
      case "listpersonalrewardsapi" => obj("afterMilestoneId"->Json.Null,"limit"->50.asJson)
      case "createscheduleeventapi" => obj("title"->value("New event"),"kind"->value("class"),"zoneId"->value("UTC"),"recurrence"->recurrence)
      case "updatescheduleeventapi" => obj("id"->uid("event"),"title"->value("Updated event"),"kind"->value("class"),"zoneId"->value("UTC"),"recurrence"->recurrence)
      case "deletescheduleeventapi" => obj("id"->uid("event"))
      case "setscheduleexceptionapi" => obj("eventId"->uid("event"),"originalDate"->value(date.toString),"replacement"->Json.Null)
      case "deletescheduleexceptionapi" => obj("eventId"->uid("event"),"originalDate"->value(date.toString))
      case "listscheduleeventsapi" => obj("window"->window)
      case "getscheduleavailabilityapi" => obj("window"->window,"zoneId"->value("UTC"),"now"->value(now.toString))
      case "savesemesterapi" => obj("semesterId"->uid("semester"),"name"->value("Semester"),"startDate"->value(today.minusDays(7).toString),"endDate"->value(today.plusDays(80).toString),"zoneId"->value("UTC"),"expectedVersion"->1.asJson)
      case "archivesemesterapi" => obj("semesterId"->uid("semester"),"expectedVersion"->1.asJson)
      case "saveacademiccourseapi" => obj("courseId"->uid("course"),"semesterId"->uid("semester"),"name"->value("Ecology"),"code"->value("ECO"),"lecturer"->value("Tutor"),"colour"->value("sage"),"expectedVersion"->1.asJson)
      case "archiveacademiccourseapi" => obj("courseId"->uid("course"),"expectedVersion"->1.asJson)
      case "createacademicmilestoneapi" => obj("milestoneId"->uid("new-milestone"),"courseId"->uid("course"),"kind"->value("assignment"),"parentId"->Json.Null,"commitmentId"->uid("unused-task"),"newTask"->Json.Null)
      case "editacademicmilestoneapi" => obj("milestoneId"->uid("milestone"),"kind"->value("exam"),"parentId"->Json.Null,"expectedVersion"->1.asJson)
      case "unlinkacademicmilestoneapi" => obj("milestoneId"->uid("milestone"),"expectedVersion"->1.asJson)
      case "getsemesterjourneyapi" => obj("semesterId"->uid("semester"),"workingStart"->value("08:00"),"workingEnd"->value("22:00"),"dailyStudyMinutes"->120.asJson,"studyDays"->List(1,2,3,4,5).asJson)
      case "simulaterescueapi" => obj("scenario"->scenario)
      case "preparerescueplanapi" | "applyrescueplanapi" => Json.Null // constructed from a genuine owned preview below
      case "getdashboardapi" | "gettodayapi" | "gettimelineapi" | "getactivefocussessionapi" | "listwhatifcomparisonsapi" | "exportpersonaldataapi" => obj()
      case other => throw new AssertionError("No security fixture for registered operation: "+other)
    val prepare = if name=="pausefocussessionapi" then D2Database.exec(c,s"update focus_sessions set status='running' where id='${id(u,"focus")}'; insert into focus_session_segments values('${id(u,"open-segment")}','${id(u,"focus")}',now()-interval '1 minute',null)")
      else if name=="setscheduleexceptionapi" then D2Database.exec(c,s"update schedule_events set recurrence='weekly',starts_at=null,ends_at=null,weekday=${date.getDayOfWeek.getValue},local_start='10:00',local_end='11:00',ends_next_day=false,valid_from='$date',valid_until=null where id='${id(u,"event")}'")
      else IO.unit
    prepare *> (if plain!=Json.Null then IO.pure(plain) else for
      preview <- api("simulaterescueapi").execute(obj("scenario"->scenario),c,u)
      snapshot <- IO.fromEither(preview.hcursor.get[String]("snapshot"))
      generated <- IO.fromEither(preview.hcursor.get[String]("generatedAt"))
      allocations=obj("commitmentId"->uid("unused-task"),"date"->value(date.toString),"minutes"->15.asJson)
      request=obj("scenario"->scenario,"snapshot"->value(snapshot),"strategy"->value("balanced"),"allocations"->List(allocations).asJson,"generatedAt"->value(generated))
      blocks <- if name=="applyrescueplanapi" then api("preparerescueplanapi").execute(request,c,u) else IO.pure(Json.Null)
    yield if name=="applyrescueplanapi" then request.deepMerge(obj("blocks"->blocks,"requestId"->uid("rescue-request"))) else request)

