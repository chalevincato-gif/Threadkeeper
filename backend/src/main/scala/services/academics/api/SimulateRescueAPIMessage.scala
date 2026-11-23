package services.academics.api
import cats.effect.IO
import cats.syntax.all.*
import io.circe.syntax.*
import services.academics.objects.*
import services.academics.objects.apiTypes.*
import services.academics.tables.academiccourse.AcademicCourseTable
import services.academics.tables.academicmilestone.AcademicMilestoneTable
import services.academics.utils.{WorkloadForecast,RescueRules}
import services.commitments.tables.commitment.CommitmentTable
import services.commitments.tables.dependency.DependencyTable
import services.commitments.tables.waitingitem.WaitingItemTable
import services.focus.tables.focussession.FocusSessionTable
import services.focus.tables.focussegment.FocusSegmentTable
import services.schedule.api.GetScheduleAvailabilityAPIMessage
import services.schedule.objects.TimeInterval
import services.system.{HttpError}
import services.system.api.APIMessage
import java.sql.Connection
import java.time.{ZoneId,LocalTime}
import java.security.MessageDigest
import java.nio.charset.StandardCharsets.UTF_8
final case class SimulateRescueAPIMessage(scenario: RescueScenario) extends APIMessage[RescuePreview]:
  def plan(connection: Connection): IO[RescuePreview] =
    for
      _ <- IO.blocking(connection.getTransactionIsolation).flatMap(level=>if level==Connection.TRANSACTION_READ_COMMITTED then IO.blocking(connection.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ)) else IO.unit)
      _ <- IO.raiseUnless(RescueRules.valid(scenario))(HttpError.BadRequest("Invalid rescue scenario"))
      zone <- IO(ZoneId.of(scenario.zoneId)).adaptError {case _=>HttpError.BadRequest("Invalid timezone")}
      start <- IO(LocalTime.parse(scenario.workingStart)).adaptError {case _=>HttpError.BadRequest("Invalid working start")}
      end <- IO(LocalTime.parse(scenario.workingEnd)).adaptError {case _=>HttpError.BadRequest("Invalid working end")}
      now <- IO.realTimeInstant
      today=now.atZone(zone).toLocalDate
      _ <- IO.raiseUnless(end.isAfter(start) && !scenario.firstDate.isBefore(today) && !scenario.firstDate.isAfter(today.plusDays(28)))(HttpError.BadRequest("Choose a future recovery window within 28 days"))
      tasks <- CommitmentTable.list(connection,"")
      _ <- IO.raiseUnless(scenario.taskChanges.forall(c=>tasks.exists(_.id==c.commitmentId)))(HttpError.BadRequest("Scenario task no longer exists"))
      dependencies <- DependencyTable.listAll(connection)
      pending <- WaitingItemTable.listPending(connection)
      totals <- FocusSessionTable.lifetimeMinutes(connection)
      courses <- AcademicCourseTable.list(connection)
      links <- AcademicMilestoneTable.list(connection)
      dates=WorkloadForecast.days(scenario.firstDate,scenario.firstDate.plusDays(scenario.days-1))
      availability <- dates.grouped(14).toList.traverse(group=>GetScheduleAvailabilityAPIMessage(TimeInterval(group.head.atStartOfDay(zone).toInstant,group.last.plusDays(1).atStartOfDay(zone).toInstant),zone.getId,now).plan(connection))
      segments <- FocusSegmentTable.intersecting(connection,dates.head.atStartOfDay(zone).toInstant,dates.last.plusDays(1).atStartOfDay(zone).toInstant)
      slots=availability.flatMap(_.freeSlots)
      days=WorkloadForecast.capacity(dates,zone,start,end,scenario.dailyStudyMinutes,scenario.studyDays.toSet,slots,segments,now)
      waiting=pending.map(_.commitmentId).toSet
      original=WorkloadForecast.calculate(days,tasks,links,dependencies,waiting,totals,today)
      strategies=RecoveryStrategy.values.toList.map(strategy=>RescuePlan(strategy,WorkloadForecast.calculate(RescueRules.disrupted(days,scenario),RescueRules.changed(tasks,scenario),links,dependencies,waiting,totals,today,strategy,scenario.taskChanges.flatMap(c=>c.availableFrom.map(c.commitmentId->_)).toMap)))
      // No clock in the source fingerprint: elapsed capacity is separately revalidated on apply.
      source=List(tasks.asJson.noSpaces,dependencies.asJson.noSpaces,pending.asJson.noSpaces,
        totals.toList.sortBy(_._1.value.toString).map((id,m)=>s"${id.value}:$m").mkString("|"),courses.asJson.noSpaces,links.asJson.noSpaces,
        availability.flatMap(_.events).asJson.noSpaces,availability.flatMap(_.occurrences).asJson.noSpaces,segments.asJson.noSpaces,scenario.asJson.noSpaces).mkString("\n")
      hash=MessageDigest.getInstance("SHA-256").digest(source.getBytes(UTF_8)).map(b=>f"${b & 0xff}%02x").mkString
    yield RescuePreview(hash,now,tasks,courses,links,dependencies,original,strategies,slots)
