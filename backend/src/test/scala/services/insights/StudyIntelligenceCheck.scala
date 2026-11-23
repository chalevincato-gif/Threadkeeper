package services.insights
import cats.effect.{IO,IOApp}
import services.insights.utils.StudyIntelligenceRules
import services.insights.objects.*
import services.insights.objects.apiTypes.*
import services.commitments.objects.*
import services.focus.objects.*
import services.academics.objects.*
import java.time.*
import java.util.UUID
object StudyIntelligenceCheck extends IOApp.Simple:
  private val now=Instant.parse("2026-11-15T00:00:00Z")
  private val first=now.minusSeconds(28L*86400)
  private val date=now.atZone(ZoneOffset.UTC).toLocalDate
  private def uid(n: Int)=new UUID(0,n)
  private def task(n: Int)=CommitmentRecord(CommitmentId(uid(n)),s"Task $n","","Programming",CommitmentStatus.Completed,Priority.Medium,Some(date.minusDays(1)),"","",None,"",first,now,Some(999))
  private val tasks=(1 to 3).toList.map(task)
  private val sessions=tasks.zipWithIndex.map((t,i)=>FocusSession(uid(i+10),Some(t.id),t.title,FocusStatus.Completed,first.plusSeconds((i+2L)*86400+14*3600),Some(first.plusSeconds((i+2L)*86400+16*3600)),0,now))
  private val segments=sessions.flatMap(s=>List(FocusSegment(s.id,s.startedAt,Some(s.startedAt.plusSeconds(39*60))),FocusSegment(s.id,s.startedAt.plusSeconds(60*60),Some(s.startedAt.plusSeconds(99*60)))))
  private val completions=tasks.zipWithIndex.map((t,i)=>CommitmentCompletionEvent(CommitmentCompletionId(i+1),Some(t.id),t.id,t.title,sessions(i).endedAt.get))
  private val events=tasks.zipWithIndex.map { (t,i) =>
    val before=StudyTaskSnapshot(t.title,t.area,CommitmentStatus.Active,Some(60),t.deadline,None)
    CommitmentStudyEvent((i+1).toString,Some(t.id),t.id,before,before.copy(status=CommitmentStatus.Completed),completions(i).completedAt)
  }
  def run: IO[Unit] =
    val course=AcademicCourseRecord(AcademicCourseId(uid(200)),SemesterId(uid(201)),"Programming","CS1","",AcademicColour.Sage,false,1)
    val links=tasks.zipWithIndex.map((t,i)=>AcademicMilestoneRecord(AcademicMilestoneId(uid(300+i)),course.courseId,t.id,AcademicKind.Assignment,None,1,io.circe.Json.Null))
    val rows=StudyIntelligenceRules.comparisons(tasks,sessions,segments,completions,events,links,List(course),first,now,now)
    val categories=StudyIntelligenceRules.categories(rows)
    val legacy=StudyIntelligenceRules.comparisons(tasks,sessions,segments,completions,Nil,Nil,Nil,first,now,now)
    val repeated=StudyIntelligenceRules.comparisons(tasks,sessions,segments,completions:+completions.head.copy(id=CommitmentCompletionId(99),completedAt=now.minusSeconds(60)),events,Nil,Nil,first,now,now)
    val days=StudyIntelligenceRules.daily(segments,date.minusDays(28),28,ZoneOffset.UTC,now,Map.empty)
    val before=events.head.before.copy(nextActionDate=Some(date.minusDays(3)))
    val postponed=List(1,2).map(i=>events.head.copy(eventKey=s"p$i",before=before,after=before.copy(nextActionDate=Some(date.minusDays(3-i))),recordedAt=now.minusSeconds(i)))
    val obstacles=StudyIntelligenceRules.obstacles(tasks,sessions,segments,postponed,Nil,first,now,ZoneOffset.UTC)
    val start=Instant.parse("2026-11-01T05:30:00Z")
    val crossing=List(FocusSegment(uid(50),start,Some(start.plusSeconds(120*60))))
    val ny=ZoneId.of("America/New_York")
    val dst=StudyIntelligenceRules.daily(crossing,LocalDate.parse("2026-11-01"),1,ny,now,Map.empty)
    val acrossMidnight=List(FocusSegment(uid(51),Instant.parse("2026-11-10T15:30:00Z"),Some(Instant.parse("2026-11-10T16:30:00Z"))))
    val shanghai=StudyIntelligenceRules.daily(acrossMidnight,LocalDate.parse("2026-11-10"),2,ZoneId.of("Asia/Shanghai"),now,Map.empty)
    val forecast=AcademicForecast(Nil,Nil,Nil,Nil,0,0)
    val recs=StudyIntelligenceRules.recommendations(categories,Nil,obstacles,days,forecast,Some(8.0),false)
    val scarce=StudyIntelligenceRules.recommendations(StudyIntelligenceRules.categories(rows.take(2)),Nil,Nil,days,forecast,None,false)
    val syntheticPeriods=List(StudyPeriod(StudyPeriodName.Afternoon,500,6,6,4),StudyPeriod(StudyPeriodName.Morning,300,6,3,4))
    val periodRecs=StudyIntelligenceRules.recommendations(Nil,syntheticPeriods,Nil,days,forecast,None,false)
    val boundarySession=sessions.head.copy(endedAt=Some(now))
    val boundaryPeriods=StudyIntelligenceRules.periods(days,List(boundarySession),segments,ZoneOffset.UTC,now)
    val sparsePeriods=StudyIntelligenceRules.recommendations(Nil,syntheticPeriods.map(_.copy(sessions=2)),Nil,days,forecast,None,false)
    List(
      (StudyIntelligenceRules.median(Nil).isEmpty,"missing history has no invented median"),
      (StudyIntelligenceRules.median(List(1,3,7,9).map(_.toDouble)).contains(5.0),"median is robust and handles even samples"),
      (rows.size==3 && rows.forall(r=>math.abs(r.actualMinutes-78)<0.0001),"separate focus segments aggregate without counting paused gaps"),
      (rows.forall(_.estimatedMinutes.contains(60)),"completion-time estimate survives changed current estimate"),
      (rows.forall(_.ratio.exists(r=>math.abs(r-1.3)<0.00001)),"estimate versus recorded ratios calculated accurately"),
      (categories.exists(g=>g.courseId.isEmpty && g.suggestedMinutes.contains(78)),"three comparable snapshots produce optional median estimate"),
      (categories.exists(g=>g.courseId.contains(course.courseId) && g.sampleSize==3),"course grouping uses real task associations"),
      (scarce.forall(_.kind!=StudyRecommendationKind.CategoryAdjustment),"insufficient samples never produce category advice"),
      (legacy.forall(!_.frozenEstimate),"legacy current estimates labelled provisional"),
      (StudyIntelligenceRules.categories(legacy).forall(_.suggestedMinutes.isEmpty),"legacy estimates cannot drive confident future suggestions"),
      (repeated.count(_.recompleted)==1,"re-completed task detected without duplicated comparable rows"),
      (obstacles.find(_.commitmentId==tasks.head.id).exists(_.postponements==2),"repeated postponement uses actual before/after date evidence"),
      (StudyIntelligenceRules.obstacles(tasks,sessions,segments,Nil,Nil,first,now,ZoneOffset.UTC).forall(_.postponements==0),"missing postponement history does not invent events"),
      (math.abs(dst.head.minutes-120)<0.001,"DST fallback counts elapsed minutes exactly once"),
      (StudyIntelligenceRules.studyWindow(LocalDate.parse("2026-03-08"),ny,LocalTime.of(2,0),LocalTime.of(3,0)).isEmpty,"DST-collapsed working window has zero available capacity"),
      (shanghai.map(_.minutes)==List(30.0,30.0),"local midnight splits segments using requested timezone"),
      (StudyIntelligenceRules.closed(segments:+FocusSegment(uid(88),now.minusSeconds(60),None),now).size==segments.size,"open segments excluded from intelligence"),
      (days.map(_.minutes).sum==234,"daily aggregation conserves recorded minutes"),
      (StudyIntelligenceRules.historyDays(Nil,date.minusDays(28),date,ZoneOffset.UTC,now)==0,"new user has zero recording coverage"),
      (StudyIntelligenceRules.historyDays(segments,date.minusDays(28),date,ZoneOffset.UTC,now)==26,"coverage starts at first genuine recording"),
      (recs.exists(r=>r.kind==StudyRecommendationKind.CategoryAdjustment && r.sampleSize==3 && math.abs(r.value-30)<0.001),"personal recommendation exposes real sample and calculation"),
      (recs.forall(_.kind!=StudyRecommendationKind.WeeklyOverload),"capacity recommendations withheld without enough history"),
      (periodRecs.exists(r=>r.kind==StudyRecommendationKind.SessionConsistency && r.value==100 && r.comparison.contains(50)),"session consistency requires two qualifying periods"),
      (boundaryPeriods.forall(_.completedSessions==0),"exclusive local-day end is consistent for session completion"),
      (sparsePeriods.forall(_.kind!=StudyRecommendationKind.SessionConsistency),"small period samples cannot imply session consistency"),
      (StudyIntelligenceRules.categories(rows.take(2).map(_.copy(category="reading"))).forall(_.suggestedMinutes.isEmpty),"categories do not borrow unrelated task samples"),
      (rows==StudyIntelligenceRules.comparisons(tasks,sessions,segments,completions,events,links,List(course),first,now,now),"calculations are deterministic and non-mutating")
    ).foldLeft(IO.unit)((io,test)=>io *> StudyTestSupport.check(test._1,test._2))
