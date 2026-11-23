package services.planning
import cats.effect.{IO, IOApp}
import services.planning.utils.PlanningRules
import services.planning.objects.PlanningCandidate
import services.commitments.objects.*
import java.time.{Instant, LocalDate}
import java.util.UUID
object PlanningRulesCheck extends IOApp.Simple:
  def run: IO[Unit] =
    val today = LocalDate.parse("2026-11-04")
    val record = CommitmentRecord(CommitmentId(UUID.fromString("00000000-0000-0000-0000-000000000001")),"task","","test",CommitmentStatus.Active,Priority.Low,None,"","",None,"",Instant.EPOCH,Instant.EPOCH,Some(30))
    val normal = PlanningCandidate(record,RiskLevel.Low,Some(30),15,Nil)
    val overdue = normal.copy(commitment=record.copy(deadline=Some(today.minusDays(1))))
    val high = normal.copy(commitment=record.copy(priority=Priority.High))
    val risk = normal.copy(risk=RiskLevel.High)
    val fit = normal.copy(remainingMinutes=Some(10))
    val checks = List(
      PlanningRules.ordered(List(normal,overdue),today,15).head == overdue,
      PlanningRules.ordered(List(normal,high),today,15).head == high,
      PlanningRules.ordered(List(high,risk),today,15).head == risk,
      PlanningRules.ordered(List(normal,fit),today,15).head == fit,
      PlanningRules.ordered(Nil,today,15).isEmpty,
      PlanningRules.ordered(List(high,overdue),today,15).head == overdue,
      PlanningRules.suggested(Some(90),15,15)==15,
      PlanningRules.suggested(Some(90),120,25)==25,
      PlanningRules.suggested(Some(5),120,25)==5,
      PlanningRules.suggested(None,10,15)==10,
      PlanningRules.suggested(Some(0),30,15)==15,
      PlanningRules.suggested(Some(5),30,15)==5,
      PlanningRules.ordered(List(normal.copy(commitment=record.copy(id=CommitmentId(UUID.fromString("00000000-0000-0000-0000-000000000002")))),normal),today,15).head==normal,
      PlanningRules.ordered(List(normal.copy(commitment=record.copy(deadline=Some(today.plusDays(2)))),normal.copy(commitment=record.copy(deadline=Some(today.plusDays(1))))),today,15).head.commitment.deadline.contains(today.plusDays(1)))
    IO.raiseUnless(checks.forall(identity))(new AssertionError("Planning ordering failed")) *>
      IO.println("PASS planning overdue, priority, risk, slot fit, empty candidates")
