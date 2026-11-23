package services.insights.utils
import services.insights.objects.*
import services.insights.objects.apiTypes.*
import services.commitments.objects.*
import services.focus.objects.*
import services.academics.objects.*
import java.time.{Instant,LocalDate,LocalTime,ZoneId,Duration}
import services.schedule.objects.TimeInterval
object StudyIntelligenceRules:
  private[insights] def median(values: List[Double]): Option[Double] =
    val ordered=values.sorted
    Option.when(ordered.nonEmpty)(if ordered.size%2==1 then ordered(ordered.size/2) else (ordered(ordered.size/2-1)+ordered(ordered.size/2))/2)
  private[insights] def dates(first: LocalDate,count: Int): List[LocalDate] = (0 until count).toList.map(i=>first.plusDays(i))
  private[insights] def studyWindow(date: LocalDate,zone: ZoneId,start: LocalTime,end: LocalTime): Option[TimeInterval] =
    val left=date.atTime(start).atZone(zone).toInstant
    val right=date.atTime(end).atZone(zone).toInstant
    Option.when(right.isAfter(left))(TimeInterval(left,right))
  private[insights] def closed(segments: List[FocusSegment],now: Instant): List[FocusSegment] =
    segments.filter(s=>s.endedAt.exists(e=>e.isAfter(s.startedAt) && !e.isAfter(now)))
  private[insights] def daily(segments: List[FocusSegment],first: LocalDate,count: Int,zone: ZoneId,now: Instant,available: Map[LocalDate,Double]): List[StudyDay] =
    dates(first,count).map(d=>StudyDay(d.toString,FocusTimeRules.minutes(closed(segments,now),d.atStartOfDay(zone).toInstant,d.plusDays(1).atStartOfDay(zone).toInstant,now),available.getOrElse(d,0.0)))
  private[insights] def historyDays(segments: List[FocusSegment],first: LocalDate,today: LocalDate,zone: ZoneId,now: Instant): Int =
    closed(segments,now).filter(_.startedAt.isBefore(today.atStartOfDay(zone).toInstant)).map(_.startedAt.atZone(zone).toLocalDate).minOption.fold(0)(d=>math.max(0,java.time.temporal.ChronoUnit.DAYS.between(if d.isAfter(first) then d else first,today).toInt))
  private[insights] def comparisons(tasks: List[CommitmentRecord],sessions: List[FocusSession],segments: List[FocusSegment],
    completions: List[CommitmentCompletionEvent],events: List[CommitmentStudyEvent],links: List[AcademicMilestoneRecord],courses: List[AcademicCourseRecord],first: Instant,end: Instant,now: Instant): List[EstimateComparison] =
    completions.filter(c=> !c.completedAt.isAfter(now)).groupBy(_.sourceCommitmentId).toList.sortBy(_._1.value.toString).flatMap { (id,history) =>
      val completion=history.maxBy(_.completedAt)
      val task=tasks.find(t=>t.id==id && t.status==CommitmentStatus.Completed)
      val frozen=events.filter(e=>e.sourceCommitmentId==id && e.after.status==CommitmentStatus.Completed && e.before.status!=CommitmentStatus.Completed && math.abs(Duration.between(e.recordedAt,completion.completedAt).toMillis)<5000).lastOption
      val estimate=frozen.flatMap(_.after.estimatedMinutes).orElse(Option.when(frozen.isEmpty)(task.flatMap(_.estimatedMinutes)).flatten)
      val category=frozen.map(_.after.area).orElse(task.map(_.area)).getOrElse("").trim.toLowerCase(java.util.Locale.ROOT)
      val ids=sessions.filter(_.commitmentId.contains(id)).map(_.id).toSet
      val actual=FocusTimeRules.minutes(closed(segments,now).filter(s=>ids(s.sessionId)),Instant.EPOCH,completion.completedAt,now)
      val link=links.find(_.commitmentId==id)
      val course=link.flatMap(l=>courses.find(_.courseId==l.courseId))
      Option.when(task.nonEmpty && !completion.completedAt.isBefore(first) && completion.completedAt.isBefore(end) && actual>0)(
        EstimateComparison(id,frozen.map(_.after.title).getOrElse(task.get.title),category,course.map(_.courseId),course.map(_.name),estimate,actual,estimate.filter(_>0).map(actual/_),frozen.nonEmpty,history.size>1,completion.completedAt.toString))
    }
  private[insights] def categories(rows: List[EstimateComparison]): List[EstimateCategory] =
    val eligible=rows.filter(r=>r.ratio.nonEmpty && !r.recompleted)
    val groups=eligible.groupBy(r=>(r.category,Option.empty[AcademicCourseId])).toList ++ eligible.filter(_.courseId.nonEmpty).groupBy(r=>(r.courseName.getOrElse(""),r.courseId)).toList
    groups.sortBy((key,_)=>key._2.fold("area:"+key._1)(id=>"course:"+id.value)).map { case ((category,course),samples) =>
      val trusted=samples.filter(_.frozenEstimate)
      EstimateCategory(category,course,samples.size,trusted.size,median(samples.map(_.actualMinutes)).get,samples.map(_.actualMinutes).min,samples.map(_.actualMinutes).max,
        Option.when(trusted.size>=3)(median(trusted.flatMap(_.ratio))).flatten,Option.when(trusted.size>=3)(math.ceil(median(trusted.map(_.actualMinutes)).get).toInt))
    }
  private[insights] def obstacles(tasks: List[CommitmentRecord],sessions: List[FocusSession],segments: List[FocusSegment],events: List[CommitmentStudyEvent],dependencies: List[DependencyRecord],first: Instant,now: Instant,zone: ZoneId): List[StudyObstacle] =
    tasks.sortBy(_.id.value.toString).flatMap { task =>
      val history=events.filter(e=>e.sourceCommitmentId==task.id && !e.recordedAt.isBefore(first) && !e.recordedAt.isAfter(now))
      val postponed=history.count(e=>e.before.nextActionDate.exists(d=>e.after.nextActionDate.exists(_.isAfter(d))))
      val ids=sessions.filter(_.commitmentId.contains(task.id)).map(_.id).toSet
      val recorded=closed(segments,now).filter(s=>ids(s.sessionId))
      val started=recorded.map(_.startedAt).minOption
      val atStart=started.flatMap(s=>events.filter(e=>e.sourceCommitmentId==task.id && !e.recordedAt.isAfter(s)).lastOption.map(_.after))
      val deadline=atStart.fold(task.deadline)(_.deadline)
      val late=started.exists(s=> !s.isBefore(first) && deadline.exists(d=>java.time.temporal.ChronoUnit.DAYS.between(s.atZone(zone).toLocalDate,d)<=1))
      val blockers=dependencies.filter(d=>d.commitmentId==task.id && tasks.exists(t=>t.id==d.blockingCommitmentId && CommitmentStatus.isOpen(t.status))).flatMap(d=>tasks.find(_.id==d.blockingCommitmentId).map(_.title))
      val blocked=CommitmentStatus.isOpen(task.status) && (task.status==CommitmentStatus.Blocked || blockers.nonEmpty)
      val over=(CommitmentStatus.isOpen(task.status) || recorded.exists(s=>s.endedAt.exists(!_.isBefore(first)))) && task.estimatedMinutes.exists(e=>FocusTimeRules.minutes(recorded,Instant.EPOCH,now,now)>e)
      Option.when(postponed>=2 || late || blocked || over)(StudyObstacle(task.id,task.title,postponed,started.map(_.atZone(zone).toLocalDate.toString),deadline.map(_.toString),late,blocked,over,blockers))
    }
  private[insights] def periods(days: List[StudyDay],sessions: List[FocusSession],segments: List[FocusSegment],zone: ZoneId,now: Instant): List[StudyPeriod] =
    StudyPeriodName.values.toList.zipWithIndex.map { (period,index) =>
      val amounts=days.map { day =>
        val date=LocalDate.parse(day.date)
        val start=date.atTime(index*6,0).atZone(zone).toInstant
        val end=if index==3 then date.plusDays(1).atStartOfDay(zone).toInstant else date.atTime((index+1)*6,0).atZone(zone).toInstant
        FocusTimeRules.minutes(closed(segments,now),start,end,now)
      }
      val samples=sessions.filter(s=>s.startedAt.atZone(zone).getHour/6==index)
      val cutoff=LocalDate.parse(days.last.date).plusDays(1).atStartOfDay(zone).toInstant
      StudyPeriod(period,amounts.sum,samples.size,samples.count(s=>s.status==FocusStatus.Completed && s.endedAt.exists(_.isBefore(cutoff))),amounts.count(_>0))
    }
  private[insights] def recommendations(groups: List[EstimateCategory],periods: List[StudyPeriod],obstacles: List[StudyObstacle],days: List[StudyDay],forecast: AcademicForecast,baseline: Option[Double],ready: Boolean,observedDays: Int=0): List[StudyRecommendation] =
    val category=groups.filter(g=>g.courseId.isEmpty && g.medianRatio.exists(_>=1.2)).map(g=>StudyRecommendation(StudyRecommendationKind.CategoryAdjustment,Some(g.category),None,g.trustedSamples,(g.medianRatio.get-1)*100,g.suggestedMinutes.map(_.toDouble)))
    val enough=periods.filter(p=>p.sessions>=5 && p.distinctDays>=3).sortBy(p=>(-p.completedSessions.toDouble/p.sessions,p.period.ordinal))
    val consistent=Option.when(enough.size>=2)(enough).filter(p=>p.head.completedSessions.toDouble/p.head.sessions-p(1).completedSessions.toDouble/p(1).sessions>=0.15).map(p=>StudyRecommendation(StudyRecommendationKind.SessionConsistency,Some(p.head.period.code),None,p.head.sessions,p.head.completedSessions.toDouble/p.head.sessions*100,Some(p(1).completedSessions.toDouble/p(1).sessions*100))).toList
    val recorded=if consistent.nonEmpty then Nil else periods.filter(p=>p.distinctDays>=3 && p.sessions>=5).sortBy(p=>(-p.minutes,p.period.ordinal)).headOption.map(p=>StudyRecommendation(StudyRecommendationKind.RecordedPeriod,Some(p.period.code),None,p.distinctDays,p.minutes,None)).toList
    val overload=if !ready then Nil else forecast.weeks.filter(w=>w.dueMinutes>baseline.getOrElse(0.0)*7).map(w=>StudyRecommendation(StudyRecommendationKind.WeeklyOverload,Some(w.startDate.toString),None,observedDays,w.dueMinutes,baseline.map(_*7)))
    val unused=days.filter(d=>d.availableMinutes>=120 && d.minutes<15)
    val free=Option.when(ready && unused.size>=3)(StudyRecommendation(StudyRecommendationKind.UnrecordedFreeTime,None,None,unused.size,unused.map(_.availableMinutes).sum,None)).toList
    val postponed=obstacles.filter(_.postponements>=2).map(t=>StudyRecommendation(StudyRecommendationKind.RepeatedPostponement,Some(t.title),Some(t.commitmentId),t.postponements,t.postponements,None))
    val blocked=obstacles.filter(_.blocked).map(t=>StudyRecommendation(StudyRecommendationKind.BlockedWork,Some(t.title),Some(t.commitmentId),math.max(1,t.blockers.size),0,None))
    val earlier=forecast.tasks.filter(t=>t.issues.contains(ForecastIssue.StartEarlier)).map(t=>StudyRecommendation(StudyRecommendationKind.StartEarlier,t.latestStart.map(_.toString),Some(t.commitmentId),1,2,None))
    val half=days.size/2
    val old=days.take(half);val recent=days.drop(half)
    val change=Option.when(ready && observedDays>=days.size && old.count(_.minutes>0)>=3 && recent.count(_.minutes>0)>=3 && old.map(_.minutes).sum>0) {
      (recent.map(_.minutes).sum/recent.size)/(old.map(_.minutes).sum/old.size)-1
    }.filter(c=>math.abs(c)>=0.25).map(c=>StudyRecommendation(StudyRecommendationKind.HabitChange,None,None,days.size,c*100,None)).toList
    (category++consistent++recorded++overload++postponed++blocked++earlier++free++change).take(24)
