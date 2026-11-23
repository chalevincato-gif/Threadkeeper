package services.insights.api
import cats.effect.IO
import cats.syntax.all.*
import services.insights.objects.*
import services.insights.objects.apiTypes.*
import services.insights.utils.{StudyIntelligenceRules,FocusTimeRules}
import services.commitments.tables.commitment.CommitmentTable
import services.commitments.tables.dependency.DependencyTable
import services.commitments.tables.commitmentcompletion.CommitmentCompletionTable
import services.commitments.tables.commitmentstudyevent.CommitmentStudyEventTable
import services.focus.tables.focussession.FocusSessionTable
import services.focus.tables.focussegment.FocusSegmentTable
import services.focus.objects.FocusStatus
import services.academics.api.SimulateRescueAPIMessage
import services.academics.objects.RescueScenario
import services.academics.tables.academiccourse.AcademicCourseTable
import services.academics.tables.academicmilestone.AcademicMilestoneTable
import services.schedule.api.GetScheduleAvailabilityAPIMessage
import services.system.{HttpError}
import services.system.api.APIMessage
import java.sql.Connection
import java.time.{ZoneId,LocalTime}
final case class GetStudyIntelligenceAPIMessage(zoneId: String,historyDays: Int=28,workingStart: String="08:00",workingEnd: String="22:00",dailyStudyMinutes: Int=120,studyDays: List[Int]=List(1,2,3,4,5)) extends APIMessage[StudyIntelligenceResponse]:
  def plan(connection: Connection): IO[StudyIntelligenceResponse] =
    for
      _ <- IO.raiseUnless(Set(14,28,56,84)(historyDays) && dailyStudyMinutes>=15 && dailyStudyMinutes<=720 && studyDays.nonEmpty && studyDays.distinct.size==studyDays.size && studyDays.forall(d=>d>=1 && d<=7))(HttpError.BadRequest("Invalid analysis window or study budget"))
      zone <- IO(ZoneId.of(zoneId)).adaptError {case _=>HttpError.BadRequest("Invalid timezone")}
      start <- IO(LocalTime.parse(workingStart)).adaptError {case _=>HttpError.BadRequest("Invalid working start")}
      end <- IO(LocalTime.parse(workingEnd)).adaptError {case _=>HttpError.BadRequest("Invalid working end")}
      _ <- IO.raiseUnless(end.isAfter(start))(HttpError.BadRequest("Working end must follow start"))
      now <- IO.realTimeInstant
      today=now.atZone(zone).toLocalDate
      first=today.minusDays(historyDays)
      left=first.atStartOfDay(zone).toInstant
      right=today.atStartOfDay(zone).toInstant
      tasks <- CommitmentTable.list(connection,"")
      sessions <- FocusSessionTable.list(connection)
      segments <- FocusSegmentTable.list(connection)
      completions <- CommitmentCompletionTable.list(connection)
      events <- CommitmentStudyEventTable.list(connection)
      dependencies <- DependencyTable.listAll(connection)
      courses <- AcademicCourseTable.list(connection)
      links <- AcademicMilestoneTable.list(connection)
      available <- StudyIntelligenceRules.dates(first,historyDays).traverse { date =>
        StudyIntelligenceRules.studyWindow(date,zone,start,end).fold(IO.pure(date->0.0))(window=>
          GetScheduleAvailabilityAPIMessage(window,zoneId,now).plan(connection).map(a=>date->a.availableMinutes.toDouble))
      }
      days=StudyIntelligenceRules.daily(segments,first,historyDays,zone,now,available.toMap)
      coverage=StudyIntelligenceRules.historyDays(segments,first,today,zone,now)
      active=days.count(_.minutes>0)
      total=days.map(_.minutes).sum
      baseline=Option.when(coverage>0)(total/coverage)
      ready=coverage>=14 && active>=6
      budget=if ready && baseline.exists(_>=15) then math.min(dailyStudyMinutes,math.min(720,math.floor(baseline.get).toInt)) else dailyStudyMinutes
      monday=today.plusDays((8-today.getDayOfWeek.getValue)%7)
      rescue <- SimulateRescueAPIMessage(RescueScenario(monday,14,zoneId,workingStart,workingEnd,budget,studyDays,Nil,Nil)).plan(connection)
      forecast=rescue.original
      historySessions=sessions.filter(s=> !s.startedAt.isBefore(left) && s.startedAt.isBefore(right) && StudyIntelligenceRules.closed(segments,now).exists(_.sessionId==s.id))
      finished=historySessions.filter(s=>s.status==FocusStatus.Completed && s.endedAt.exists(_.isBefore(right)))
      durations=finished.map(s=>FocusTimeRules.minutes(StudyIntelligenceRules.closed(segments,now).filter(_.sessionId==s.id),s.startedAt,s.endedAt.get,now))
      bands=StudyDurationBand.values.toList.map(b=>StudyDuration(b,durations.count(m=>b== (if m<15 then StudyDurationBand.Short else if m<30 then StudyDurationBand.Quarter else if m<60 then StudyDurationBand.Half else StudyDurationBand.Long))))
      weeks=days.groupBy(d=>{val date=java.time.LocalDate.parse(d.date);date.minusDays(date.getDayOfWeek.getValue-1)}).toList.sortBy(_._1).map { (date,group) =>
        val dates=group.map(_.date).toSet
        val completed=completions.filter(c=>dates(c.completedAt.atZone(zone).toLocalDate.toString) && c.completedAt.isBefore(right)).map(_.sourceCommitmentId).distinct.size
        StudyWeek(date.toString,group.map(_.minutes).sum,group.count(_.minutes>0),completed,group.map(_.availableMinutes).sum,group.size)
      }
      aggregateIds=links.filter(l=>links.exists(_.parentId.contains(l.milestoneId))).map(_.commitmentId).toSet
      comparisons=StudyIntelligenceRules.comparisons(tasks.filterNot(t=>aggregateIds(t.id)),sessions,segments,completions,events,links,courses,left,right,now)
      comparable=comparisons.filter(c=>c.ratio.nonEmpty && !c.recompleted)
      categories=StudyIntelligenceRules.categories(comparisons)
      obstacles=StudyIntelligenceRules.obstacles(tasks,sessions,segments,events,dependencies,left,now,zone)
      periods=StudyIntelligenceRules.periods(days,historySessions,segments,zone,now)
      recommendations=StudyIntelligenceRules.recommendations(categories,periods,obstacles,days,forecast,baseline,ready,coverage)
      error=Option.when(comparable.size>=3)(comparable.flatMap(_.ratio).map(r=>math.abs(r-1)*100).sum/comparable.size)
    yield StudyIntelligenceResponse("study-intelligence-v1",zoneId,first.toString,today.toString,coverage,active,total,historySessions.size,finished.size,StudyIntelligenceRules.median(durations),baseline,ready,error,comparable.size,comparable.count(_.frozenEstimate),sessions.count(_.status!=FocusStatus.Completed),days,weeks,periods,bands,comparisons,categories,obstacles,recommendations,forecast,budget,events.headOption.map(_.recordedAt.toString))
