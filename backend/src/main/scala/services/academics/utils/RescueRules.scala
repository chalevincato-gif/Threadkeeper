package services.academics.utils
import services.academics.objects.*
import services.commitments.objects.*
import services.schedule.objects.*
import java.time.{Instant,LocalDate,LocalTime,ZoneId,Duration}
object RescueRules:
  private[academics] def valid(s: RescueScenario): Boolean =
    s.days>=1 && s.days<=28 && s.dailyStudyMinutes>=15 && s.dailyStudyMinutes<=720 &&
    s.studyDays.distinct.size==s.studyDays.size && s.studyDays.forall(d=>d>=1 && d<=7) &&
    s.dayChanges.size<=28 && s.dayChanges.map(_.date).distinct.size==s.dayChanges.size &&
    s.dayChanges.forall(d=> !d.date.isBefore(s.firstDate) && d.date.isBefore(s.firstDate.plusDays(s.days)) && d.reducedMinutes>=0 && d.reducedMinutes<=720 && d.unexpectedMinutes>=0 && d.unexpectedMinutes<=1440) &&
    s.taskChanges.size<=500 && s.taskChanges.map(_.commitmentId).distinct.size==s.taskChanges.size &&
    s.taskChanges.forall(t=>t.extraMinutes>=0 && t.extraMinutes<=10080 && t.availableFrom.forall(d=>d.getYear>=1900 && d.getYear<=2200))
  private[academics] def disrupted(days: List[AcademicDay],s: RescueScenario): List[AcademicDay] =
    days.map(d=>s.dayChanges.find(_.date==d.date).fold(d)(c=>d.copy(capacityMinutes=if c.lost then 0 else math.max(0,d.capacityMinutes-c.reducedMinutes-c.unexpectedMinutes))))
  private[academics] def changed(tasks: List[CommitmentRecord],s: RescueScenario): List[CommitmentRecord] =
    tasks.map(t=>s.taskChanges.find(_.commitmentId==t.id).fold(t)(c=>t.copy(estimatedMinutes=t.estimatedMinutes.map(_+c.extraMinutes))))
  // Daily allocations are flexible totals. Map them to real free intervals only for the explicit application preview.
  private[academics] def blocks(allocations: List[AcademicAllocation],slots: List[AvailableTimeSlot],s: RescueScenario,now: Instant): Either[String,List[(CommitmentId,TimeInterval)]] =
    val zone=ZoneId.of(s.zoneId)
    val windows=WorkloadForecast.days(s.firstDate,s.firstDate.plusDays(s.days-1)).flatMap { date =>
      val start=date.atTime(LocalTime.parse(s.workingStart)).atZone(zone).toInstant
      val end=date.atTime(LocalTime.parse(s.workingEnd)).atZone(zone).toInstant
      slots.flatMap { slot =>
        val a=List(start,slot.interval.start,now.plusSeconds(300)).max
        val b=List(end,slot.interval.end).min
        Option.when(b.isAfter(a))(date->TimeInterval(a,b))
      }
    }
    val initial: Either[String,(List[(LocalDate,TimeInterval)],List[(CommitmentId,TimeInterval)])]=Right((windows,Nil))
    allocations.foldLeft(initial) { (state,item) => state.flatMap { case (available,result) =>
      val placement=available.foldLeft((item.minutes,List.empty[(LocalDate,TimeInterval)],List.empty[(CommitmentId,TimeInterval)])) {
        case ((left,rest,placed),(date,slot)) =>
          val amount=if date==item.date then math.min(left,Duration.between(slot.start,slot.end).toMinutes.toInt) else 0
          val finish=slot.start.plusSeconds(amount.toLong*60)
          (left-amount,rest++Option.when(finish.isBefore(slot.end))(date->TimeInterval(finish,slot.end)).toList,
            placed++Option.when(amount>0)(item.commitmentId->TimeInterval(slot.start,finish)).toList)
      }
      Either.cond(placement._1==0,(placement._2,result++placement._3),"Allocation exceeds free time; refresh the preview")
    }}.map(_._2)
