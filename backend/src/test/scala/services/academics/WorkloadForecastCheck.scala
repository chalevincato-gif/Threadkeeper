package services.academics
import cats.effect.{IO,IOApp}
import services.academics.objects.*
import services.academics.utils.WorkloadForecast
import services.commitments.objects.*
import services.schedule.objects.*
import services.focus.objects.FocusSegment
import java.time.*
import java.util.UUID
object WorkloadForecastCheck extends IOApp.Simple:
  private val date=LocalDate.parse("2026-11-02")
  private val now=date.atStartOfDay(ZoneId.of("UTC")).toInstant
  private def task(id: Int,estimate: Option[Int],deadline: Option[LocalDate],status: CommitmentStatus=CommitmentStatus.Active)=
    CommitmentRecord(CommitmentId(new UUID(0,id)),"Task "+id,"","",status,Priority.High,deadline,"","",None,"",now,now,estimate)
  def run: IO[Unit] =
    val a=task(1,Some(150),Some(date.plusDays(1)))
    val b=task(2,Some(120),Some(date.plusDays(1)))
    val d=List(AcademicDay(date,60,60,0),AcademicDay(date.plusDays(1),120,120,0))
    val forecast=WorkloadForecast.calculate(d,List(a,b),Nil,Nil,Set.empty,Map.empty,date)
    val dependency=DependencyRecord(b.id,a.id,now)
    val projected=WorkloadForecast.calculate(d,List(a,b.copy(status=CommitmentStatus.Blocked)),Nil,List(dependency),Set.empty,Map.empty,date)
    val blocked=WorkloadForecast.calculate(d,List(a.copy(estimatedMinutes=None),b),Nil,List(dependency),Set.empty,Map.empty,date)
    val reduced=WorkloadForecast.calculate(d,List(a),Nil,Nil,Set.empty,Map(a.id->100.0),date)
    val unknown=WorkloadForecast.calculate(d,List(task(3,None,None)),Nil,Nil,Set.empty,Map.empty,date)
    val noDeadline=WorkloadForecast.calculate(d,List(task(4,Some(30),None)),Nil,Nil,Set.empty,Map.empty,date)
    val parentId=AcademicMilestoneId(new UUID(2,1))
    val courseId=AcademicCourseId(new UUID(3,1))
    val links=List(AcademicMilestoneRecord(parentId,courseId,a.id,AcademicKind.Project,None,1,io.circe.Json.Null),
      AcademicMilestoneRecord(AcademicMilestoneId(new UUID(2,2)),courseId,b.id,AcademicKind.Subtask,Some(parentId),1,io.circe.Json.Null))
    val grouped=WorkloadForecast.calculate(d,List(a,b),links,Nil,Set.empty,Map.empty,date)
    val waiting=WorkloadForecast.calculate(d,List(a,b),Nil,List(dependency),Set(a.id),Map.empty,date)
    val earlier=WorkloadForecast.calculate(d,List(a.copy(nextActionDate=Some(date.plusDays(1)))),Nil,Nil,Set.empty,Map.empty,date)
    val urgent=task(5,Some(60),Some(date))
    val prerequisite=task(6,Some(60),Some(date.plusDays(10)))
    val ordinary=task(7,Some(60),Some(date.plusDays(1)))
    val inherited=WorkloadForecast.calculate(d,List(ordinary,urgent,prerequisite),Nil,List(DependencyRecord(urgent.id,prerequisite.id,now)),Set.empty,Map.empty,date)
    val zone=ZoneId.of("America/New_York")
    val spring=LocalDate.parse("2026-03-08")
    val start=spring.atStartOfDay(zone).toInstant
    val end=spring.plusDays(1).atStartOfDay(zone).toInstant
    val capacity=WorkloadForecast.capacity(List(spring),zone,LocalTime.MIDNIGHT,LocalTime.of(23,0),720,Set(7),List(AvailableTimeSlot(TimeInterval(start,end))),Nil,start)
    val recorded=WorkloadForecast.capacity(List(date),ZoneId.of("UTC"),LocalTime.of(8,0),LocalTime.of(18,0),120,Set(1),
      List(AvailableTimeSlot(TimeInterval(date.atTime(8,0).toInstant(ZoneOffset.UTC),date.atTime(18,0).toInstant(ZoneOffset.UTC)))),
      List(FocusSegment(UUID.randomUUID(),now,Some(now.plusSeconds(1800)))),now.plusSeconds(3600))
    List(
      (forecast.allocations.map(_.minutes).sum==180 && forecast.tasks.map(_.unallocatedMinutes).sum==90,"shared capacity never overbooked"),
      (forecast.weeks.head.overloaded && forecast.weeks.head.deadlineCount==2,"deadline cluster pressure is visible"),
      (blocked.tasks.find(_.commitmentId==b.id).exists(_.issues.contains(ForecastIssue.Blocked)),"unknown prerequisite cannot unlock downstream planning"),
      (projected.tasks.find(_.commitmentId==b.id).exists(t=>t.suggestedStart.nonEmpty && !t.issues.contains(ForecastIssue.Blocked)),"currently blocked task can follow a fully projected known prerequisite without changing real status"),
      (reduced.tasks.head.remainingMinutes.contains(50),"actual focus subtracts from remaining estimates"),
      (unknown.unknownEstimates==1 && unknown.unknownDeadlines==1 && unknown.allocations.isEmpty,"unknown data is not invented"),
      (Duration.between(start,end).toHours==23 && capacity.head.freeMinutes==1320,"DST spring day uses actual elapsed capacity"),
      (recorded.head.capacityMinutes==90,"recorded daily focus reduces study budget"),
      (grouped.tasks.size==1 && grouped.tasks.head.commitmentId==b.id,"parent aggregate estimates never duplicate stage effort"),
      (noDeadline.tasks.head.issues.contains(ForecastIssue.MissingDeadline) && !noDeadline.tasks.head.issues.contains(ForecastIssue.InsufficientCapacity),"missing deadline is uncertainty, not fabricated capacity failure"),
      (waiting.allocations.isEmpty && waiting.tasks.forall(_.issues.contains(ForecastIssue.Blocked)),"waiting and downstream prerequisites remain uncertain"),
      (earlier.tasks.head.issues.contains(ForecastIssue.StartEarlier),"planned start later than latest feasible date is flagged"),
      (inherited.allocations.head.commitmentId==prerequisite.id,"prerequisite inherits dependent deadline urgency"),
      (WorkloadForecast.calculate(d,List(a.copy(status=CommitmentStatus.Completed)),Nil,Nil,Set.empty,Map.empty,date).tasks.isEmpty,"completed work is not counted again")
    ).foldLeft(IO.unit)((io,check)=>io *> AcademicTestSupport.check(check._1,check._2))
