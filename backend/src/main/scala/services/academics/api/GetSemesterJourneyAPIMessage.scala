package services.academics.api
import cats.effect.IO
import cats.syntax.all.*
import services.academics.objects.*
import services.academics.objects.apiTypes.SemesterJourneyResponse
import services.academics.tables.semester.SemesterTable
import services.academics.tables.academiccourse.AcademicCourseTable
import services.academics.tables.academicmilestone.AcademicMilestoneTable
import services.academics.utils.WorkloadForecast
import services.commitments.tables.commitment.CommitmentTable
import services.commitments.tables.dependency.DependencyTable
import services.commitments.tables.waitingitem.WaitingItemTable
import services.focus.tables.focussession.FocusSessionTable
import services.focus.tables.focussegment.FocusSegmentTable
import services.schedule.api.GetScheduleAvailabilityAPIMessage
import services.schedule.objects.TimeInterval
import services.system.HttpError
import services.system.api.APIMessage
import java.sql.Connection
import java.time.{ZoneId,LocalTime}
final case class GetSemesterJourneyAPIMessage(semesterId: Option[SemesterId],workingStart: String="08:00",workingEnd: String="22:00",dailyStudyMinutes: Int=120,studyDays: List[Int]=List(1,2,3,4,5)) extends APIMessage[SemesterJourneyResponse]:
  def plan(connection: Connection): IO[SemesterJourneyResponse] =
    for
      _ <- IO.raiseUnless(dailyStudyMinutes>=15 && dailyStudyMinutes<=720 && studyDays.distinct.size==studyDays.size && studyDays.forall(d=>d>=1 && d<=7))(HttpError.BadRequest("Invalid study budget or weekdays"))
      start <- IO(LocalTime.parse(workingStart)).adaptError {case _=>HttpError.BadRequest("Invalid working start")}
      end <- IO(LocalTime.parse(workingEnd)).adaptError {case _=>HttpError.BadRequest("Invalid working end")}
      _ <- IO.raiseUnless(end.isAfter(start))(HttpError.BadRequest("Working end must be after start"))
      semesters <- SemesterTable.list(connection)
      _ <- IO.raiseWhen(semesterId.exists(id=> !semesters.exists(_.semesterId==id)))(HttpError.NotFound("Semester not found"))
      courses <- AcademicCourseTable.list(connection)
      links <- AcademicMilestoneTable.list(connection)
      tasks <- CommitmentTable.list(connection,"")
      dependencies <- DependencyTable.listAll(connection)
      pending <- WaitingItemTable.listPending(connection)
      totals <- FocusSessionTable.lifetimeMinutes(connection)
      now <- IO.realTimeInstant
      semester=semesterId.flatMap(id=>semesters.find(_.semesterId==id))
      zone=ZoneId.of(semester.fold("Asia/Shanghai")(_.zoneId))
      today=now.atZone(zone).toLocalDate
      dates=semester.toList.flatMap(s=>WorkloadForecast.days(s.startDate,s.endDate))
      windows=dates.filter(d=> !d.isBefore(today)).grouped(14).toList.map(group=>TimeInterval(group.head.atStartOfDay(zone).toInstant,group.last.plusDays(1).atStartOfDay(zone).toInstant))
      availability <- windows.traverse(window=>GetScheduleAvailabilityAPIMessage(window,zone.getId,now).plan(connection))
      segments <- semester.fold(IO.pure(List.empty[services.focus.objects.FocusSegment]))(s=>FocusSegmentTable.intersecting(connection,s.startDate.atStartOfDay(zone).toInstant,s.endDate.plusDays(1).atStartOfDay(zone).toInstant))
      capacities=WorkloadForecast.capacity(dates,zone,start,end,dailyStudyMinutes,studyDays.toSet,availability.flatMap(_.freeSlots),segments,now)
      forecast=WorkloadForecast.calculate(capacities,tasks,links,dependencies,pending.map(_.commitmentId).toSet,totals,today)
    yield SemesterJourneyResponse(semesters,courses,links,tasks,forecast,today)
