package services.commitments.api

import cats.effect.IO
import services.commitments.objects.{WaitingItemId, WaitingItemRecord}
import services.commitments.tables.waitingitem.WaitingItemTable
import services.system.HttpError
import services.system.api.APIMessage
import java.sql.Connection
import java.time.LocalDate

final case class RecordFollowUpAPIMessage(
  id: WaitingItemId,
  followUpDate: LocalDate,
  nextFollowUpDate: LocalDate
) extends APIMessage[WaitingItemRecord]:
  override def plan(connection: Connection): IO[WaitingItemRecord] =
    IO(LocalDate.now()).flatMap { today =>
      if followUpDate.isAfter(today) || !nextFollowUpDate.isAfter(followUpDate) then
        IO.raiseError(HttpError.BadRequest("Activity date must not be in the future; next follow-up must be after the activity."))
      else
        WaitingItemTable.recordFollowUp(connection, id, followUpDate, nextFollowUpDate)
          .flatMap(record => IO.fromOption(record)(HttpError.Conflict("Waiting item is missing, already received, or activity predates its request or last follow-up.")))
    }
