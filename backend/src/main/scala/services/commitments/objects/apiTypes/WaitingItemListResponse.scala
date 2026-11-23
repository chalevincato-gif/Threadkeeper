package services.commitments.objects.apiTypes

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import services.commitments.objects.WaitingItemRecord

final case class WaitingItemListResponse(waitingItems: List[WaitingItemRecord])

object WaitingItemListResponse:
  given Encoder[WaitingItemListResponse] = deriveEncoder[WaitingItemListResponse]
  given Decoder[WaitingItemListResponse] = deriveDecoder[WaitingItemListResponse]
