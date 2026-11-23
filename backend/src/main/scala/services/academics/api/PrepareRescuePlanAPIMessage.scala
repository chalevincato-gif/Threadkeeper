package services.academics.api
import cats.effect.IO
import services.academics.objects.*
import services.academics.utils.RescueRules
import services.commitments.objects.*
import services.system.HttpError
import services.system.api.APIMessage
import java.sql.Connection
import java.time.Instant
final case class PrepareRescuePlanAPIMessage(scenario: RescueScenario,snapshot: String,strategy: RecoveryStrategy,
  allocations: List[AcademicAllocation],generatedAt: Instant) extends APIMessage[List[RescueBlock]]:
  def plan(connection: Connection): IO[List[RescueBlock]] =
    for
      preview <- SimulateRescueAPIMessage(scenario).plan(connection)
      _ <- IO.raiseUnless(preview.snapshot==snapshot)(HttpError.Conflict("Source data changed; simulate again"))
      forecast=preview.strategies.find(_.strategy==strategy).get.forecast
      tasks=preview.commitments.map(t=>t.id->t).toMap
      days=forecast.days.map(d=>d.date->d.capacityMinutes).toMap
      reports=forecast.tasks.map(t=>t.commitmentId->t).toMap
      _ <- IO.raiseUnless(allocations.nonEmpty && allocations.size<=2000 && allocations.forall(a=>a.minutes>0 && days.contains(a.date) &&
        reports.get(a.commitmentId).exists(r=>r.remainingMinutes.exists(_>0) && !r.issues.contains(ForecastIssue.Blocked)) &&
        tasks.get(a.commitmentId).exists(t=>t.deadline.forall(d=> !a.date.isAfter(d))) &&
        scenario.taskChanges.find(_.commitmentId==a.commitmentId).flatMap(_.availableFrom).forall(d=> !a.date.isBefore(d))) &&
        allocations.groupBy(_.date).forall((date,items)=>items.map(_.minutes.toLong).sum<=days(date)) &&
        allocations.groupBy(_.commitmentId).forall((id,items)=>items.map(_.minutes.toLong).sum<=reports(id).remainingMinutes.getOrElse(0)))(HttpError.BadRequest("Allocations exceed capacity, workload, deadline or readiness"))
      placed <- IO.fromEither(RescueRules.blocks(allocations,preview.freeSlots,scenario,generatedAt).left.map(HttpError.BadRequest.apply))
      now <- IO.realTimeInstant
      _ <- IO.raiseUnless(!generatedAt.isAfter(now) && placed.forall((_,interval)=> !interval.start.isBefore(now)))(HttpError.Conflict("A proposed block has elapsed; simulate again"))
      open=preview.commitments.filter(t=>CommitmentStatus.isOpen(t.status)).map(_.id).toSet
      _ <- IO.raiseUnless(preview.dependencies.filter(d=>open(d.blockingCommitmentId)).forall { d =>
        val child=placed.filter(_._1==d.commitmentId)
        val parent=placed.filter(_._1==d.blockingCommitmentId)
        child.isEmpty || (reports.get(d.blockingCommitmentId).flatMap(_.remainingMinutes).exists(m=>parent.map(p=>java.time.Duration.between(p._2.start,p._2.end).toMinutes).sum==m) &&
          parent.nonEmpty && !parent.map(_._2.end).max.isAfter(child.map(_._2.start).min))
      })(HttpError.BadRequest("Finish each prerequisite before its dependent blocks"))
    yield placed.map((id,interval)=>RescueBlock(id,interval,tasks(id).title))
