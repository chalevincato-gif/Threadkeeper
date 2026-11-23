package services.insights.api
import cats.effect.IO
import cats.syntax.all.*
import services.system.api.APIMessage
import services.system.HttpError
import services.focus.tables.focussession.FocusSessionTable
import services.focus.tables.focussegment.FocusSegmentTable
import services.commitments.tables.commitment.CommitmentTable
import services.commitments.objects.{CommitmentStatus, Priority}
import services.insights.objects.apiTypes.*
import services.insights.utils.FocusTimeRules
import services.schedule.api.GetScheduleAvailabilityAPIMessage
import services.schedule.objects.TimeInterval
import java.sql.Connection
import java.time.{LocalDate, ZoneId, LocalTime, Duration}
final case class GetFocusReviewAPIMessage(weekStart: String, zoneId: String, workingStart: String = "08:00", workingEnd: String = "22:00") extends APIMessage[FocusReviewResponse]:
  def plan(connection: Connection): IO[FocusReviewResponse] =
    for
      _ <- IO.raiseUnless(ZoneId.getAvailableZoneIds.contains(zoneId))(HttpError.BadRequest("Invalid timezone"))
      date <- IO(LocalDate.parse(weekStart)).adaptError { case _ => HttpError.BadRequest("Invalid week start") }
      zone <- IO(ZoneId.of(zoneId)).adaptError { case _ => HttpError.BadRequest("Invalid timezone") }
      start <- IO(LocalTime.parse(workingStart)).adaptError { case _ => HttpError.BadRequest("Invalid working start") }
      end <- IO(LocalTime.parse(workingEnd)).adaptError { case _ => HttpError.BadRequest("Invalid working end") }
      _ <- IO.raiseUnless(end.isAfter(start))(HttpError.BadRequest("Working end must follow start"))
      now <- IO.realTimeInstant
      commitments <- CommitmentTable.list(connection,"")
      completions <- services.commitments.tables.commitmentcompletion.CommitmentCompletionTable.list(connection)
      weekLeft = date.atStartOfDay(zone).toInstant
      weekRight = date.plusDays(7).atStartOfDay(zone).toInstant
      sessions <- FocusSessionTable.forReview(connection,weekLeft,weekRight)
      lifetime <- FocusSessionTable.lifetimeMinutesForReview(connection,weekLeft,weekRight)
      historyLeft = date.minusDays(21).atStartOfDay(zone).toInstant
      history <- FocusSegmentTable.intersecting(connection,historyLeft,weekRight)
      segments = history.filter(s => s.startedAt.isBefore(weekRight) && s.endedAt.forall(_.isAfter(weekLeft)))
      weeks = (0 until 4).toList.map { index =>
        val left=date.minusDays(21).plusDays(index*7L)
        val activeDays=(0 until 7).count { offset =>
          val day=left.plusDays(offset)
          FocusTimeRules.minutes(history,day.atStartOfDay(zone).toInstant,day.plusDays(1).atStartOfDay(zone).toInstant,now)>0
        }
        FocusWeekInsight(left.toString,FocusTimeRules.minutes(history,left.atStartOfDay(zone).toInstant,left.plusDays(7).atStartOfDay(zone).toInstant,now),activeDays)
      }
      total = FocusTimeRules.minutes(segments,weekLeft,weekRight,now)
      activeIds = segments.filter(s => FocusTimeRules.minutes(List(s),weekLeft,weekRight,now)>0).map(_.sessionId).toSet
      rows = sessions.filter(s => activeIds.contains(s.id)).groupBy(s => s.commitmentId.map(_.value).getOrElse(s.id)).toList.map { case (_, group) =>
        val id = group.head.commitmentId
        val record = id.flatMap(cid => commitments.find(_.id == cid))
        val estimate = record.flatMap(_.estimatedMinutes)
        val actual = id.flatMap(lifetime.get).getOrElse(group.map(_.actualSeconds).sum / 60.0)
        FocusCommitmentInsight(group.head.commitmentTitleSnapshot,estimate,actual,estimate.map(actual-_),estimate.map(e => (actual-e)/e*100),record.exists(_.status == CommitmentStatus.Completed))
      }.sortBy(r => (-r.actualMinutes,r.title))
      days <- (0 until 7).toList.traverse { offset =>
        val day = date.plusDays(offset)
        val window = TimeInterval(day.atTime(start).atZone(zone).toInstant,day.atTime(end).atZone(zone).toInstant)
        GetScheduleAvailabilityAPIMessage(window,zoneId,now).plan(connection).map { availability =>
          FocusDayInsight(day.toString,FocusTimeRules.minutes(segments,day.atStartOfDay(zone).toInstant,day.plusDays(1).atStartOfDay(zone).toInstant,now),Duration.between(window.start,window.end).toMinutes-availability.availableMinutes,availability.availableMinutes,availability.occurrences.count(!_.exception.contains(services.schedule.objects.OccurrenceExceptionKind.Cancelled)),
            completions.filter(c=>c.completedAt.atZone(zone).toLocalDate==day && !c.completedAt.isAfter(now)).map(_.sourceCommitmentId).distinct)
        }
      }
      over = rows.count(r => r.completed && r.differenceMinutes.exists(_ > 0))
      highPriority = commitments.filter(c => c.priority == Priority.High && CommitmentStatus.isOpen(c.status)).sortBy(c => (c.deadline.map(_.toString).getOrElse("9999"),c.id.value.toString)).map(_.title)
      unfinished = highPriority.size
      observations = List(s"$unfinished high-priority commitments remain unfinished",s"$over completed commitments exceeded their estimates") ++
        days.minByOption(_.availableMinutes).map(d => s"${d.date} has the least available working time: ${d.availableMinutes} minutes").toList ++
        days.filter(_.availableMinutes == 0).map(d => s"${d.date}: recorded activities fill the working window")
    yield FocusReviewResponse(total,activeIds.size,if activeIds.isEmpty then 0 else total/activeIds.size,rows.count(r => r.completed && r.estimatedMinutes.nonEmpty),rows.count(r => r.estimatedMinutes.isEmpty && r.actualMinutes>0),rows,days,observations,weeks,highPriority.take(20))
