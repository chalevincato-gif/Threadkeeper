package services.commitments.objects.apiTypes

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}

final case class TimelineResponse(entries: List[TimelineEntry])

object TimelineResponse:
  given Encoder[TimelineResponse] = deriveEncoder[TimelineResponse]
  given Decoder[TimelineResponse] = deriveDecoder[TimelineResponse]
