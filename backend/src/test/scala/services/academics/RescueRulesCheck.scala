package services.academics
import cats.effect.{IO,IOApp}
import services.academics.objects.*
import services.academics.utils.{WorkloadForecast,RescueRules}
import services.commitments.objects.*
import services.schedule.objects.*
import java.time.*
import java.util.UUID
object RescueRulesCheck extends IOApp.Simple:
  private val date=LocalDate.parse("2026-11-09")
  private val now=date.atStartOfDay(ZoneOffset.UTC).toInstant
  private def task(id: Int,minutes: Option[Int],due: LocalDate,priority: Priority=Priority.Medium)=
    CommitmentRecord(CommitmentId(new UUID(0,id)),s"Task $id","","",CommitmentStatus.Active,priority,Some(due),"","",None,"",now,now,minutes)
  def run: IO[Unit] =
    val days=(0 until 3).toList.map(i=>AcademicDay(date.plusDays(i),120,120,0))
    val urgent=task(1,Some(120),date)
    val root=task(2,Some(120),date.plusDays(2))
    val child=task(3,Some(120),date.plusDays(2))
    val dep=DependencyRecord(child.id,root.id,now)
    val tasks=List(urgent,root,child)
    def forecast(strategy: RecoveryStrategy,ds: List[AcademicDay]=days,ts: List[CommitmentRecord]=tasks,dependencies: List[DependencyRecord]=List(dep))=
      WorkloadForecast.calculate(ds,ts,Nil,dependencies,Set.empty,Map.empty,date,strategy)
    val deadline=forecast(RecoveryStrategy.DeadlineFirst)
    val dependency=forecast(RecoveryStrategy.DependencyFirst)
    val balanced=forecast(RecoveryStrategy.Balanced)
    val s=RescueScenario(date,3,"UTC","08:00","18:00",120,List(1,2,3),List(RescueDayChange(date,true,0,0),RescueDayChange(date.plusDays(1),false,30,45)),List(RescueTaskChange(root.id,Some(date.plusDays(2)),60)))
    val changed=RescueRules.changed(tasks,s)
    val disrupted=RescueRules.disrupted(days,s)
    val unknown=forecast(RecoveryStrategy.DependencyFirst,days,List(root.copy(estimatedMinutes=None),child))
    val delayed=WorkloadForecast.calculate(days,tasks,Nil,List(dep),Set.empty,Map.empty,date,RecoveryStrategy.DeadlineFirst,Map(root.id->date.plusDays(2)))
    val slots=days.map(d=>AvailableTimeSlot(TimeInterval(d.date.atTime(8,0).toInstant(ZoneOffset.UTC),d.date.atTime(10,0).toInstant(ZoneOffset.UTC))))
    val blocks=RescueRules.blocks(deadline.allocations,slots,s,now)
    val zero=forecast(RecoveryStrategy.DeadlineFirst,days.map(_.copy(capacityMinutes=0)))
    List(
      (tasks==List(urgent,root,child)) -> "simulation does not mutate source records",
      (deadline==forecast(RecoveryStrategy.DeadlineFirst)) -> "deterministic repeat calculations",
      (deadline.allocations.head.commitmentId==urgent.id) -> "deadline strategy starts urgent work",
      (dependency.allocations.head.commitmentId==root.id) -> "dependency strategy starts unlocking work",
      (deadline.allocations!=dependency.allocations) -> "strategies have genuinely different results",
      (balanced.allocations.filter(_.commitmentId==root.id).map(_.date).distinct.size>1) -> "balanced strategy distributes work",
      (disrupted.map(_.capacityMinutes)==List(0,45,120)) -> "simultaneous lost day reduced time and unexpected commitments",
      changed.find(_.id==root.id).flatMap(_.estimatedMinutes).contains(180) -> "increased workload scenario",
      zero.allocations.isEmpty -> "zero capacity never allocates work",
      (zero.tasks.map(_.unallocatedMinutes).sum==360) -> "insufficient capacity exposes unfinished work",
      unknown.allocations.isEmpty -> "unknown prerequisite blocks dependent without invented estimate",
      delayed.allocations.filter(_.commitmentId==root.id).forall(_.date==date.plusDays(2)) -> "delayed assignment respects release date",
      dependency.tasks.find(_.commitmentId==urgent.id).exists(_.unallocatedMinutes==120) -> "deadline conflict reported rather than placing after deadline",
      blocks.exists(_.map((_,i)=>Duration.between(i.start,i.end).toMinutes).sum==deadline.allocations.map(_.minutes).sum) -> "daily allocations map to real free intervals",
      !RescueRules.valid(s.copy(dayChanges=s.dayChanges++s.dayChanges)) -> "duplicate day changes rejected",
      deadline.allocations.groupBy(_.date).forall((date,items)=>items.map(_.minutes).sum<=days.find(_.date==date).get.capacityMinutes) -> "daily capacity invariant"
    ).foldLeft(IO.unit)((io,test)=>io *> AcademicTestSupport.check(test._1,test._2))
