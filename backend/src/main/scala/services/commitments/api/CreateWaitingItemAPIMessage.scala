package services.commitments.api

import cats.effect.IO
import services.commitments.objects.{CommitmentId, CommitmentStatus, WaitingItemRecord, WaitingItemSaveData}
import services.commitments.tables.commitment.CommitmentTable
import services.commitments.tables.waitingitem.WaitingItemTable
import services.commitments.utils.WaitingItemValidation
import services.system.HttpError
import services.system.api.APIMessage

import java.sql.Connection
import java.time.LocalDate

final case class CreateWaitingItemAPIMessage(
  commitmentId: CommitmentId,
  personOrOrganization: String,
  expectedDescription: String,
  requestDate: LocalDate,
  followUpDate: LocalDate
) extends APIMessage[WaitingItemRecord]:

  override def plan(connection: Connection): IO[WaitingItemRecord] =
    for
      clean <- validate
      commitment <- CommitmentTable.findById(connection, commitmentId)
      _ <- commitment match
        case Some(record) if CommitmentStatus.isOpen(record.status) => IO.unit
        case Some(_) => IO.raiseError(HttpError.Conflict("Reopen the commitment before adding a waiting item."))
        case None => IO.raiseError(HttpError.NotFound("Commitment not found."))
      created <- WaitingItemTable.insert(connection, commitmentId, clean)
      _ <- CommitmentTable.updateStatus(connection, commitmentId, CommitmentStatus.Waiting)
    yield created

  private def validate: IO[WaitingItemSaveData] =
    WaitingItemValidation.validate(
      WaitingItemSaveData(personOrOrganization, expectedDescription, requestDate, followUpDate)
    )
