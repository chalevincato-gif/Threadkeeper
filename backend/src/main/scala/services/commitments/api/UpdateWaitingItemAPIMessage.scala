package services.commitments.api

import cats.effect.IO
import services.commitments.objects.{WaitingItemId, WaitingItemRecord, WaitingItemSaveData}
import services.commitments.tables.waitingitem.WaitingItemTable
import services.commitments.utils.WaitingItemValidation
import services.system.HttpError
import services.system.api.APIMessage
import java.sql.Connection
import java.time.LocalDate

final case class UpdateWaitingItemAPIMessage(
  id: WaitingItemId,
  personOrOrganization: String,
  expectedDescription: String,
  requestDate: LocalDate,
  followUpDate: LocalDate
) extends APIMessage[WaitingItemRecord]:
  override def plan(connection: Connection): IO[WaitingItemRecord] =
    for
      clean <- WaitingItemValidation.validate(WaitingItemSaveData(personOrOrganization, expectedDescription, requestDate, followUpDate))
      existing <- WaitingItemTable.findById(connection, id)
      _ <- IO.fromOption(existing)(HttpError.NotFound("Waiting item not found."))
      updated <- WaitingItemTable.update(connection, id, clean)
      result <- IO.fromOption(updated)(HttpError.Conflict("Waiting item changed, or dates conflict with its recorded follow-up."))
    yield result
