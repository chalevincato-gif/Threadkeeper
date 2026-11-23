package services.focus.objects

import io.circe.{Decoder, Encoder}

import java.util.UUID

final case class WhatIfComparisonId(value: UUID)

object WhatIfComparisonId:
  given Encoder[WhatIfComparisonId] = Encoder.encodeUUID.contramap(_.value)
  given Decoder[WhatIfComparisonId] = Decoder.decodeUUID.map(WhatIfComparisonId.apply)
