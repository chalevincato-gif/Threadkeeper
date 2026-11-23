package services.planning.api
import cats.effect.IO
import cats.syntax.all.*
import services.system.api.APIMessage
import services.system.HttpError
import services.commitments.api.GetCommitmentDetailAPIMessage
import services.commitments.tables.commitment.CommitmentTable
import services.commitments.tables.dependency.DependencyTable
import services.commitments.tables.waitingitem.WaitingItemTable
import services.commitments.api.ListCommitmentsAPIMessage
import services.commitments.objects.{CommitmentStatus, WaitingStatus}
import services.focus.tables.focussession.FocusSessionTable
import services.focus.objects.FocusStatus
import services.schedule.api.GetScheduleAvailabilityAPIMessage
import services.schedule.objects.{TimeInterval, AvailableTimeSlot}
import services.planning.objects.PlanningCandidate
import services.planning.objects.apiTypes.PlanningResponse
import services.planning.utils.{PlanningRules, PlanningHorizon}
import java.sql.Connection
import java.time.{ZoneId, LocalTime, Duration}
final case class GetRecommendationAPIMessage(zoneId: String, workingStart: String = "08:00", workingEnd: String = "22:00", starterMinutes: Int = 15, minimumMinutes: Option[Int] = None) extends APIMessage[PlanningResponse]:
  def plan(connection: Connection): IO[PlanningResponse] =
    for
      _ <- IO.raiseUnless(ZoneId.getAvailableZoneIds.contains(zoneId))(HttpError.BadRequest("Invalid timezone"))
      zone <- IO(ZoneId.of(zoneId)).adaptError { case _ => HttpError.BadRequest("Invalid timezone") }
      start <- IO(LocalTime.parse(workingStart)).adaptError { case _ => HttpError.BadRequest("Invalid working start") }
      end <- IO(LocalTime.parse(workingEnd)).adaptError { case _ => HttpError.BadRequest("Invalid working end") }
      _ <- IO.raiseUnless(end.isAfter(start) && starterMinutes >= 1 && starterMinutes <= 120 && minimumMinutes.forall(m => m >= 1 && m <= starterMinutes))(HttpError.BadRequest("Invalid planning window or starter duration"))
      now <- IO.realTimeInstant
      date = now.atZone(zone).toLocalDate
      days <- PlanningHorizon.windows(now,zone,start,end).traverse(w => GetScheduleAvailabilityAPIMessage(w,zoneId,now).plan(connection))
      slot = PlanningHorizon.useful(days.flatMap(_.freeSlots),now,minimumMinutes.getOrElse(math.min(starterMinutes,5)))
      available = slot.fold(0L)(s => Duration.between(s.interval.start,s.interval.end).toMinutes)
      listed <- ListCommitmentsAPIMessage("",Some(date)).plan(connection)
      dependencies <- DependencyTable.listAll(connection)
      waiting <- WaitingItemTable.listPending(connection)
      byId = listed.commitments.map(v => v.commitment.id -> v.commitment).toMap
      blocked = dependencies.filter(d => byId.get(d.blockingCommitmentId).exists(c => CommitmentStatus.isOpen(c.status))).map(_.commitmentId).toSet
      waitingIds = waiting.map(_.commitmentId).toSet
      totals <- FocusSessionTable.lifetimeMinutes(connection)
      eligible = listed.commitments.filter(d => d.commitment.status == CommitmentStatus.Active && !blocked.contains(d.commitment.id) && !waitingIds.contains(d.commitment.id))
      candidates = eligible.map { d =>
        val actual = totals.getOrElse(d.commitment.id,0.0)
        val remaining = d.commitment.estimatedMinutes.map(e => math.max(0.0,e-actual))
        val suggested = PlanningRules.suggested(remaining,available,starterMinutes)
        val reasons = List("Ordered by deadline urgency, risk, priority, then fit within the available slot") ++
          (if d.commitment.deadline.exists(_.isBefore(date)) then List("Overdue commitment") else Nil) ++
          (remaining match
            case None => List("No estimate: a short starter session is suggested")
            case Some(m) if m == 0 => List("Estimate already used: reassess scope; a short continuation is suggested")
            case Some(m) if m > available => List("Partial progress only: remaining estimate exceeds this slot", "Another session will be required; consider a longer slot for uninterrupted work")
            case Some(m) if m > suggested => List("Partial progress only: remaining estimate exceeds the default session duration", "Another session will be required")
            case Some(_) => List("Remaining estimate fits this slot"))
        PlanningCandidate(d.commitment,d.risk.level,remaining,suggested,reasons)
      }
      ordered = PlanningRules.ordered(candidates,date,available)
      running <- FocusSessionTable.hasRunning(connection)
      usable = if available < 1 || running then Nil else ordered
      longerSlot = usable.headOption.flatMap(_.remainingMinutes).filter(_ > available).flatMap(required => PlanningHorizon.longer(days.flatMap(_.freeSlots),now,required))
      messages = (if running then List("A focus session is already running; continue or pause it first") else Nil) ++
        (if eligible.isEmpty then List("No actionable commitments: add a task or resolve waiting items and dependencies") else Nil) ++
        (if slot.exists(_.interval.start.isAfter(now)) then List("Currently unavailable: recommendation is for the next free slot") else Nil) ++
        (if available < 1 then List("No available focus time in the current planning horizon") else Nil)
    yield PlanningResponse(usable.headOption,usable.drop(1).take(3),slot,available,messages,longerSlot)
