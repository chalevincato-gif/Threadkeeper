package services.schedule.utils
import cats.syntax.all.*
import services.schedule.objects.*
import java.time.LocalDate
object ScheduleExceptions:
  private[schedule] def origin(event: ScheduleEvent, date: LocalDate): Either[String, TimeInterval] =
    if date.getYear < 1 || date.getYear > 9998 then Left("Occurrence date must be within years 1..9998")
    else originalInterval(event,date)
  private def originalInterval(event: ScheduleEvent, date: LocalDate): Either[String, TimeInterval] = event.recurrence match
    case Recurrence.Once(_,_) => Left("Exceptions require a weekly event")
    case Recurrence.Weekly(day,start,end,overnight,from,until) =>
      Either.cond(date.getDayOfWeek == day && !date.isBefore(from) && until.forall(!date.isAfter(_)),
        TimeInterval(ScheduleEngine.resolve(date.atTime(start),event.zoneId),ScheduleEngine.resolve((if overnight then date.plusDays(1) else date).atTime(end),event.zoneId)),"Date is outside weekly recurrence")
  private[schedule] def expand(events: List[ScheduleEvent], exceptions: List[ScheduleException], window: TimeInterval): Either[String,List[ScheduleOccurrence]] =
    val byId=events.map(e => e.id -> e).toMap
    val valid=exceptions.filter(x => byId.get(x.eventId).exists(e => origin(e,x.originalDate).isRight))
    val keys=valid.map(x => (x.eventId,x.originalDate)).toSet
    for
      base <- ScheduleEngine.expand(events,window,keys)
      changed <- valid.traverse { x =>
        val event=byId(x.eventId)
        origin(event,x.originalDate).map { original =>
          val interval=x.replacement.getOrElse(original)
          ScheduleEngine.clip(interval,window).map(part => ScheduleOccurrence(x.eventId,interval,part,Some(x.originalDate),Some(if x.replacement.isEmpty then OccurrenceExceptionKind.Cancelled else OccurrenceExceptionKind.Modified)))
        }
      }
    yield (base ++ changed.flatten)
      .sortBy(o => (o.clipped.start,o.clipped.end,o.eventId.value.toString))
