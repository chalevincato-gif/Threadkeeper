package services.planning.utils
import services.planning.objects.PlanningCandidate
import services.commitments.objects.{Priority, RiskLevel}
import java.time.LocalDate
object PlanningRules:
  private[planning] def suggested(remaining: Option[Double], available: Long, starter: Int): Int =
    math.min(starter.toLong,math.min(available,remaining.filter(_ > 0).fold(starter.toLong)(m => math.max(1L,math.ceil(m).toLong)))).toInt
  private[planning] def ordered(candidates: List[PlanningCandidate], today: LocalDate, available: Long): List[PlanningCandidate] =
    candidates.sortBy { c =>
      val deadlineBand = c.commitment.deadline.fold(3)(d => if d.isBefore(today) then 0 else if !d.isAfter(today.plusDays(2)) then 1 else 2)
      val priority = c.commitment.priority match
        case Priority.High => 0
        case Priority.Medium => 1
        case Priority.Low => 2
      (deadlineBand, -RiskLevel.rank(c.risk), priority, if c.remainingMinutes.exists(_ <= available) then 0 else 1,
        c.commitment.deadline.fold(Long.MaxValue)(_.toEpochDay),c.commitment.id.value.toString)
    }
