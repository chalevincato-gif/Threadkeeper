package services.commitments.objects.apiTypes

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}

final case class SimpleOkResponse(ok: Boolean)

object SimpleOkResponse:
  given Encoder[SimpleOkResponse] = deriveEncoder[SimpleOkResponse]
  given Decoder[SimpleOkResponse] = deriveDecoder[SimpleOkResponse]
