package services.academics.utils
import services.academics.objects.*
import services.commitments.objects.*
import services.focus.objects.FocusSegment
import services.schedule.objects.AvailableTimeSlot
import java.time.{LocalDate,LocalTime,ZoneId,Instant,Duration}
object WorkloadForecast:
  private[academics] def days(first: LocalDate,last: LocalDate): List[LocalDate] =
    List.unfold(first)(date=>Option.when(!date.isAfter(last))((date,date.plusDays(1))))
  private[academics] def capacity(dates: List[LocalDate],zone: ZoneId,start: LocalTime,end: LocalTime,budget: Int,studyDays: Set[Int],
    slots: List[AvailableTimeSlot],segments: List[FocusSegment],now: Instant): List[AcademicDay] =
    dates.map { date =>
      val dayStart=date.atStartOfDay(zone).toInstant
      val dayEnd=date.plusDays(1).atStartOfDay(zone).toInstant
      val windowStart=date.atTime(start).atZone(zone).toInstant
      val windowEnd=date.atTime(end).atZone(zone).toInstant
      val clippedStart=if now.isAfter(windowStart) then now else windowStart
      val free=slots.map(s=>math.max(0L,Duration.between(
        if s.interval.start.isAfter(clippedStart) then s.interval.start else clippedStart,
        if s.interval.end.isBefore(windowEnd) then s.interval.end else windowEnd).toSeconds)).sum/60
      val recorded=segments.map { s =>
        val finish=s.endedAt.filter(_.isBefore(now)).getOrElse(now)
        math.max(0L,Duration.between(if s.startedAt.isAfter(dayStart) then s.startedAt else dayStart,
          if finish.isBefore(dayEnd) then finish else dayEnd).toSeconds)
      }.sum/60.0
      val capacity=if studyDays(date.getDayOfWeek.getValue) then math.min(free,math.max(0,math.floor(budget-recorded).toLong)).toInt else 0
      AcademicDay(date,free.toInt,capacity,recorded)
    }
  private def ordered(tasks: List[CommitmentRecord],dependencies: List[DependencyRecord], strategy: RecoveryStrategy): List[CommitmentRecord] =
    val dependents=dependencies.groupBy(_.blockingCommitmentId).view.mapValues(_.map(_.commitmentId)).toMap
    val deadlines=(0 until tasks.size).foldLeft(tasks.map(t=>t.id->t.deadline).toMap) { (current,_) =>
      current.map { case (id,own) => id -> (own.toList ++ dependents.getOrElse(id,Nil).flatMap(child=>current.get(child).flatten)).sortBy(_.toEpochDay).headOption }
    }
    def next(remaining: List[CommitmentRecord],result: List[CommitmentRecord]): List[CommitmentRecord] =
      if remaining.isEmpty then result
      else
        val ids=remaining.map(_.id).toSet
        val available=remaining.filter(t=> !dependencies.exists(d=>d.commitmentId==t.id && ids(d.blockingCommitmentId)))
        def descendants(id: CommitmentId,seen: Set[CommitmentId]): Set[CommitmentId] =
          dependents.getOrElse(id,Nil).filterNot(seen).foldLeft(seen)((acc,child)=>descendants(child,acc+child))
        val chosen=(if available.nonEmpty then available else remaining).sortBy { t =>
          val deadline=deadlines.get(t.id).flatten.fold(1000000L)(_.toEpochDay)
          val importance=if t.priority==Priority.High then 0 else if t.priority==Priority.Medium then 1 else 2
          val score=strategy match
            case RecoveryStrategy.DeadlineFirst => deadline*10+importance
            case RecoveryStrategy.DependencyFirst => -descendants(t.id,Set(t.id)).size.toLong*100000000+deadline*10+importance
            case RecoveryStrategy.Balanced => deadline+importance*3
          (score,t.id.value.toString)
        }.head
        next(remaining.filterNot(_.id==chosen.id),result:+chosen)
    next(tasks,Nil)
  private[academics] def calculate(days: List[AcademicDay],tasks: List[CommitmentRecord],links: List[AcademicMilestoneRecord],
    dependencies: List[DependencyRecord],waiting: Set[CommitmentId],totals: Map[CommitmentId,Double],today: LocalDate,
    strategy: RecoveryStrategy = RecoveryStrategy.DeadlineFirst, availableFrom: Map[CommitmentId,LocalDate] = Map.empty, allowUndated: Boolean = false): AcademicForecast =
    val parentIds=links.flatMap(_.parentId).toSet
    val aggregates=links.filter(l=>parentIds(l.milestoneId)).map(_.commitmentId).toSet
    val open=tasks.filter(t=>CommitmentStatus.isOpen(t.status))
    val ids=open.map(_.id).toSet
    val candidates=ordered(open.filterNot(t=>aggregates(t.id)),dependencies,strategy)
    val initial=(days.map(d=>d.date->d.capacityMinutes).toMap,Map.empty[CommitmentId,LocalDate],List.empty[AcademicTaskForecast],List.empty[AcademicAllocation])
    val result=candidates.foldLeft(initial) { case ((available,finished,reports,allocations),task) =>
      val remaining=task.estimatedMinutes.map(e=>math.max(0,math.ceil(e-totals.getOrElse(task.id,0.0)).toInt))
      val blockers=dependencies.filter(d=>d.commitmentId==task.id && ids(d.blockingCommitmentId)).map(_.blockingCommitmentId)
      val blocked=task.status==CommitmentStatus.Waiting || waiting(task.id) ||
        (task.status==CommitmentStatus.Blocked && blockers.isEmpty) || blockers.exists(id=> !finished.contains(id))
      val earliest=(blockers.flatMap(finished.get) ++ availableFrom.get(task.id).toList :+ today).maxBy(_.toEpochDay)
      val eligible=days.filter(d=> !d.date.isBefore(earliest) && !d.date.isBefore(today) && (allowUndated || task.deadline.nonEmpty) && task.deadline.forall(deadline=> !d.date.isAfter(deadline)))
      val usable=if blocked || remaining.isEmpty then Nil else eligible
      val placed=usable.foldLeft((remaining.getOrElse(0),List.empty[AcademicAllocation])) { case ((left,plan),day) =>
        val share=if strategy==RecoveryStrategy.Balanced then math.max(1,math.ceil(remaining.getOrElse(0).toDouble/math.max(1,usable.count(_.capacityMinutes>0))).toInt) else left
        val minutes=math.min(math.min(left,share),available.getOrElse(day.date,0))
        (left-minutes,if minutes>0 then plan:+AcademicAllocation(task.id,day.date,minutes) else plan)
      }
      val latest=usable.reverse.foldLeft((remaining.getOrElse(0),Option.empty[LocalDate])) { case ((left,last),day) =>
        val amount=math.min(left,available.getOrElse(day.date,0))
        (left-amount,if amount>0 then Some(day.date) else last)
      }
      val latestDate=Option.when(latest._1==0 && remaining.exists(_>0))(latest._2).flatten
      val issues=List(
        Option.when(remaining.isEmpty)(ForecastIssue.MissingEstimate),
        Option.when(task.deadline.isEmpty)(ForecastIssue.MissingDeadline),
        Option.when(remaining.contains(0))(ForecastIssue.EstimateExhausted),
        Option.when(task.deadline.exists(_.isBefore(today)))(ForecastIssue.Overdue),
        Option.when(blocked)(ForecastIssue.Blocked),
        Option.when(task.deadline.exists(d=>days.lastOption.exists(_.date.isBefore(d)) || days.headOption.exists(_.date.isAfter(d))))(ForecastIssue.OutsideSemester),
        Option.when(!blocked && task.deadline.nonEmpty && remaining.exists(_>0) && placed._1>0)(ForecastIssue.InsufficientCapacity),
        Option.when(latestDate.exists(date=>task.nextActionDate.exists(_.isAfter(date))))(ForecastIssue.StartEarlier)).flatten
      val changed=placed._2.foldLeft(available)((map,item)=>map.updated(item.date,map(item.date)-item.minutes))
      val end=if placed._1==0 && placed._2.nonEmpty then finished.updated(task.id,placed._2.last.date) else finished
      (changed,end,reports:+AcademicTaskForecast(task.id,remaining,placed._2.headOption.map(_.date),latestDate,placed._1,issues),allocations++placed._2)
    }
    val reports=result._3
    val plans=result._4
    val weeks=days.groupBy(d=>d.date.minusDays(d.date.getDayOfWeek.getValue-1)).toList.sortBy(_._1.toEpochDay).map { case (start,weekDays) =>
      val dates=weekDays.map(_.date).toSet
      val due=candidates.filter(t=>t.deadline.exists(dates))
      val dueMinutes=due.flatMap(t=>reports.find(_.commitmentId==t.id).flatMap(_.remainingMinutes)).sum
      val capacity=weekDays.map(_.capacityMinutes).sum
      AcademicWeek(start,capacity,plans.filter(p=>dates(p.date)).map(_.minutes).sum,dueMinutes,due.size,
        dueMinutes>capacity || due.exists(t=>reports.find(_.commitmentId==t.id).exists(_.unallocatedMinutes>0)))
    }
    AcademicForecast(days,plans,reports,weeks,reports.count(_.remainingMinutes.isEmpty),candidates.count(_.deadline.isEmpty))
