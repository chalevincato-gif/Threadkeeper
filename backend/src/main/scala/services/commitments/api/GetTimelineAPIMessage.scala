package services.commitments.api

import cats.effect.IO
import services.commitments.objects.TimelineEntryKind
import services.commitments.objects.apiTypes.{TimelineEntry, TimelineResponse}
import services.commitments.tables.commitment.CommitmentTable
import services.commitments.tables.waitingitem.WaitingItemTable
import services.commitments.utils.{CommitmentViews, RiskRules}
import services.system.api.NoRequestMessage

import java.sql.Connection

final case class GetTimelineAPIMessage() extends NoRequestMessage[TimelineResponse]:

  override def plan(connection: Connection): IO[TimelineResponse] =
    for
      all <- CommitmentTable.list(connection, "")
      views <- CommitmentViews.withRisk(connection, all)
      pendingWaiting <- WaitingItemTable.listPending(connection)
    yield
      val openViews = views.filter(view => RiskRules.isOpen(view.commitment.status))
      val viewById = views.map(view => view.commitment.id -> view).toMap
      val deadlineEntries = openViews.flatMap { view =>
        view.commitment.deadline.map { deadline =>
          TimelineEntry(
            date = deadline,
            kind = TimelineEntryKind.Deadline,
            commitmentId = view.commitment.id,
            commitmentTitle = view.commitment.title,
            detail = view.commitment.consequenceOfDelay,
            riskLevel = view.risk.level
          )
        }
      }
      val nextActionEntries = openViews.flatMap { view =>
        view.commitment.nextActionDate match
          case Some(date) if view.commitment.nextAction.trim.nonEmpty =>
            List(
              TimelineEntry(
                date = date,
                kind = TimelineEntryKind.NextAction,
                commitmentId = view.commitment.id,
                commitmentTitle = view.commitment.title,
                detail = view.commitment.nextAction,
                riskLevel = view.risk.level
              )
            )
          case _ => Nil
      }
      val followUpEntries = pendingWaiting.flatMap { item =>
        viewById.get(item.commitmentId).map { view =>
          TimelineEntry(
            date = item.followUpDate,
            kind = TimelineEntryKind.FollowUp,
            commitmentId = item.commitmentId,
            commitmentTitle = view.commitment.title,
            detail = s"${item.personOrOrganization} — ${item.expectedDescription}",
            riskLevel = view.risk.level
          )
        }
      }
      val entries = (deadlineEntries ++ nextActionEntries ++ followUpEntries)
        .sortBy(entry => (entry.date.toEpochDay, TimelineEntryKind.rank(entry.kind), entry.commitmentTitle))
      TimelineResponse(entries)
