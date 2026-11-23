package services.insights.utils
import services.focus.objects.FocusSegment
import java.time.{Instant, Duration}
object FocusTimeRules:
  private[insights] def minutes(segments: List[FocusSegment], start: Instant, end: Instant, now: Instant): Double =
    segments.map { s =>
      val left = if s.startedAt.isAfter(start) then s.startedAt else start
      val closed = s.endedAt.getOrElse(now)
      val right = if closed.isBefore(end) then closed else end
      if right.isAfter(left) then Duration.between(left,right).toNanos.toDouble / 60000000000.0 else 0.0
    }.sum
