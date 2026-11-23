package services.planning.utils
import services.schedule.objects.{AvailableTimeSlot, TimeInterval}
import java.time.{Instant, LocalTime, ZoneId, Duration}
object PlanningHorizon:
  private[planning] def longer(slots: List[AvailableTimeSlot], now: Instant, required: Double): Option[AvailableTimeSlot] =
    slots.filter(_.interval.start.isAfter(now)).find(s => Duration.between(s.interval.start,s.interval.end).toNanos.toDouble / 60000000000.0 >= required)
  private[planning] def windows(now: Instant, zone: ZoneId, start: LocalTime, end: LocalTime): List[TimeInterval] =
    (0 until 7).toList.map { offset =>
      val day = now.atZone(zone).toLocalDate.plusDays(offset)
      TimeInterval(day.atTime(start).atZone(zone).toInstant, day.atTime(end).atZone(zone).toInstant)
    }
  private[planning] def useful(slots: List[AvailableTimeSlot], now: Instant, minimum: Int): Option[AvailableTimeSlot] =
    val remaining = slots.filter(_.interval.end.isAfter(now)).map(s =>
      AvailableTimeSlot(TimeInterval(if s.interval.start.isBefore(now) then now else s.interval.start,s.interval.end)))
    remaining.find(s => Duration.between(s.interval.start,s.interval.end).toMinutes >= minimum)
