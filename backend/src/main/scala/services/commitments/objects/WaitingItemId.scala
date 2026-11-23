package services.commitments.objects

import io.circe.{Decoder, Encoder}

import java.util.UUID

final case class WaitingItemId(value: UUID)

object WaitingItemId:
  given Encoder[WaitingItemId] = Encoder.encodeUUID.contramap(_.value)
  given Decoder[WaitingItemId] = Decoder.decodeUUID.map(WaitingItemId.apply)
