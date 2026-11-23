package services.schedule.utils

import cats.syntax.all.*
import services.schedule.objects.*
import java.time.{Duration, Instant, LocalDate, LocalDateTime, ZoneId}
import scala.jdk.CollectionConverters.*

/** Pure schedule calculations. All intervals are half-open; no clock or database access.
  * Weekly endpoints keep wall-clock time. Gaps clamp to the transition's first valid
  * local time (not Java's default shift by the gap length); overlaps choose offset 0.
  * The 24-hour cap applies to wall duration; fall-back occurrences can span 25 elapsed hours.
  * A collapsed/inverted DST occurrence is rejected rather than silently discarded.
  */
object ScheduleEngine:
  private val maxQuerySeconds = 31L * 86400

  private[schedule] def validateInterval(interval: TimeInterval): Either[String, TimeInterval] =
    Either.cond(interval.end.isAfter(interval.start), interval, "End must be after start")

  private[schedule] def validateWindow(window: TimeInterval): Either[String, TimeInterval] =
    validateInterval(window).flatMap(valid =>
      Either.cond(
        Duration.between(valid.start, valid.end).compareTo(Duration.ofSeconds(maxQuerySeconds)) <= 0 &&
          !valid.start.isBefore(Instant.parse("0001-01-02T00:00:00Z")) &&
          !valid.end.isAfter(Instant.parse("9998-12-30T00:00:00Z")),
        valid, "Query must be within supported years 1..9998 and at most 31 elapsed days"))

  private[schedule] def zone(value: String): Either[String, ZoneId] =
    Either.cond(ZoneId.getAvailableZoneIds.contains(value), value, "Unknown IANA time zone").map(ZoneId.of)

  private[schedule] def validate(event: ScheduleEvent): Either[String, ScheduleEvent] =
    val recurrence = event.recurrence match
      case Recurrence.Once(start, end) => validateInterval(TimeInterval(start, end)).void
      case Recurrence.Weekly(day, start, end, overnight, from, until) =>
        val duration = Duration.between(start, end).plusDays(if overnight then 1 else 0)
        for
          _ <- zone(event.zoneId.getId)
          _ <- Either.cond(!duration.isNegative && !duration.isZero && duration.compareTo(Duration.ofHours(24)) <= 0, (), "Weekly wall duration must be positive and at most 24 hours")
          _ <- Either.cond(until.forall(!_.isBefore(from)), (), "Invalid recurrence validity dates")
        yield ()
    zone(event.zoneId.getId).flatMap(_ => recurrence).flatMap(_ => Either.cond(event.title.trim.nonEmpty && event.title.length <= 200, event, "Invalid title"))

  private[schedule] def resolve(local: LocalDateTime, zoneId: ZoneId): Instant =
    val offsets = zoneId.getRules.getValidOffsets(local).asScala.toList
    offsets.headOption match
      case Some(offset) => local.toInstant(offset)
      case None =>
        val transition = zoneId.getRules.getTransition(local)
        transition.getDateTimeAfter.toInstant(transition.getOffsetAfter)

  private[schedule] def clip(interval: TimeInterval, window: TimeInterval): Option[TimeInterval] =
    val start = if interval.start.isAfter(window.start) then interval.start else window.start
    val end = if interval.end.isBefore(window.end) then interval.end else window.end
    Option.when(end.isAfter(start))(TimeInterval(start, end))

  private[schedule] def expand(events: List[ScheduleEvent], window: TimeInterval, excluded: Set[(ScheduleEventId, LocalDate)] = Set.empty): Either[String, List[ScheduleOccurrence]] =
    for
      _ <- validateWindow(window)
      occurrences <- events.traverse { event =>
        validate(event).flatMap { valid =>
          val intervals = valid.recurrence match
            case Recurrence.Once(start, end) => Right(List((TimeInterval(start, end), Option.empty[LocalDate])))
            case Recurrence.Weekly(day, start, end, overnight, from, until) =>
              zone(event.zoneId.getId).flatMap { tz =>
                val first = window.start.atZone(tz).toLocalDate.minusDays(1)
                val last = window.end.atZone(tz).toLocalDate
                val dates = List.unfold(first)(date => Option.when(!date.isAfter(last))((date, date.plusDays(1))))
                dates.filter(date => !excluded.contains((event.id,date)) && date.getDayOfWeek == day && !date.isBefore(from) && until.forall(!date.isAfter(_))).traverse { date =>
                  val interval = TimeInterval(resolve(date.atTime(start), tz), resolve((if overnight then date.plusDays(1) else date).atTime(end), tz))
                  if !interval.end.isAfter(window.start) || !interval.start.isBefore(window.end) then Right(None)
                  else validateInterval(interval).map(valid => Some((valid,Some(date))))
                }.map(_.flatten)
              }
          intervals.map(_.flatMap { case (interval,date) => clip(interval, window).map(part => ScheduleOccurrence(event.id, interval, part,date)) })
        }
      }
    yield occurrences.flatten.sortBy(o => (o.clipped.start, o.clipped.end, o.eventId.value.toString))

  private[schedule] def merge(intervals: List[TimeInterval]): Either[String, List[TimeInterval]] =
    intervals.traverse(validateInterval).map(_.sortBy(i => (i.start, i.end)).foldLeft(List.empty[TimeInterval]) { (reversed, next) =>
      reversed match
        case head :: tail if !next.start.isAfter(head.end) => TimeInterval(head.start, if next.end.isAfter(head.end) then next.end else head.end) :: tail
        case _ => next :: reversed
    }.reverse)

  private[schedule] def available(window: TimeInterval, occupied: List[TimeInterval]): Either[String, List[AvailableTimeSlot]] =
    for
      _ <- validateWindow(window)
      merged <- merge(occupied)
      clipped = merged.flatMap(clip(_, window))
      folded = clipped.foldLeft((window.start, List.empty[AvailableTimeSlot])) { case ((cursor, slots), block) =>
        val updated = if block.start.isAfter(cursor) then AvailableTimeSlot(TimeInterval(cursor, block.start)) :: slots else slots
        (block.end, updated)
      }
      (cursor, reversed) = folded
      result = if cursor.isBefore(window.end) then AvailableTimeSlot(TimeInterval(cursor, window.end)) :: reversed else reversed
    yield result.reverse

  private[schedule] def current(slots: List[AvailableTimeSlot], now: Instant): Option[AvailableTimeSlot] =
    slots.find(s => !now.isBefore(s.interval.start) && now.isBefore(s.interval.end)).map(s => AvailableTimeSlot(TimeInterval(now, s.interval.end)))

  /** Strictly future slot; a current slot is returned separately by current(). */
  private[schedule] def next(slots: List[AvailableTimeSlot], now: Instant): Option[AvailableTimeSlot] =
    slots.filter(_.interval.start.isAfter(now)).sortBy(_.interval.start).headOption

  /** Merge again so callers cannot double-count duplicated/overlapping slots.
    * Sum exact elapsed seconds before rounding down to whole minutes.
    */
  private[schedule] def availableMinutes(slots: List[AvailableTimeSlot]): Either[String, Long] =
    merge(slots.map(_.interval)).map(_.map(i => Duration.between(i.start, i.end)).foldLeft(Duration.ZERO)(_.plus(_)).toMinutes)

