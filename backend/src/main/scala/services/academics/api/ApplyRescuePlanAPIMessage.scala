package services.academics.api
import cats.effect.IO
import cats.syntax.all.*
import io.circe.syntax.*
import services.academics.objects.*
import services.commitments.api.UpdateCommitmentAPIMessage
import services.commitments.tables.commitment.CommitmentTable
import services.schedule.api.ReserveRecoveryBlockAPIMessage
import services.schedule.tables.scheduleevent.ScheduleEventTable
import services.schedule.objects.*
import services.system.HttpError
import services.system.api.APIMessage
import services.commitments.objects.apiTypes.SimpleOkResponse
import java.sql.Connection
import java.time.{Instant,ZoneId}
import java.util.UUID
import java.nio.charset.StandardCharsets.UTF_8
final case class ApplyRescuePlanAPIMessage(requestId: UUID,scenario: RescueScenario,snapshot: String,strategy: RecoveryStrategy,
  allocations: List[AcademicAllocation],generatedAt: Instant,blocks: List[RescueBlock]) extends APIMessage[SimpleOkResponse]:
  def plan(connection: Connection): IO[SimpleOkResponse] =
    for
      _ <- IO.raiseUnless(blocks.nonEmpty && blocks.size<=4000 && services.academics.utils.RescueRules.valid(scenario))(HttpError.BadRequest("Invalid recovery application"))
      zone <- IO(ZoneId.of(scenario.zoneId)).adaptError {case _=>HttpError.BadRequest("Invalid timezone")}
      // Stable IDs bind an exact request, including all edits, to its existing Schedule records.
      key=s"$requestId|$snapshot|${scenario.asJson.noSpaces}|${strategy.code}|${allocations.asJson.noSpaces}|$generatedAt|${blocks.asJson.noSpaces}"
      events=blocks.zipWithIndex.map((b,i)=>ScheduleEvent(ScheduleEventId(UUID.nameUUIDFromBytes(s"$key|$i".getBytes(UTF_8))),s"Rescue: ${b.title}".take(200),EventKind.Personal,zone,Recurrence.Once(b.interval.start,b.interval.end)))
      existing <- events.traverse(e=>ScheduleEventTable.find(connection,e.id))
      dates=blocks.groupBy(_.commitmentId).toList.sortBy(_._1.value.toString).map((id,items)=>id->items.map(_.interval.start.atZone(zone).toLocalDate).min)
      tasks <- dates.traverse((id,_)=>CommitmentTable.findByIdForUpdate(connection,id).flatMap(t=>IO.fromOption(t)(HttpError.Conflict("Task removed; simulate again"))))
      replay=existing.zip(events).forall((stored,event)=>stored.contains(event)) && dates.forall((id,date)=>tasks.find(_.id==id).exists(_.nextActionDate.contains(date)))
      _ <- if replay then IO.unit else for
        _ <- IO.raiseWhen(existing.exists(_.nonEmpty))(HttpError.Conflict("Recovery blocks changed; inspect Calendar and simulate again"))
        prepared <- PrepareRescuePlanAPIMessage(scenario,snapshot,strategy,allocations,generatedAt).plan(connection)
        _ <- IO.raiseUnless(prepared==blocks)(HttpError.Conflict("Preview changed; prepare the plan again"))
        _ <- events.traverse(e=>ReserveRecoveryBlockAPIMessage(e).plan(connection))
        _ <- dates.traverse { (id,date) =>
          val t=tasks.find(_.id==id).get
          UpdateCommitmentAPIMessage(t.id,t.title,t.description,t.area,t.priority,t.deadline,t.consequenceOfDelay,t.nextAction,Some(date),t.estimatedMinutes).plan(connection)
        }
      yield ()
    yield SimpleOkResponse(true)
