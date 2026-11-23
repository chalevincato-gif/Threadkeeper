package services.commitments.api

import cats.effect.IO
import services.commitments.objects.{WaitingItemId, WaitingItemRecord}
import services.commitments.tables.waitingitem.WaitingItemTable
import services.commitments.utils.StatusSync
import services.system.HttpError
import services.system.api.APIMessage

import java.sql.Connection

final case class MarkWaitingReceivedAPIMessage(
  id: WaitingItemId
) extends APIMessage[WaitingItemRecord]:

  override def plan(connection: Connection): IO[WaitingItemRecord] =
    for
      updated <- WaitingItemTable.markReceived(connection, id)
      result <- updated match
        case Some(record) => IO.pure(record)
        case None => IO.raiseError(HttpError.NotFound("Waiting item not found."))
      _ <- StatusSync.finishWaitingIfReceived(connection, result.commitmentId)
    yield result
