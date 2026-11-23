package services.commitments.api

import cats.effect.IO
import services.commitments.objects.apiTypes.WaitingItemListResponse
import services.commitments.tables.waitingitem.WaitingItemTable
import services.system.api.APIMessage

import java.sql.Connection

final case class ListWaitingItemsAPIMessage(
  pendingOnly: Boolean
) extends APIMessage[WaitingItemListResponse]:

  override def plan(connection: Connection): IO[WaitingItemListResponse] =
    (if pendingOnly then WaitingItemTable.listPending(connection) else WaitingItemTable.listAll(connection))
      .map(items => WaitingItemListResponse(items))
